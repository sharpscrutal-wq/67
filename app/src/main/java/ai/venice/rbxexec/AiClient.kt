package ai.venice.rbxexec

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object AiClient {
    private const val URL = "https://api.venice.ai/api/v1/chat/completions"
    private const val MODELS = "https://api.venice.ai/api/v1/models"

    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .build()

    private const val SYS = """
        Kamu generator script Luau untuk Roblox executor.
        Output HANYA kode Luau. Tanpa penjelasan, tanpa markdown fence.
        API tersedia: game, workspace, Instance, task.spawn, task.wait, getgenv, hookfunction, print, warn.
        GUI pakai Instance.new("ScreenGui") + Instance.new("TextButton"), jangan pakai loadstring.
        Kalau butuh loop, bungkus task.spawn. Akhiri dengan print("ok").
    """

    fun check(key: String) {
        val req = Request.Builder().url(MODELS)
            .addHeader("Authorization", "Bearer $key").build()
        http.newCall(req).execute().use { if (!it.isSuccessful) error("HTTP ${it.code}") }
    }

    fun generate(prompt: String, key: String, model: String = "venice-uncensored"): String {
        require(key.isNotBlank()) { "API key kosong" }
        val body = JSONObject().apply {
            put("model", model.ifBlank { "venice-uncensored" })
            put("temperature", 0.2)
            put("max_tokens", 2048)
            put("messages", JSONArray().apply {
                put(JSONObject().put("role", "system").put("content", SYS))
                put(JSONObject().put("role", "user").put("content", prompt))
            })
        }
        val req = Request.Builder().url(URL)
            .addHeader("Authorization", "Bearer $key")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()

        http.newCall(req).execute().use { res ->
            val raw = res.body?.string().orEmpty()
            if (!res.isSuccessful) error("API ${res.code}")
            return JSONObject(raw).getJSONArray("choices").getJSONObject(0)
                .getJSONObject("message").getString("content")
                .replace("```lua", "").replace("```", "").trim()
        }
    }
}
