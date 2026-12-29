package ai.venice.rbxexec

import com.topjohnwu.superuser.Shell

object RootManager {
    init { Shell.enableVerboseLogging = true }

    fun hasRoot(): Boolean = runCatching { Shell.getShell().isRoot }.getOrDefault(false)

    fun sh(vararg cmds: String): Shell.Job = Shell.cmd(*cmds)
}
