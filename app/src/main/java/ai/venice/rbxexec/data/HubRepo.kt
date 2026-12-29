package ai.venice.rbxexec.data

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.util.concurrent.TimeUnit

object HubRepo {
    const val DEFAULT_URL = "https://raw.githubusercontent.com/USER/REPO/main/hub.json"

    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS).build()

    // dipakai kalau remote gagal / URL masih placeholder
    private val BUNDLED = listOf(
        HubScript("Infinite Yield", "admin command lengkap", "EdgeIY",
            "https://raw.githubusercontent.com/EdgeIY/infiniteyield/master/source"),
        HubScript("Simple ESP", "kotak nama di semua player", "local",
            "https://raw.githubusercontent.com/EdgeIY/infiniteyield/master/source")
    )

    fun bundled() = BUNDLED

    fun fetch(url: String): List<HubScript> {
        if (url.contains("USER/REPO")) return bundled()
        val req = Request.Builder().url(url).build()
        http.newCall(req).execute().use { res ->
            if (!res.isSuccessful) error("HTTP ${res.code}")
            val arr = JSONArray(res.body?.string().orEmpty())
            return (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                HubScript(o.getString("name"), o.optString("desc"), o.optString("author"), o.getString("url"))
            }
        }
    }

    fun download(scriptUrl: String): String {
        val req = Request.Builder().url(scriptUrl).build()
        http.newCall(req).execute().use {
            if (!it.isSuccessful) error("HTTP ${it.code}")
            return it.body?.string().orEmpty()
        }
    }
}
