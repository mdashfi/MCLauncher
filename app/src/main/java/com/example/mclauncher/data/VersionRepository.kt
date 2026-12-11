package com.example.mclauncher.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request

@Serializable
data class VersionEntry(
    val id: String,
    val type: String,            // release, snapshot, old_beta, old_alpha
    val url: String,
    val sha1: String? = null,
    val releaseTime: String = ""
)

@Serializable
private data class Manifest(val versions: List<VersionEntry>)

@Serializable
data class DownloadInfo(val sha1: String, val size: Long, val url: String)

@Serializable
data class VersionDownloads(val client: DownloadInfo)

@Serializable
data class VersionDetails(val id: String, val downloads: VersionDownloads)

class VersionRepository(private val http: OkHttpClient = OkHttpClient()) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun fetchVersions(): List<VersionEntry> = withContext(Dispatchers.IO) {
        json.decodeFromString<Manifest>(get(MANIFEST_URL)).versions
    }

    suspend fun fetchDetails(entry: VersionEntry): VersionDetails = withContext(Dispatchers.IO) {
        json.decodeFromString<VersionDetails>(get(entry.url))
    }

    private fun get(url: String): String {
        http.newCall(Request.Builder().url(url).build()).execute().use { r ->
            check(r.isSuccessful) { "HTTP ${r.code} for $url" }
            return r.body!!.string()
        }
    }

    companion object {
        const val MANIFEST_URL = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"
    }
}
