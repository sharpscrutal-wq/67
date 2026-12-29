package ai.venice.rbxexec

import android.content.Context
import java.io.File

object Injector {
    private const val PKG = "com.roblox.client"
    private const val REMOTE_SO = "/data/local/tmp/libpayload.so"
    const val SCRIPT_PATH = "/data/local/tmp/rbxexec.lua"

    external fun nativeInject(pid: Int, soPath: String): Int

    init { System.loadLibrary("injector") }

    private fun findPid(): Int = runCatching {
        RootManager.sh("pidof $PKG || pgrep -f $PKG").exec().out
            .map { it.trim() }.firstOrNull { it.toIntOrNull() != null }?.toInt() ?: -1
    }.getOrDefault(-1)

    fun inject(ctx: Context): Result<String> = runCatching {
        require(RootManager.hasRoot()) { "su ditolak / HP belum root" }
        val pid = findPid()
        require(pid > 0) { "Roblox belum jalan" }

        val src = File(ctx.applicationInfo.nativeLibraryDir, "libpayload.so")
        require(src.exists()) { "payload hilang, reinstall APK" }

        RootManager.sh(
            "cp ${src.absolutePath} $REMOTE_SO",
            "chmod 644 $REMOTE_SO",
            "chown shell:shell $REMOTE_SO"
        ).exec()

        val rc = nativeInject(pid, REMOTE_SO)
        if (rc != 0) error("inject gagal rc=$rc")
        "injected ke pid $pid"
    }
}
