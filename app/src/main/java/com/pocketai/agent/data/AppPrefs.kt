package com.pocketai.agent.data

import android.content.Context
import org.json.JSONArray

object AppPrefs {
    private const val FILE = "pocket_ai_settings"
    private const val KEY_BASE_URL = "base_url"
    private const val KEY_API_KEY = "api_key"
    private const val KEY_MODEL = "model"
    private const val KEY_NOTES = "notes"

    fun readConfig(context: Context): AiConfig {
        val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        return AiConfig(
            baseUrl = prefs.getString(KEY_BASE_URL, "https://api.openai.com/v1") ?: "https://api.openai.com/v1",
            apiKey = prefs.getString(KEY_API_KEY, "") ?: "",
            model = prefs.getString(KEY_MODEL, "gpt-4.1-mini") ?: "gpt-4.1-mini"
        )
    }

    fun saveConfig(context: Context, config: AiConfig) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BASE_URL, config.baseUrl.trim().trimEnd('/'))
            .putString(KEY_API_KEY, config.apiKey.trim())
            .putString(KEY_MODEL, config.model.trim())
            .apply()
    }

    fun readNotes(context: Context): List<String> {
        val raw = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getString(KEY_NOTES, "[]") ?: "[]"
        return runCatching {
            val array = JSONArray(raw)
            List(array.length()) { index -> array.optString(index) }
        }.getOrDefault(emptyList())
    }

    fun addNote(context: Context, note: String) {
        val notes = (readNotes(context) + note).takeLast(100)
        val array = JSONArray()
        notes.forEach { array.put(it) }
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_NOTES, array.toString())
            .apply()
    }
}