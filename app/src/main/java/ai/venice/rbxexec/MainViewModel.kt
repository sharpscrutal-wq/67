package ai.venice.rbxexec

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import ai.venice.rbxexec.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainViewModel(app: Application) : AndroidViewModel(app) {
    var route by mutableStateOf(Route.EDITOR)
    var hasRoot by mutableStateOf(false)
    var attached by mutableStateOf(false)
    var busy by mutableStateOf(false)

    var prompt by mutableStateOf("")
    var apiKey by mutableStateOf("")
    var model by mutableStateOf("venice-uncensored")
    var fontSize by mutableStateOf(13f)
    var accent by mutableStateOf(0xFF22D3EE)
    var autoAttach by mutableStateOf(true)

    var consoleFilter by mutableStateOf(LogLevel.entries.toSet())
    var consoleSearch by mutableStateOf("")

    val tabs = mutableStateListOf<ScriptTab>()
    var activeId by mutableStateOf(0L)
    val saved = mutableStateListOf<SavedScript>()
    val hub = mutableStateListOf<HubScript>()
    val log = mutableStateListOf<LogEntry>()

    private var nextId = 1L

    init {
        Prefs.init(app)
        KeyStore.init(app)
        ScriptRepo.init(app)

        apiKey = KeyStore.apiKey
        model = Prefs.model
        fontSize = Prefs.fontSize
        accent = Prefs.accent
        autoAttach = Prefs.autoAttach

        saved.addAll(ScriptRepo.all())
        hub.addAll(HubRepo.bundled())
        newTab()
        refreshRoot()
    }

    val active: ScriptTab? get() = tabs.firstOrNull { it.id == activeId }

    fun log(level: LogLevel, text: String) {
        log.add(LogEntry(level, text))
        if (log.size > 600) log.removeRange(0, log.size - 600)
    }

    fun newTab(code: String = "", name: String? = null) {
        val t = ScriptTab(nextId++, name ?: "tab ${tabs.size + 1}", code)
        tabs.add(t)
        activeId = t.id
        route = Route.EDITOR
    }

    fun closeTab(id: Long) {
        val i = tabs.indexOfFirst { it.id == id }
        if (i < 0) return
        tabs.removeAt(i)
        if (tabs.isEmpty()) newTab() else if (activeId == id) activeId = tabs[minOf(i, tabs.lastIndex)].id
    }

    fun updateActive(code: String) {
        val i = tabs.indexOfFirst { it.id == activeId }
        if (i >= 0) tabs[i] = tabs[i].copy(code = code)
    }

    fun saveActive() {
        val t = active ?: return
        val item = ScriptRepo.save(t.name, t.code)
        saved.clear(); saved.addAll(ScriptRepo.all())
        log(LogLevel.INFO, "disimpan: ${item.name}")
    }

    fun deleteSaved(id: Long) {
        ScriptRepo.remove(id)
        saved.clear(); saved.addAll(ScriptRepo.all())
    }

    fun refreshRoot() = viewModelScope.launch(Dispatchers.IO) {
        val r = RootManager.hasRoot()
        withContext(Dispatchers.Main) { hasRoot = r }
    }

    fun attach() = viewModelScope.launch {
        busy = true
        try {
            val msg = withContext(Dispatchers.IO) { Injector.inject(getApplication()).getOrThrow() }
            attached = true
            log(LogLevel.INFO, msg)
        } catch (e: Exception) {
            log(LogLevel.ERROR, e.message ?: "attach gagal")
        } finally { busy = false }
    }

    fun detach() {
        attached = false
        log(LogLevel.INFO, "detached")
    }

    fun execute(code: String) = viewModelScope.launch {
        if (code.isBlank()) { log(LogLevel.WARN, "script kosong"); return@launch }
        busy = true
        try {
            val msg = withContext(Dispatchers.IO) {
                File(Injector.SCRIPT_PATH).writeText(code)
                RootManager.sh("chmod 644 ${Injector.SCRIPT_PATH}").exec()
                if (!attached) Injector.inject(getApplication()).getOrThrow()
                "queued ${code.length} char"
            }
            attached = true
            log(LogLevel.SCRIPT, msg)
        } catch (e: Exception) {
            log(LogLevel.ERROR, e.message ?: "exec gagal")
        } finally { busy = false }
    }

    fun generate() = viewModelScope.launch {
        if (prompt.isBlank()) return@launch
        busy = true
        log(LogLevel.INFO, "> ${prompt.take(70)}")
        try {
            val out = withContext(Dispatchers.IO) { AiClient.generate(prompt, apiKey, model) }
            newTab(out, "ai ${tabs.size + 1}")
            log(LogLevel.INFO, "script dibuat (${out.length} char)")
        } catch (e: Exception) {
            log(LogLevel.ERROR, e.message ?: "generate gagal")
        } finally { busy = false }
    }

    fun checkKey() = viewModelScope.launch {
        busy = true
        try {
            withContext(Dispatchers.IO) { AiClient.check(apiKey) }
            log(LogLevel.INFO, "key valid")
        } catch (e: Exception) {
            log(LogLevel.ERROR, e.message ?: "key invalid")
        } finally { busy = false }
    }

    fun refreshHub() = viewModelScope.launch {
        busy = true
        try {
            val list = withContext(Dispatchers.IO) { HubRepo.fetch(Prefs.hubUrl) }
            hub.clear(); hub.addAll(list)
            log(LogLevel.INFO, "hub: ${list.size} script")
        } catch (e: Exception) {
            log(LogLevel.ERROR, "hub gagal: ${e.message}")
        } finally { busy = false }
    }

    fun installHub(item: HubScript) = viewModelScope.launch {
        busy = true
        try {
            val code = withContext(Dispatchers.IO) { HubRepo.download(item.url) }
            newTab(code, item.name)
            log(LogLevel.INFO, "diambil: ${item.name}")
        } catch (e: Exception) {
            log(LogLevel.ERROR, "download gagal: ${e.message}")
        } finally { busy = false }
    }

    fun setKey(v: String) { apiKey = v; KeyStore.apiKey = v }
    fun setModel(v: String) { model = v; Prefs.model = v }
    fun setFont(v: Float) { fontSize = v; Prefs.fontSize = v }
    fun applyAccent(v: Long) { accent = v; Prefs.accent = v }
    fun applyAutoAttach(v: Boolean) { autoAttach = v; Prefs.autoAttach = v }

    fun clearConsole() = log.clear()

    fun consoleText(): String =
        log.joinToString("\n") { "[${it.level.tag}] ${it.text}" }
}
