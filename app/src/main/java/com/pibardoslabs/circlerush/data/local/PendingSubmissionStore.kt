package com.pibardoslabs.circlerush.data.local

import android.content.Context
import com.pibardoslabs.circlerush.domain.model.DrawingPoint
import com.pibardoslabs.circlerush.domain.model.GameMode
import org.json.JSONArray
import org.json.JSONObject

data class PendingSubmission(
    val clientId: String,
    val mode: GameMode,
    val points: List<DrawingPoint>
)

class PendingSubmissionStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE
    )

    fun add(submission: PendingSubmission) {
        val current = getAll().filterNot { it.clientId == submission.clientId }
        val updated = (listOf(submission) + current).take(MAX_PENDING)
        save(updated)
    }

    fun getAll(): List<PendingSubmission> {
        val raw = preferences.getString(KEY_PENDING, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            val result = ArrayList<PendingSubmission>(array.length())
            for (index in 0 until array.length()) {
                val obj = array.getJSONObject(index)
                val pointsRaw = obj.optJSONArray("points") ?: JSONArray()
                val points = ArrayList<DrawingPoint>(pointsRaw.length())
                for (pointIndex in 0 until pointsRaw.length()) {
                    val pair = pointsRaw.optJSONArray(pointIndex) ?: continue
                    points.add(
                        DrawingPoint(
                            pair.optDouble(0, Double.NaN).toFloat(),
                            pair.optDouble(1, Double.NaN).toFloat()
                        )
                    )
                }
                result.add(
                    PendingSubmission(
                        clientId = obj.optString("client_id"),
                        mode = GameMode.fromWire(obj.optString("mode")),
                        points = points
                    )
                )
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun remove(clientId: String) {
        save(getAll().filterNot { it.clientId == clientId })
    }

    private fun save(items: List<PendingSubmission>) {
        val array = JSONArray()
        for (item in items) {
            val pointsArray = JSONArray()
            for (point in item.points) {
                pointsArray.put(
                    JSONArray().put(point.x.toDouble()).put(point.y.toDouble())
                )
            }
            array.put(
                JSONObject()
                    .put("client_id", item.clientId)
                    .put("mode", item.mode.wireName)
                    .put("points", pointsArray)
            )
        }
        preferences.edit().putString(KEY_PENDING, array.toString()).apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "circlerush_pending"
        const val KEY_PENDING = "pending"
        const val MAX_PENDING = 5
    }
}
