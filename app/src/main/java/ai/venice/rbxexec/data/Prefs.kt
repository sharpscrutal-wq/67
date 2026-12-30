package ai.venice.rbxexec.data

import android.content.Context
import android.content.SharedPreferences

/**
 * Global settings store backed by SharedPreferences.
 *
 * Usage is static: Prefs.model, Prefs.fontSize, Prefs.accent, Prefs.autoAttach ...
 * Call [init] once from MainActivity.onCreate before any property is touched.
 *
 * Until [init] runs, getters return their defaults and setters are no-ops, so a
 * missed init degrades into "settings are not persisted" instead of a crash.
 */
object Prefs {

    private const val FILE_NAME = "rbxexec_prefs"

    private const val KEY_MODEL = "model"
    private const val KEY_FONT_SIZE = "font_size"
    private const val KEY_ACCENT = "accent"
    private const val KEY_AUTO_ATTACH = "auto_attach"

    /** Defaults — must stay in sync with SettingsScreen (ACCENTS[0]) and its slider range. */
    private const val DEFAULT_MODEL = ""
    private const val DEFAULT_FONT_SIZE = 14f
    private const val DEFAULT_ACCENT = 0xFF8B5CF6L
    private const val DEFAULT_AUTO_ATTACH = true

    @Volatile
    private var sp: SharedPreferences? = null

    /** Idempotent; safe to call from any Activity/Application. */
    fun init(context: Context) {
        if (sp != null) return
        sp = context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
    }

    val isReady: Boolean
        get() = sp != null

    // ---- typed settings ----------------------------------------------------

    var model: String
        get() = sp?.getString(KEY_MODEL, DEFAULT_MODEL) ?: DEFAULT_MODEL
        set(value) {
            sp?.edit()?.putString(KEY_MODEL, value)?.apply()
        }

    var fontSize: Float
        get() = sp?.getFloat(KEY_FONT_SIZE, DEFAULT_FONT_SIZE) ?: DEFAULT_FONT_SIZE
        set(value) {
            sp?.edit()?.putFloat(KEY_FONT_SIZE, value)?.apply()
        }

    /** ARGB color packed as Long, fed straight into Compose Color(accent). */
    var accent: Long
        get() = sp?.getLong(KEY_ACCENT, DEFAULT_ACCENT) ?: DEFAULT_ACCENT
        set(value) {
            sp?.edit()?.putLong(KEY_ACCENT, value)?.apply()
        }

    var autoAttach: Boolean
        get() = sp?.getBoolean(KEY_AUTO_ATTACH, DEFAULT_AUTO_ATTACH) ?: DEFAULT_AUTO_ATTACH
        set(value) {
            sp?.edit()?.putBoolean(KEY_AUTO_ATTACH, value)?.apply()
        }

    // ---- generic helpers ---------------------------------------------------
    // For any setting that does not need its own typed property above.

    fun getString(key: String, def: String): String = sp?.getString(key, def) ?: def
    fun putString(key: String, value: String) {
        sp?.edit()?.putString(key, value)?.apply()
    }

    fun getInt(key: String, def: Int): Int = sp?.getInt(key, def) ?: def
    fun putInt(key: String, value: Int) {
        sp?.edit()?.putInt(key, value)?.apply()
    }

    fun getLong(key: String, def: Long): Long = sp?.getLong(key, def) ?: def
    fun putLong(key: String, value: Long) {
        sp?.edit()?.putLong(key, value)?.apply()
    }

    fun getBoolean(key: String, def: Boolean): Boolean = sp?.getBoolean(key, def) ?: def
    fun putBoolean(key: String, value: Boolean) {
        sp?.edit()?.putBoolean(key, value)?.apply()
    }

    fun getFloat(key: String, def: Float): Float = sp?.getFloat(key, def) ?: def
    fun putFloat(key: String, value: Float) {
        sp?.edit()?.putFloat(key, value)?.apply()
    }

    fun remove(key: String) {
        sp?.edit()?.remove(key)?.apply()
    }

    fun clear() {
        sp?.edit()?.clear()?.apply()
    }
}
