package com.example.mclauncher.launch

import java.io.File

data class Profile(
    val name: String = "Default",
    val versionId: String,
    val ramMb: Int = 2048,
    val extraJvmArgs: List<String> = emptyList(),
    val width: Int = 1280,
    val height: Int = 720
)

/**
 * PHASE 4 STUB. Running Java Edition on Android needs an ARM Java runtime plus an OpenGL
 * translation layer. Both are non-trivial; see PojavLauncher (open source) for a working
 * approach you can study or build on. This class shows where that code plugs in.
 */
class LaunchEngine(private val gameDir: File) {

    fun buildJvmArgs(p: Profile, clientJar: File): List<String> = buildList {
        add("-Xmx${p.ramMb}M")
        addAll(p.extraJvmArgs)
        add("-cp"); add(clientJar.absolutePath) // TODO: add libraries to the classpath
        add("net.minecraft.client.main.Main")
        add("--version"); add(p.versionId)
        add("--gameDir"); add(gameDir.absolutePath)
        add("--width"); add(p.width.toString())
        add("--height"); add(p.height.toString())
        // TODO: --username, --uuid, --accessToken, --assetsDir, --assetIndex
    }

    fun launch(p: Profile, clientJar: File): Result<Unit> =
        Result.failure(UnsupportedOperationException(
            "No Java runtime/renderer bundled yet. Args: ${buildJvmArgs(p, clientJar).joinToString(" ")}"
        ))
}
