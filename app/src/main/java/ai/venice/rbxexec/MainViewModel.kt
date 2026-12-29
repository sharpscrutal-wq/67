package ai.venice.rbxexec

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainViewModel(app: Application) : AndroidViewModel(app) {
    var script by mutableStateOf("")
    var prompt by mutableStateOf("")
    var key by mutableStateOf("")
    var busy by mutableStateOf(false)
    val log = MutableStateFlow<List<Pair<Boolean, String>>>(emptyList())
    val hasRoot = MutableStateFlow(false)

    init {
        KeyStore.init(app)
        ScriptStore.init(app)
        key = KeyStore.apiKey
        script = ScriptStore.last
        refreshRoot()
    }

    private fun line(err: Boolean, s: String) { log.value = log.value + (err to s) }

    fun refreshRoot() = viewModelScope.launch(Dispatchers.IO) {
        hasRoot.value = RootManager.hasRoot()
    }

    fun generate() = viewModelScope.launch {
        busy = true
        line(false, "> ${prompt.take(60)}")
        try {
            val out = withContext(Dispatchers.IO) { AiClient.generate(prompt, key) }
            script = out
            ScriptStore.last = out
            line(false, "script dibuat (${out.length} char)")
        } catch (e: Exception) {
            line(true, e.message ?: "generate gagal")
        } finally { busy = false }
    }

    fun checkKey() = viewModelScope.launch {
        busy = true
        try {
            withContext(Dispatchers.IO) { AiClient.check(key) }
            line(false, "key valid")
        } catch (e: Exception) {
            line(true, e.message ?: "key invalid")
        } finally { busy = false }
    }

    fun execute() = viewModelScope.launch {
        try {
            withContext(Dispatchers.IO) {
                require(script.isNotBlank()) { "script kosong" }
                File(Injector.SCRIPT_PATH).writeText(script)
                RootManager.sh("chmod 644 ${Injector.SCRIPT_PATH}").exec()
                line(false, Injector.inject(getApplication()).getOrThrow())
            }
        } catch (e: Exception) {
            line(true, e.message ?: "exec gagal")
        }
    }
}
