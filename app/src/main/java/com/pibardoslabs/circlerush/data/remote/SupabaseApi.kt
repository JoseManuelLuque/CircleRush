package com.pibardoslabs.circlerush.data.remote

import android.content.Context
import com.pibardoslabs.circlerush.BuildConfig
import com.pibardoslabs.circlerush.domain.model.DrawingPoint
import com.pibardoslabs.circlerush.domain.model.GameMode
import com.pibardoslabs.circlerush.domain.model.LeaderboardEntry
import com.pibardoslabs.circlerush.domain.model.ModeRanking
import com.pibardoslabs.circlerush.domain.model.PlayerProfile
import com.pibardoslabs.circlerush.domain.model.RemoteException
import com.pibardoslabs.circlerush.domain.model.SubmitDrawingOutcome
import com.pibardoslabs.circlerush.domain.scoring.AnalysisError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.net.HttpURLConnection
import java.net.URL

class SupabaseApi(
    baseUrl: String = BuildConfig.SUPABASE_URL,
    private val publishableKey: String = BuildConfig.SUPABASE_PUBLISHABLE_KEY,
    context: Context
) {
    private val baseUrl = baseUrl.trim().trimEnd('/')
    private val preferences = context.applicationContext.getSharedPreferences(
        SESSION_PREFERENCES,
        Context.MODE_PRIVATE
    )
    private val authMutex = Mutex()

    val isConfigured: Boolean
        get() = baseUrl.isNotBlank() && publishableKey.isNotBlank()

    suspend fun getProfile(): PlayerProfile {
        val response = rpc("get_my_profile", JSONObject())
        val array = JSONArray(response)
        val obj = array.getJSONObject(0)
        return parseProfile(obj)
    }

    suspend fun updateUsername(username: String): PlayerProfile {
        val body = JSONObject().put("p_username", username.trim())
        rpc("update_username", body)
        return getProfile()
    }

    suspend fun getGlobalLeaderboard(limit: Int, mode: GameMode): List<LeaderboardEntry> {
        val body = JSONObject().put("p_limit", limit).put("p_mode", mode.wireName)
        return parseLeaderboard(rpc("get_global_leaderboard", body))
    }

    suspend fun getWeeklyLeaderboard(limit: Int, mode: GameMode): List<LeaderboardEntry> {
        val body = JSONObject().put("p_limit", limit).put("p_mode", mode.wireName)
        return parseLeaderboard(rpc("get_weekly_leaderboard", body))
    }

    suspend fun getFriendsLeaderboard(mode: GameMode): List<LeaderboardEntry> {
        val body = JSONObject().put("p_mode", mode.wireName)
        return parseLeaderboard(rpc("get_friends_leaderboard", body))
    }

    suspend fun getMyModeRankings(): Map<GameMode, ModeRanking> {
        val response = rpc("get_my_mode_rankings", JSONObject())
        val array = JSONArray(response)
        val result = linkedMapOf<GameMode, ModeRanking>()
        for (index in 0 until array.length()) {
            val obj = array.getJSONObject(index)
            val mode = GameMode.fromWire(obj.optString("mode"))
            result[mode] = ModeRanking(
                mode = mode,
                bestScore = jsonDouble(obj, "best_score"),
                globalRank = jsonIntOrNull(obj, "global_rank"),
                weeklyBest = jsonDouble(obj, "weekly_best"),
                weeklyRank = jsonIntOrNull(obj, "weekly_rank")
            )
        }
        return result
    }

    suspend fun addFriendByCode(code: String): String {
        val body = JSONObject().put("p_code", code.trim().uppercase())
        val response = rpc("add_friend_by_code", body)
        return parseJsonString(response)
    }

    suspend fun removeFriendByUsername(username: String): Boolean {
        val body = JSONObject().put("p_username", username)
        val response = rpc("remove_friend_by_username", body)
        return (JSONTokener(response).nextValue() as? Boolean) ?: false
    }

    suspend fun deleteAccount() {
        authorizedFunction("delete-account", JSONObject())
        preferences.edit().clear().apply()
    }

    suspend fun submitDrawing(
        points: List<DrawingPoint>,
        mode: GameMode,
        clientId: String
    ): SubmitDrawingOutcome {
        if (!isConfigured) throw RemoteException("not_configured")

        return try {
            val pointsArray = JSONArray()
            for (point in points) {
                pointsArray.put(
                    JSONObject()
                        .put("x", point.x.toDouble())
                        .put("y", point.y.toDouble())
                )
            }
            val payload = JSONObject()
                .put("points", pointsArray)
                .put("mode", mode.wireName)
                .put("client_id", clientId)
            val result = authorizedFunction("submit-drawing", payload)
            val json = JSONObject(result)
            if (!json.optBoolean("valid", false)) {
                val errorCode = json.optString("error")
                val analysisError = runCatching { AnalysisError.valueOf(errorCode) }.getOrNull()
                SubmitDrawingOutcome.Invalid(analysisError)
            } else {
                SubmitDrawingOutcome.Saved(
                    score = jsonDouble(json, "score"),
                    bestScore = jsonDouble(json, "best_score"),
                    gamesPlayed = jsonIntOrNull(json, "games_played") ?: 0,
                    isNewBest = json.optBoolean("is_new_best", false),
                    globalRank = jsonIntOrNull(json, "global_rank")
                )
            }
        } catch (error: RemoteException) {
            SubmitDrawingOutcome.Failed(error.code)
        } catch (error: Exception) {
            SubmitDrawingOutcome.Failed("network_error")
        }
    }

    private suspend fun rpc(name: String, body: JSONObject): String {
        if (!isConfigured) throw RemoteException("not_configured")
        return try {
            var session = ensureSession()
            var result = postRpc(name, body, session.accessToken)
            if (result.status == 401) {
                session = ensureSession(forceRefresh = true)
                result = postRpc(name, body, session.accessToken)
            }
            if (result.status !in 200..299) {
                throw RemoteException(parseErrorCode(result.body, "server_error"))
            }
            result.body
        } catch (error: RemoteException) {
            throw error
        } catch (error: Exception) {
            throw RemoteException("network_error", error)
        }
    }

    private suspend fun authorizedFunction(name: String, body: JSONObject): String {
        if (!isConfigured) throw RemoteException("not_configured")
        return try {
            var session = ensureSession()
            var result = postFunction(name, body, session.accessToken)
            if (result.status == 401) {
                session = ensureSession(forceRefresh = true)
                result = postFunction(name, body, session.accessToken)
            }
            if (result.status !in 200..299) {
                throw RemoteException(parseErrorCode(result.body, "server_error"))
            }
            result.body
        } catch (error: RemoteException) {
            throw error
        } catch (error: Exception) {
            throw RemoteException("network_error", error)
        }
    }

    private suspend fun postRpc(name: String, body: JSONObject, token: String): HttpResult {
        return withContext(Dispatchers.IO) {
            rawRequest(
                method = "POST",
                url = "$baseUrl/rest/v1/rpc/$name",
                headers = mapOf(
                    "apikey" to publishableKey,
                    "Authorization" to "Bearer $token"
                ),
                body = body.toString()
            )
        }
    }

    private suspend fun postFunction(name: String, body: JSONObject, token: String): HttpResult {
        return withContext(Dispatchers.IO) {
            rawRequest(
                method = "POST",
                url = "$baseUrl/functions/v1/$name",
                headers = mapOf(
                    "apikey" to publishableKey,
                    "Authorization" to "Bearer $token"
                ),
                body = body.toString()
            )
        }
    }

    private suspend fun ensureSession(forceRefresh: Boolean = false): Session {
        return authMutex.withLock {
            if (!isConfigured) throw RemoteException("not_configured")

            val stored = loadSession()
            val nowSeconds = System.currentTimeMillis() / 1000L
            if (!forceRefresh && stored != null && stored.expiresAt > nowSeconds + 60L) {
                return@withLock stored
            }

            if (stored != null && stored.refreshToken.isNotBlank()) {
                val refreshed = runCatching { refreshSession(stored.refreshToken) }.getOrNull()
                if (refreshed != null) return@withLock refreshed
            }

            signInAnonymously()
        }
    }

    private suspend fun signInAnonymously(): Session {
        val result = withContext(Dispatchers.IO) {
            rawRequest(
                method = "POST",
                url = "$baseUrl/auth/v1/signup",
                headers = mapOf("apikey" to publishableKey),
                body = "{}"
            )
        }
        if (result.status !in 200..299) {
            throw RemoteException(parseErrorCode(result.body, "auth_error"))
        }
        return saveSession(JSONObject(result.body))
    }

    private suspend fun refreshSession(refreshToken: String): Session {
        val result = withContext(Dispatchers.IO) {
            rawRequest(
                method = "POST",
                url = "$baseUrl/auth/v1/token?grant_type=refresh_token",
                headers = mapOf("apikey" to publishableKey),
                body = JSONObject().put("refresh_token", refreshToken).toString()
            )
        }
        if (result.status !in 200..299) {
            throw RemoteException(parseErrorCode(result.body, "auth_error"))
        }
        return saveSession(JSONObject(result.body))
    }

    private fun loadSession(): Session? {
        val token = preferences.getString(KEY_ACCESS_TOKEN, null) ?: return null
        val userId = preferences.getString(KEY_USER_ID, null) ?: return null
        val refresh = preferences.getString(KEY_REFRESH_TOKEN, "") ?: ""
        val expiresAt = preferences.getLong(KEY_EXPIRES_AT, 0L)
        if (token.isBlank() || userId.isBlank()) return null
        return Session(token, refresh, expiresAt, userId)
    }

    private fun saveSession(json: JSONObject): Session {
        val accessToken = json.optString("access_token")
        val refreshToken = json.optString("refresh_token")
        val expiresAt = if (json.has("expires_at") && !json.isNull("expires_at")) {
            json.optLong("expires_at")
        } else {
            System.currentTimeMillis() / 1000L + json.optLong("expires_in", 3600L)
        }
        val userId = json.optJSONObject("user")?.optString("id").orEmpty()
        if (accessToken.isBlank() || userId.isBlank()) {
            throw RemoteException("auth_error")
        }
        preferences.edit()
            .putString(KEY_ACCESS_TOKEN, accessToken)
            .putString(KEY_REFRESH_TOKEN, refreshToken)
            .putLong(KEY_EXPIRES_AT, expiresAt)
            .putString(KEY_USER_ID, userId)
            .apply()
        return Session(accessToken, refreshToken, expiresAt, userId)
    }

    private fun rawRequest(
        method: String,
        url: String,
        headers: Map<String, String>,
        body: String?
    ): HttpResult {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = 25_000
            setRequestProperty("Accept", "application/json")
            headers.forEach { (key, value) -> setRequestProperty(key, value) }
        }
        try {
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connection.outputStream.use { output ->
                    output.write(body.toByteArray(Charsets.UTF_8))
                }
            }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            return HttpResult(status, text)
        } finally {
            connection.disconnect()
        }
    }

    private fun parseProfile(obj: JSONObject): PlayerProfile {
        return PlayerProfile(
            id = obj.optString("id"),
            username = obj.optString("username"),
            friendCode = obj.optString("friend_code"),
            bestScore = jsonDouble(obj, "best_score"),
            gamesPlayed = jsonIntOrNull(obj, "games_played") ?: 0,
            globalRank = jsonIntOrNull(obj, "global_rank"),
            weeklyBest = jsonDouble(obj, "weekly_best"),
            weeklyRank = jsonIntOrNull(obj, "weekly_rank")
        )
    }

    private fun parseLeaderboard(raw: String): List<LeaderboardEntry> {
        val array = JSONArray(raw)
        val result = ArrayList<LeaderboardEntry>(array.length())
        for (index in 0 until array.length()) {
            val obj = array.getJSONObject(index)
            result.add(
                LeaderboardEntry(
                    rank = jsonIntOrNull(obj, "rank") ?: (index + 1),
                    username = obj.optString("username"),
                    bestScore = jsonDouble(obj, "best_score"),
                    isMe = obj.optBoolean("is_me", false)
                )
            )
        }
        return result
    }

    private fun parseJsonString(raw: String): String {
        return (JSONTokener(raw).nextValue() as? String) ?: raw.trim('"')
    }

    private fun parseErrorCode(raw: String, fallback: String): String {
        if (raw.isBlank()) return fallback
        return try {
            val obj = JSONObject(raw)
            val candidates = listOf("message", "msg", "error_description", "error", "code")
            candidates.firstNotNullOfOrNull { key ->
                obj.optString(key).takeIf { it.isNotBlank() }
            } ?: fallback
        } catch (_: Exception) {
            fallback
        }
    }

    private fun jsonDouble(obj: JSONObject, key: String): Double {
        return when (val value = obj.opt(key)) {
            is Number -> value.toDouble()
            is String -> value.toDoubleOrNull() ?: 0.0
            else -> 0.0
        }
    }

    private fun jsonIntOrNull(obj: JSONObject, key: String): Int? {
        return when (val value = obj.opt(key)) {
            null, JSONObject.NULL -> null
            is Number -> value.toInt()
            is String -> value.toIntOrNull()
            else -> null
        }
    }

    private data class Session(
        val accessToken: String,
        val refreshToken: String,
        val expiresAt: Long,
        val userId: String
    )

    private data class HttpResult(
        val status: Int,
        val body: String
    )

    private companion object {
        const val SESSION_PREFERENCES = "circlerush_session"
        const val KEY_ACCESS_TOKEN = "access_token"
        const val KEY_REFRESH_TOKEN = "refresh_token"
        const val KEY_EXPIRES_AT = "expires_at"
        const val KEY_USER_ID = "user_id"
    }
}
