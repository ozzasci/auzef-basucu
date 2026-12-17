package com.auzef.basucu.data

import android.content.Context
import java.text.SimpleDateFormat
import java.util.*

data class DailyGoalState(
    val todayCount: Int,
    val dailyTarget: Int,
    val streakDays: Int
)

object DailyGoalHelper {
    private const val PREFS = "auzef_daily_goal"
    private const val KEY_TARGET = "daily_target"
    private const val KEY_TODAY_DATE = "today_date"
    private const val KEY_TODAY_COUNT = "today_count"
    private const val KEY_LAST_ACTIVE_DATE = "last_active_date"
    private const val KEY_STREAK = "streak_days"

    private fun todayStr(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun yesterdayStr(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    fun getState(context: Context): DailyGoalState {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = todayStr()
        val yesterday = yesterdayStr()

        val target = prefs.getInt(KEY_TARGET, 20)
        val savedDate = prefs.getString(KEY_TODAY_DATE, "") ?: ""
        val todayCount = if (savedDate == today) prefs.getInt(KEY_TODAY_COUNT, 0) else 0

        val lastActive = prefs.getString(KEY_LAST_ACTIVE_DATE, "") ?: ""
        val streak = when (lastActive) {
            today, yesterday -> prefs.getInt(KEY_STREAK, 0)
            else -> 0
        }

        return DailyGoalState(todayCount = todayCount, dailyTarget = target, streakDays = streak)
    }

    fun setTarget(context: Context, target: Int): DailyGoalState {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_TARGET, target.coerceAtLeast(1))
            .apply()
        return getState(context)
    }

    fun recordQuestionAnswered(context: Context): DailyGoalState {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = todayStr()
        val yesterday = yesterdayStr()

        val savedDate = prefs.getString(KEY_TODAY_DATE, "") ?: ""
        val newCount = (if (savedDate == today) prefs.getInt(KEY_TODAY_COUNT, 0) else 0) + 1

        val lastActive = prefs.getString(KEY_LAST_ACTIVE_DATE, "") ?: ""
        val currentStreak = prefs.getInt(KEY_STREAK, 0)
        val newStreak = when (lastActive) {
            today -> currentStreak.coerceAtLeast(1)
            yesterday -> currentStreak + 1
            else -> 1
        }

        prefs.edit()
            .putString(KEY_TODAY_DATE, today)
            .putInt(KEY_TODAY_COUNT, newCount)
            .putString(KEY_LAST_ACTIVE_DATE, today)
            .putInt(KEY_STREAK, newStreak)
            .apply()

        return getState(context)
    }
}