package com.nan.driveautobackup.worker

import com.nan.driveautobackup.data.local.Proof
import java.io.EOFException
import java.io.InputStream
import java.security.MessageDigest

data class Digest(val bytes: Long, val sha: String, val md5: String) {
    fun matches(size: Long, sha256: String?, checksum: String?) =
        size == bytes && sha.equals(sha256, true) && md5.equals(checksum, true)
}

data class Retention(val delay: Long, val since: Long, val older: Boolean) {
    fun due(verified: Long, now: Long): Boolean =
        delay in DAY..365 * DAY && since in 1..now && verified in 1..now &&
            (older || verified >= since) && now - verified >= delay
}

internal class SourceTotals {
    var count = 0
        private set
    var bytes = 0L
        private set

    fun record(size: Long, removed: Boolean = false) {
        if (removed || size < 0) return
        count++
        bytes += size
    }
}

const val DAY = 86_400_000L
const val CHUNK = 2 * 1024 * 1024

fun ByteArray.hex() = joinToString("") { (it.toInt() and 255).toString(16).padStart(2, '0') }
fun identity(text: String) = MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).hex()

suspend fun digest(input: InputStream, blocks: MutableList<ByteArray>? = null, checkRun: suspend () -> Unit): Digest {
    val sha = MessageDigest.getInstance("SHA-256")
    val md5 = MessageDigest.getInstance("MD5")
    val buffer = ByteArray(65536)
    val block = blocks?.let { MessageDigest.getInstance("SHA-256") }
    var count = 0L
    var nextCheck = 0L
    while (true) {
        if (count >= nextCheck) {
            checkRun()
            nextCheck = count + CHUNK
        }
        val n = input.read(buffer, 0, minOf(buffer.size, CHUNK - (count % CHUNK).toInt()))
        if (n < 0) break
        if (n == 0) throw EOFException()
        sha.update(buffer, 0, n)
        md5.update(buffer, 0, n)
        block?.update(buffer, 0, n)
        count += n
        if (count % CHUNK == 0L && block != null) blocks?.add(block.digest())
    }
    if (count % CHUNK != 0L && block != null) blocks?.add(block.digest())
    return Digest(count, sha.digest().hex(), md5.digest().hex())
}

// Some SAF pipes return zero from skip even with data remaining.
suspend fun InputStream.seekForward(bytes: Long, checkRun: suspend () -> Unit) {
    var left = bytes
    val discard = ByteArray(65536)
    while (left > 0) {
        checkRun()
        val n = skip(minOf(left, CHUNK.toLong()))
        if (n > 0) {
            left -= n
        } else {
            val read = read(discard, 0, minOf(discard.size.toLong(), left).toInt())
            if (read <= 0) throw EOFException()
            left -= read
        }
    }
    require(left == 0L)
}

fun nextOffset(range: String?, total: Long): Long {
    if (range == null) return 0
    val last = Regex("bytes=0-([0-9]+)").matchEntire(range.trim())?.groupValues?.get(1)?.toLongOrNull()
    if (last == null || last !in 0 until total) throw java.io.IOException("Invalid Drive Range")
    return last + 1
}

// The same document URI can be recycled by a camera after the original disappears.
// Never infer permission to replace the only cloud copy from a reused path.
internal fun Proof.continuous(sourceCreated: Long) =
    deletedAt == null && missingSince == null && verifiedAt >= sourceCreated

internal fun Proof.canUpdate(sourceCreated: Long, incomingBytes: Long) =
    continuous(sourceCreated) && incomingBytes > 0

enum class Action { CREATE, UNCHANGED, UPDATE, CONFLICT }
fun decide(exists: Boolean, matches: Boolean, previousStillOnDrive: Boolean): Action = when {
    !exists -> Action.CREATE
    matches -> Action.UNCHANGED
    previousStillOnDrive -> Action.UPDATE
    else -> Action.CONFLICT
}

fun pathsOverlap(a: String, b: String): Boolean {
    fun normalize(s: String) = s.replaceFirst(Regex("^home:"), "primary:Documents/").trimEnd('/')
    val x = normalize(a)
    val y = normalize(b)
    return x == y || x.startsWith(y + "/") || y.startsWith(x + "/") ||
        (x.endsWith(':') && y.startsWith(x)) || (y.endsWith(':') && x.startsWith(y))
}
