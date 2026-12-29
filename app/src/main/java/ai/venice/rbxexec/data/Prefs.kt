package ai.venice.rbxexec.data

import android.content.Context
import android.content.SharedPreferences

object Prefs {
    private var p: SharedPreferences? = null
    fun init(c: Context) { if (p == null) p = c.getSharedPreferences("settings", 0) }

    var model: String
        get() = p?.getString("model", "venice-uncensored") ?: "venice-uncensored"
        set(v) { p?.edit()?.putString("model", v)?.apply() }

    var fontSize: Float
        get() = p?.getFloat("font", 13f) ?: 13f
        set(v) { p?.edit()?.putFloat("font", v)?.apply() }

    var accent: Long
        get() = p?.getLong("accent", 0xFF22D3EE) ?: 0xFF22D3EE
        set(v) { p?.edit()?.putLong("accent", v)?.apply() }

    var autoAttach: Boolean
        get() = p?.getBoolean("autoattach", true) ?: true
        set(v) { p?.edit()?.putBoolean("autoattach", v)?.apply() }

    var hubUrl: String
        get() = p?.getString("huburl", HubRepo.DEFAULT_URL) ?: HubRepo.DEFAULT_URL
        set(v) { p?.edit()?.putString("huburl", v)?.apply() }
}
