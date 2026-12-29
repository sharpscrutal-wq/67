package ai.venice.rbxexec

object ScriptStore {
    private lateinit var p: android.content.SharedPreferences
    fun init(c: android.content.Context) {
        p = c.getSharedPreferences("scripts", 0)
    }
    var last: String
        get() = p.getString("last", "") ?: ""
        set(v) { p.edit().putString("last", v).apply() }
}
