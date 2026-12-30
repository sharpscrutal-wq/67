package ai.venice.rbxexec.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Persistent app settings backed by SharedPreferences.
 *
 * Every setting follows the same shape: a private MutableStateFlow seeded from disk,
 * a public read-only StateFlow for the UI, and a setter that updates both memory and disk.
 */
class Prefs(context: Context) {

    private val sp: SharedPreferences =
        context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    // ---- accent -------------------------------------------------------------

    private val _accent =
        MutableStateFlow(sp.getString(KEY_ACCENT, DEFAULT_ACCENT) ?: DEFAULT_ACCENT)
    val accent: StateFlow<String> = _accent.asStateFlow()

    /** Accepts any accent name; blank values fall back to [DEFAULT_ACCENT]. */
    fun setAccent(value: String) {
        val normalized = value.ifBlank { DEFAULT_ACCENT }
        if (_accent.value == normalized) return
        _accent.value = normalized
        sp.edit().putString(KEY_ACCENT, normalized).apply()
    }

    /** Convenience overload for call sites that pass an index into [ACCENTS]. */
    fun setAccent(index: Int) {
        setAccent(ACCENTS.getOrElse(index) { DEFAULT_ACCENT })
    }

    // ---- auto attach --------------------------------------------------------

    private val _autoAttach = MutableStateFlow(sp.getBoolean(KEY_AUTO_ATTACH, true))
    val autoAttach: StateFlow<Boolean> = _autoAttach.asStateFlow()

    fun setAutoAttach(value: Boolean) {
        if (_autoAttach.value == value) return
        _autoAttach.value = value
        sp.edit().putBoolean(KEY_AUTO_ATTACH, value).apply()
    }

    // ---- generic helpers ----------------------------------------------------
    // Use these for any setting that does not need a StateFlow (one-shot reads,
    // text fields, numeric thresholds). Keeps new settings from needing new plumbing.

    fun getString(key: String, def: String): String = sp.getString(key, def) ?: def
    fun setString(key: String, value: String) {
        sp.edit().putString(key, value).apply()
    }

    fun getBoolean(key: String, def: Boolean): Boolean = sp.getBoolean(key, def)
    fun setBoolean(key: String, value: Boolean) {
        sp.edit().putBoolean(key, value).apply()
    }

    fun getInt(key: String, def: Int): Int = sp.getInt(key, def)
    fun setInt(key: String, value: Int) {
        sp.edit().putInt(key, value).apply()
    }

    fun remove(key: String) {
        sp.edit().remove(key).apply()
    }

    companion object {
        private const val FILE_NAME = "rbxexec_prefs"
        private const val KEY_ACCENT = "accent"
        private const val KEY_AUTO_ATTACH = "auto_attach"

        const val DEFAULT_ACCENT = "violet"

        /** Order matters: index 0 is the default. Matches the accent picker in SettingsScreen. */
        val ACCENTS = listOf("violet", "blue", "green", "amber", "red")
    }
}
