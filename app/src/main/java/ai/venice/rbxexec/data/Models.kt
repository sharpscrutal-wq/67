package ai.venice.rbxexec.data

enum class Route(val label: String) {
    EDITOR("Editor"), SCRIPTS("Scripts"), HUB("Hub"), CONSOLE("Console"), SETTINGS("Settings")
}

data class ScriptTab(val id: Long, val name: String, val code: String = "")
data class SavedScript(val id: Long, val name: String, val code: String, val at: Long)
data class HubScript(val name: String, val desc: String, val author: String, val url: String)

enum class LogLevel(val tag: String) {
    INFO("INFO"), WARN("WARN"), ERROR("ERR"), SCRIPT("RUN")
}

data class LogEntry(val level: LogLevel, val text: String, val at: Long = System.currentTimeMillis())
