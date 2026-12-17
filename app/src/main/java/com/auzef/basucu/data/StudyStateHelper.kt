package com.auzef.basucu.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

data class SavedQuizSession(
    val baslik: String,
    val kategori: String,
    val index: Int,
    val dogruSayisi: Int,
    val yanlisSayisi: Int,
    val soruIds: List<Long>
)

object StudyStateHelper {
    private const val PREFS = "auzef_study_state"
    private const val KEY_STARS = "starred_ids"
    private const val KEY_SAVED_SESSION = "saved_session_json"
    private val gson = Gson()

    fun getStarredIds(context: Context): Set<Long> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getStringSet(KEY_STARS, emptySet()) ?: emptySet()
        return raw.mapNotNull { it.toLongOrNull() }.toSet()
    }

    fun toggleStar(context: Context, soruId: Long): Set<Long> {
        val current = getStarredIds(context).toMutableSet()
        if (!current.add(soruId)) current.remove(soruId)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_STARS, current.map { it.toString() }.toSet())
            .apply()
        return current
    }

    fun saveSession(context: Context, session: SavedQuizSession) {
        val json = gson.toJson(session)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SAVED_SESSION, json)
            .apply()
    }

    fun loadSession(context: Context): SavedQuizSession? {
        val json = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_SAVED_SESSION, null) ?: return null
        return try {
            val type = object : TypeToken<SavedQuizSession>() {}.type
            gson.fromJson(json, type)
        } catch (_: Exception) {
            null
        }
    }

    fun clearSession(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_SAVED_SESSION)
            .apply()
    }

    fun clearAllStars(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_STARS)
            .apply()
    }
}