package com.pibardoslabs.circlerush.data.local

import android.content.Context
import com.pibardoslabs.circlerush.domain.model.GameHistoryEntry
import com.pibardoslabs.circlerush.domain.model.GameMode
import com.pibardoslabs.circlerush.domain.repository.GameHistoryRepository
import org.json.JSONArray
import org.json.JSONObject

class GameHistoryStore(context: Context) : GameHistoryRepository {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE
    )

    override fun add(entry: GameHistoryEntry) {
        val current = getAll()
        val updated = (listOf(entry) + current).take(MAX_ENTRIES)
        val array = JSONArray()
        for (item in updated) {
            array.put(
                JSONObject()
                    .put("score", item.score)
                    .put("mode", item.mode.wireName)
                    .put("timestamp", item.timestamp)
            )
        }
        preferences.edit().putString(KEY_HISTORY, array.toString()).apply()
    }

    override fun getAll(): List<GameHistoryEntry> {
        val raw = preferences.getString(KEY_HISTORY, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            val result = ArrayList<GameHistoryEntry>(array.length())
            for (index in 0 until array.length()) {
                val obj = array.getJSONObject(index)
                result.add(
                    GameHistoryEntry(
                        score = obj.optDouble("score", 0.0),
                        mode = GameMode.fromWire(obj.optString("mode")),
                        timestamp = obj.optLong("timestamp", 0L)
                    )
                )
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    private companion object {
        const val PREFERENCES_NAME = "circlerush_history"
        const val KEY_HISTORY = "history"
        const val MAX_ENTRIES = 50
    }
}
