package com.example.mclauncher.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mclauncher.auth.DeviceCode
import com.example.mclauncher.auth.MicrosoftAuth
import com.example.mclauncher.auth.MinecraftProfile
import com.example.mclauncher.data.Downloader
import com.example.mclauncher.data.VersionEntry
import com.example.mclauncher.data.VersionRepository
import com.example.mclauncher.launch.LaunchEngine
import com.example.mclauncher.launch.Profile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.io.File

class MainViewModel(app: Application) : AndroidViewModel(app) {

    // TODO: replace with your own Azure app (public client) ID
    private val auth = MicrosoftAuth(clientId = "YOUR_AZURE_CLIENT_ID")
    private val repo = VersionRepository()
    private val downloader = Downloader()
    private val gameDir = File(app.getExternalFilesDir(null), "minecraft")

    val versions = MutableStateFlow<List<VersionEntry>>(emptyList())
    val selected = MutableStateFlow<VersionEntry?>(null)
    val account = MutableStateFlow<MinecraftProfile?>(null)
    val deviceCode = MutableStateFlow<DeviceCode?>(null)
    val status = MutableStateFlow("Ready")
    val progress = MutableStateFlow<Float?>(null)
    val log = MutableStateFlow<List<String>>(emptyList())
    val ramMb = MutableStateFlow(2048)

    init { loadVersions() }

    private fun log(msg: String) { log.value = log.value + msg; status.value = msg }

    fun loadVersions() = viewModelScope.launch {
        runCatching { repo.fetchVersions() }
            .onSuccess { versions.value = it; selected.value = it.firstOrNull { v -> v.type == "release" }; log("Loaded ${it.size} versions") }
            .onFailure { log("Version list failed: ${it.message}") }
    }

    fun select(v: VersionEntry) { selected.value = v }

    fun signIn() = viewModelScope.launch {
        runCatching {
            val dc = auth.requestDeviceCode()
            deviceCode.value = dc
            log("Open ${dc.verificationUri} and enter code ${dc.userCode}")
            auth.pollForLogin(dc)
        }.onSuccess { account.value = it; deviceCode.value = null; log("Signed in as ${it.name}") }
         .onFailure { deviceCode.value = null; log("Login failed: ${it.message}") }
    }

    fun signOut() { account.value = null }

    fun play() = viewModelScope.launch {
        val v = selected.value ?: return@launch log("Pick a version first")
        if (account.value == null) return@launch log("Sign in first")
        runCatching {
            log("Fetching ${v.id} details...")
            val details = repo.fetchDetails(v)
            val jar = File(gameDir, "versions/${v.id}/${v.id}.jar")
            downloader.download(details.downloads.client.url, jar, details.downloads.client.sha1) { d, t ->
                progress.value = if (t > 0) d.toFloat() / t else null
            }
            progress.value = null
            log("Client downloaded")
            LaunchEngine(gameDir).launch(Profile(versionId = v.id, ramMb = ramMb.value), jar).getOrThrow()
        }.onFailure { progress.value = null; log("${it.message}") }
    }
}
