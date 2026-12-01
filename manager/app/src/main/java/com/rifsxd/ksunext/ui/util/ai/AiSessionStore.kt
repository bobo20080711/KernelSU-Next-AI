package com.rifsxd.ksunext.ui.util.ai

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class AiSession(
    val id: String,
    val title: String,
    val messages: MutableList<AiMessage>,
    val updatedAt: Long = System.currentTimeMillis()
)

object AiSessionStore {
    private const val PREFS = "ksu_ai_sessions"
    private const val KEY_SESSIONS = "sessions"
    private const val KEY_ACTIVE = "active_id"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(ctx: Context): MutableList<AiSession> {
        val raw = prefs(ctx).getString(KEY_SESSIONS, null) ?: return mutableListOf()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val msgs = JSONArray(o.optString("messages", "[]"))
                val list = (0 until msgs.length()).map { j ->
                    val m = msgs.getJSONObject(j)
                    AiMessage(m.optString("role", "user"), m.optString("content", ""))
                }.toMutableList()
                AiSession(o.optString("id"), o.optString("title", "New chat"), list, o.optLong("updatedAt", 0L))
            }.toMutableList()
        }.getOrDefault(mutableListOf())
    }

    fun save(ctx: Context, sessions: List<AiSession>, activeId: String? = null) {
        val arr = JSONArray()
        sessions.forEach { s ->
            val msgs = JSONArray()
            s.messages.forEach { m -> msgs.put(JSONObject().put("role", m.role).put("content", m.content)) }
            arr.put(JSONObject().put("id", s.id).put("title", s.title).put("messages", msgs).put("updatedAt", s.updatedAt))
        }
        val e = prefs(ctx).edit().putString(KEY_SESSIONS, arr.toString())
        if (activeId != null) e.putString(KEY_ACTIVE, activeId)
        e.apply()
    }

    fun activeId(ctx: Context): String? = prefs(ctx).getString(KEY_ACTIVE, null)

    fun newSession(): AiSession = AiSession("s_" + System.currentTimeMillis(), "New chat", mutableListOf())

    fun titleFrom(text: String): String = text.trim().replace('\n', ' ').take(24).ifBlank { "New chat" }
}
