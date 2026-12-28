package com.nan.driveautobackup.data.remote

import com.nan.driveautobackup.worker.*
import okhttp3.*
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import org.json.JSONArray
import java.io.*

class DriveError(val code: Int, reason: String = "") : Exception() {
    val transient = code in listOf(408, 429) || code >= 500 ||
        reason in listOf("userRateLimitExceeded", "rateLimitExceeded", "backendError")
    override val message = when {
        transient -> "Drive sibuk, coba lagi (HTTP $code)"
        code == 401 -> "Otorisasi Google diperlukan"
        reason == "storageQuotaExceeded" -> "Penyimpanan Google penuh"
        code == 403 -> "Akses Drive ditolak (403)"
        code == 409 || code == 412 -> "Tujuan berubah. Periksa kembali file Drive."
        else -> "Google Drive HTTP $code"
    }
}

const val FOLDER = "application/vnd.google-apps.folder"
private const val FIELDS = "id,name,parents,mimeType,size,sha256Checksum,md5Checksum,appProperties,trashed,version"
data class Remote(
    val id: String, val name: String, val parent: String?, val folder: Boolean,
    val size: Long, val sha: String?, val md5: String?, val source: String?,
    val version: String, val etag: String? = null
) {
    fun matches(hash: Digest) = !folder && hash.matches(size, sha, md5)
}

private fun JSONObject.remote(etag: String? = null) = Remote(
    getString("id"), getString("name"), optJSONArray("parents")?.optString(0),
    optString("mimeType") == FOLDER, optLong("size", -1),
    optString("sha256Checksum").ifEmpty { null }, optString("md5Checksum").ifEmpty { null },
    optJSONObject("appProperties")?.optString("source")?.ifEmpty { null }, optString("version"), etag
)

class DriveApi(
    private val client: OkHttpClient,
    private val token: (Boolean) -> String,
    private val origin: String = "https://www.googleapis.com"
) {
    private val files = "$origin/drive/v3/files"
    private val json = "application/json; charset=utf-8".toMediaType()
    private val binary = "application/octet-stream".toMediaType()

    private fun call(request: Request): Response {
        // Never forward OAuth credentials to a URL supplied by another host.
        val url = request.url
        val base = origin.toHttpUrl()
        require(url.scheme == base.scheme && url.host == base.host && url.port == base.port)
        for (refresh in listOf(false, true)) {
            val result = client.newCall(request.newBuilder()
                .header("Authorization", "Bearer " + token(refresh)).build()).execute()
            if (result.code != 401 || refresh) return result
            result.close()
        }
        throw DriveError(401)
    }

    private fun Response.requireOk() {
        if (isSuccessful) return
        val reason = runCatching {
            JSONObject(body!!.string()).getJSONObject("error").getJSONArray("errors")
                .getJSONObject(0).getString("reason")
        }.getOrDefault("")
        throw DriveError(code, reason)
    }

    private fun execute(request: Request) = call(request).use {
        it.requireOk()
        JSONObject(it.body!!.string())
    }

    fun quota(): JSONObject = execute(Request.Builder()
        .url("$origin/drive/v3/about?fields=storageQuota").build()).getJSONObject("storageQuota")

    fun generateId(): String = execute(Request.Builder()
        .url("$files/generateIds?count=1&space=drive").build()).getJSONArray("ids").getString(0)

    fun get(id: String): Remote? = call(Request.Builder().url("$files/$id?fields=$FIELDS").build()).use {
        if (it.code == 404) return null
        it.requireOk()
        val obj = JSONObject(it.body!!.string())
        if (obj.optBoolean("trashed")) null else obj.remote(it.header("ETag"))
    }

    fun list(parent: String?, rootTag: Boolean = true): List<Remote> {
        val query = when {
            parent != null -> "'$parent' in parents"
            rootTag -> "mimeType='$FOLDER' and appProperties has { key='app' and value='DriveAutoBackup' }"
            else -> "'root' in parents and mimeType='$FOLDER' and name='DriveAutoBackup'"
        }
        var page = ""
        val results = mutableListOf<Remote>()
        do {
            val url = files.toHttpUrl().newBuilder()
                .addQueryParameter("q", "trashed=false and $query")
                .addQueryParameter("fields", "nextPageToken,incompleteSearch,files($FIELDS)")
                .addQueryParameter("pageSize", "1000")
            if (page.isNotEmpty()) url.addQueryParameter("pageToken", page)
            val data = execute(Request.Builder().url(url.build()).build())
            if (data.optBoolean("incompleteSearch")) throw IOException("Incomplete Drive listing")
            val items = data.getJSONArray("files")
            for (i in 0 until items.length()) results.add(items.getJSONObject(i).remote())
            page = data.optString("nextPageToken")
        } while (page.isNotEmpty())
        return results.distinctBy { it.id }
    }

    fun folder(id: String, parent: String?, name: String, source: String?, existing: Boolean): Remote {
        val props = JSONObject()
        if (parent == null) props.put("app", "DriveAutoBackup")
        source?.let { props.put("source", it) }
        val body = JSONObject().put("appProperties", props)
        val url = if (existing) "$files/$id" else files
        if (!existing) {
            body.put("id", id).put("name", name).put("mimeType", FOLDER)
            parent?.let { body.put("parents", JSONArray().put(it)) }
        }
        val request = Request.Builder().url("$url?fields=$FIELDS")
            .method(if (existing) "PATCH" else "POST", body.toString().toRequestBody(json)).build()
        return execute(request).remote()
    }

    fun start(id: String, existing: Remote?, name: String, parent: String, mime: String, size: Long): String {
        val meta = JSONObject()
        if (existing == null) meta.put("id", id).put("name", name).put("parents", JSONArray().put(parent))
        val suffix = if (existing == null) "" else "/$id"
        val request = Request.Builder()
            .url("$origin/upload/drive/v3/files$suffix?uploadType=resumable&fields=$FIELDS")
            .method(if (existing == null) "POST" else "PATCH", meta.toString().toRequestBody(json))
            .header("X-Upload-Content-Type", (mime.toMediaTypeOrNull() ?: binary).toString()).header("X-Upload-Content-Length", size.toString())
        existing?.etag?.let { request.header("If-Match", it) }
        return call(request.build()).use {
            it.requireOk()
            it.header("Location") ?: throw IOException("Missing Drive session")
        }
    }

    // A successful response is reconciled against metadata by the caller.
    // Only an expired ticket authorizes a fresh session.
    class Expired : Exception()

    suspend fun transfer(
        session: String, total: Long, resume: Boolean, open: () -> InputStream,
        expected: List<ByteArray>? = null, mime: String? = null, checkpoint: suspend (Long) -> Unit
    ): Remote {
        var offset = 0L
        val mediaType = mime?.toMediaTypeOrNull() ?: binary
        var probe = resume
        var stream: InputStream? = null
        val buffer = ByteArray(minOf(total, CHUNK.toLong()).toInt())
        var staged: ByteArray? = null
        fun readBlock(input: InputStream, start: Long, dst: ByteArray) {
            val length = minOf(total - start, CHUNK.toLong()).toInt()
            DataInputStream(input).readFully(dst, 0, length)
            if (expected != null) {
                val sum = java.security.MessageDigest.getInstance("SHA-256")
                sum.update(dst, 0, length)
                if (!sum.digest().contentEquals(expected.getOrNull((start / CHUNK).toInt())))
                    throw UnsafeTarget("Isi berubah saat upload, transfer dihentikan")
            }
        }
        try {
            while (true) {
                checkpoint(offset)
                val n = if (probe) 0 else minOf(total - offset, CHUNK.toLong()).toInt()
                if (n > 0) {
                    val shift = if (expected == null) 0 else (offset % CHUNK).toInt()
                    val start = offset - shift
                    val input = stream ?: open().also {
                        stream = it
                        it.seekForward(start) { checkpoint(offset) }
                    }
                    if (shift == 0) {
                        readBlock(input, start, buffer)
                    } else {
                        // Range may end anywhere. Verify aligned source blocks, but always send
                        // a whole 2 MiB from the acknowledged offset except for the final PUT.
                        val block = staged ?: ByteArray(buffer.size).also {
                            readBlock(input, start, it)
                            staged = it
                        }
                        val first = minOf(n, CHUNK - shift)
                        block.copyInto(buffer, 0, shift, shift + first)
                        if (first < n) {
                            checkpoint(offset)
                            readBlock(input, start + CHUNK, block)
                            block.copyInto(buffer, first, 0, n - first)
                        }
                    }
                    checkpoint(offset)
                }
                val range = if (probe) "bytes */$total" else "bytes $offset-${offset+n-1}/$total"
                val request = Request.Builder().url(session)
                    .put(buffer.toRequestBody(mediaType, 0, n))
                if (probe || total > 0) request.header("Content-Range", range)
                call(request.build()).use { response ->
                    when (response.code) {
                        404, 410 -> throw Expired()
                        308 -> {
                            val next = nextOffset(response.header("Range"), total)
                            if (next >= total || (!probe && (next <= offset || next > offset + n))) {
                                throw IOException("Unexpected Drive acknowledgement")
                            }
                            if (next != offset + n) {
                                stream?.close()
                                stream = null
                                staged = null
                            }
                            offset = next
                            probe = false
                        }
                        else -> {
                            response.requireOk()
                            return JSONObject(response.body!!.string()).remote()
                        }
                    }
                }
            }
        } finally {
            stream?.close()
        }
    }

    fun download(id: String, output: OutputStream, check: () -> Unit): Digest {
        return call(Request.Builder().url("$files/$id?alt=media").build()).use {
            it.requireOk()
            val input = it.body!!.byteStream()
            val buffer = ByteArray(65536)
            val sha = java.security.MessageDigest.getInstance("SHA-256")
            val md5 = java.security.MessageDigest.getInstance("MD5")
            var bytes = 0L
            while (true) {
                check()
                val n = input.read(buffer)
                if (n < 0) break
                output.write(buffer, 0, n)
                sha.update(buffer, 0, n)
                md5.update(buffer, 0, n)
                bytes += n
            }
            Digest(bytes, sha.digest().hex(), md5.digest().hex())
        }
    }
}
