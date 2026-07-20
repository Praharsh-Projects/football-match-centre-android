package com.praharsh.matchcentre.data

import android.content.Context
import com.praharsh.matchcentre.model.CachedMatchFeed
import com.praharsh.matchcentre.repository.MatchCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class FileMatchCache(context: Context) : MatchCache {
    private val cacheFile = File(context.filesDir, "match-feed-cache.json")
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override suspend fun read(): CachedMatchFeed? = withContext(Dispatchers.IO) {
        if (!cacheFile.exists()) {
            return@withContext null
        }

        runCatching {
            json.decodeFromString<CachedMatchFeed>(cacheFile.readText())
        }.getOrNull()
    }

    override suspend fun write(feed: CachedMatchFeed) = withContext(Dispatchers.IO) {
        cacheFile.parentFile?.mkdirs()
        val temporaryFile = File(cacheFile.parentFile, "${cacheFile.name}.tmp")
        temporaryFile.writeText(json.encodeToString(feed))

        if (!temporaryFile.renameTo(cacheFile)) {
            temporaryFile.copyTo(cacheFile, overwrite = true)
            temporaryFile.delete()
        }
    }
}
