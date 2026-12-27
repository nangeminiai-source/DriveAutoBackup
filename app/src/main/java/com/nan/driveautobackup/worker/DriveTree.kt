package com.nan.driveautobackup.worker

import com.nan.driveautobackup.data.local.*
import com.nan.driveautobackup.data.remote.*

class UnsafeTarget(message: String) : Exception(message)

internal class DriveTree(
    private val api: DriveApi, private val cache: FolderCacheDao, private val sync: SyncDao
) {
    suspend fun root(): Remote {
        val key = "root/DriveAutoBackup"
        cache.getByPath(key)?.let { entry ->
            api.get(entry.driveId)?.takeIf { it.folder }?.let { return it }
        }
        val roots = api.list(null).ifEmpty { api.list(null, false) }
        return resolve(key, null, "DriveAutoBackup", null, roots)
    }

    suspend fun source(root: String, siblings: List<Remote>, source: String, preferred: String): Remote {
        val tag = identity(source)
        val key = "source/$root/$tag"
        val tagged = siblings.filter { it.folder && it.source == tag }
        if (tagged.isNotEmpty()) return resolve(key, root, preferred, tag, tagged)
        cache.getByPath(key)?.let { entry ->
            val item = api.get(entry.driveId)
            if (item != null && item.folder && item.parent == root && item.source == tag) return item
        }
        val occupied = siblings.any { it.name == preferred && it.source != null }
        val name = if (occupied) "$preferred [${tag.take(12)}]" else preferred
        val candidates = siblings.filter { it.name == name }
        if (candidates.any { !it.folder || it.source != null }) throw UnsafeTarget("Nama tujuan bentrok")
        return resolve(key, root, name, tag, candidates)
    }

    suspend fun child(parent: String, name: String, entries: List<Remote>): Remote {
        if (entries.any { !it.folder }) throw UnsafeTarget("Nama folder dipakai file di Drive")
        val key = "$parent/$name"
        if (entries.isEmpty()) {
            // A recently created folder may not have reached the list index yet.
            val cached = cache.getByPath(key)?.let { api.get(it.driveId) }
            if (cached != null && cached.folder && cached.parent == parent && cached.name == name) return cached
        }
        return resolve(key, parent, name, null, entries)
    }

    private suspend fun resolve(
        key: String, parent: String?, name: String, tag: String?, matches: List<Remote>
    ): Remote {
        val previous = cache.getByPath(key)
        val candidate = matches.singleOrNull() ?: matches.find { it.id == previous?.driveId }
        if (matches.isNotEmpty() && candidate == null) throw UnsafeTarget("Beberapa folder Drive bernama $name")
        val pendingKey = "folder:$key"
        val folder = when {
            candidate != null && (parent == null || tag != null && candidate.source == null) ->
                api.folder(candidate.id, parent, candidate.name, tag, true)
            candidate != null -> candidate
            else -> {
                val pending = sync.pending(pendingKey)
                val found = pending?.let { api.get(it.target) }
                if (found != null) {
                    if (!found.folder || (parent != null && found.parent != parent) || found.source != tag)
                        throw UnsafeTarget("Tujuan folder berubah")
                    found
                } else {
                    val id = pending?.target ?: api.generateId().also {
                        sync.save(Pending(pendingKey, it, name))
                    }
                    api.folder(id, parent, name, tag, false)
                }
            }
        }
        if (folder.id != previous?.driveId) cache.insert(FolderCache(key, folder.id))
        if (previous == null || previous.driveId != folder.id) sync.done(pendingKey)
        return folder
    }
}
