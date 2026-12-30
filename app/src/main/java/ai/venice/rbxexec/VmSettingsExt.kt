package ai.venice.rbxexec

/**
 * Bridges the ViewModel to Prefs so UI code can call vm.setAutoAttach(...) / vm.setAccent(...)
 * without MainViewModel needing its own copy of these functions.
 *
 * Precondition: MainViewModel exposes `prefs` (i.e. the declaration is NOT `private val prefs`).
 * Verify with:
 *   grep -n "prefs" app/src/main/java/ai/venice/rbxexec/MainViewModel.kt
 * If `prefs` is private, delete this file and add the one-line delegations inside
 * MainViewModel instead.
 *
 * From SettingsScreen.kt (package ai.venice.rbxexec.ui.screens) the extension functions need:
 *   import ai.venice.rbxexec.setAutoAttach
 *   import ai.venice.rbxexec.setAccent
 */
fun MainViewModel.setAutoAttach(value: Boolean) {
    prefs.setAutoAttach(value)
}

fun MainViewModel.setAccent(value: String) {
    prefs.setAccent(value)
}
