package ai.venice.rbxexec

import android.content.Context
import android.content.SharedPreferences

object ScriptStore {
    private var p: SharedPreferences? = null

    fun init(c: Context) { if (p == null) p = c.getSharedPreferences("scripts", 0) }

    var last: String
        get() = p?.getString("last", "") ?: ""
        set(v) { p?.edit()?.putString("last", v)?.apply() }
}
