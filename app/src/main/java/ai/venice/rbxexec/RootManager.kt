package ai.venice.rbxexec

import com.topjohnwu.superuser.Shell

object RootManager {
    fun hasRoot(): Boolean = runCatching {
        Shell.cmd("id -u").exec().out.firstOrNull()?.trim() == "0"
    }.getOrDefault(false)

    fun sh(vararg cmds: String): Shell.Job = Shell.cmd(*cmds)
}
