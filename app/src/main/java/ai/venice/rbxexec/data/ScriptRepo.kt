package ai.venice.rbxexec.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object ScriptRepo {
    private var p: android.content.SharedPreferences? = null

    fun init(c: Context) { if (p == null) p = c.getSharedPreferences("scripts", 0) }

    fun all(): List<SavedScript> = runCatching {
        val raw = p?.getString("list", "[]") ?: "[]"
        val arr = JSONArray(raw)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            SavedScript(o.getLong("id"), o.getString("name"), o.getString("code"), o.getLong("at"))
        }
    }.getOrDefault(emptyList())

    fun save(name: String, code: String): SavedScript {
        val item = SavedScript(System.currentTimeMillis(), name.ifBlank { "untitled" }, code, System.currentTimeMillis())
        val list = all() + item
        write(list)
        return item
    }

    fun remove(id: Long) = write(all().filterNot { it.id == id })

    private fun write(list: List<SavedScript>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id); put("name", it.name); put("code", it.code); put("at", it.at)
            })
        }
        p?.edit()?.putString("list", arr.toString())?.apply()
    }
}
