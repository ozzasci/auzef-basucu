package com.auzef.basucu.alarm

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

data class AlarmSlotConfig(
    val id: Int,
    val keyPrefix: String,
    val label: String,
    val enabled: Boolean,
    val hour: Int,
    val minute: Int
)

object AlarmHelper {
    const val CHANNEL_ID = "auzef_quiz_channel"
    const val EXTRA_QUESTION_COUNT = "extra_question_count"
    const val EXTRA_FROM_NOTIFICATION = "extra_from_notification"
    const val EXTRA_SLOT_ID = "extra_slot_id"
    const val EXTRA_SLOT_LABEL = "extra_slot_label"
    const val PREFS_NAME = "auzef_prefs"

    const val SLOT_MORNING = 1001
    const val SLOT_NOON = 1002
    const val SLOT_EVENING = 1003

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "AUZEF Test Hatırlatıcıları",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Sabah, Öğle ve Akşam zaman ayarlı mini test bildirimleri"
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun getSlotConfigs(context: Context): List<AlarmSlotConfig> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return listOf(
            AlarmSlotConfig(
                id = SLOT_MORNING,
                keyPrefix = "morning",
                label = "Sabah",
                enabled = prefs.getBoolean("morning_enabled", prefs.getBoolean("alarm_enabled", false)),
                hour = prefs.getInt("morning_hour", prefs.getInt("alarm_hour", 9)),
                minute = prefs.getInt("morning_minute", prefs.getInt("alarm_minute", 0))
            ),
            AlarmSlotConfig(
                id = SLOT_NOON,
                keyPrefix = "noon",
                label = "Öğle",
                enabled = prefs.getBoolean("noon_enabled", false),
                hour = prefs.getInt("noon_hour", 13),
                minute = prefs.getInt("noon_minute", 30)
            ),
            AlarmSlotConfig(
                id = SLOT_EVENING,
                keyPrefix = "evening",
                label = "Akşam",
                enabled = prefs.getBoolean("evening_enabled", false),
                hour = prefs.getInt("evening_hour", 20),
                minute = prefs.getInt("evening_minute", 30)
            )
        )
    }

    fun saveAndScheduleAll(context: Context, slots: List<AlarmSlotConfig>, questionCount: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit().putInt("alarm_q_count", questionCount)
        slots.forEach { slot ->
            editor.putBoolean("${slot.keyPrefix}_enabled", slot.enabled)
            editor.putInt("${slot.keyPrefix}_hour", slot.hour)
            editor.putInt("${slot.keyPrefix}_minute", slot.minute)
        }
        editor.apply()

        slots.forEach { slot ->
            scheduleSlot(context, slot, questionCount)
        }
    }

    fun scheduleSlot(context: Context, slot: AlarmSlotConfig, questionCount: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, QuizAlarmReceiver::class.java).apply {
            putExtra(EXTRA_QUESTION_COUNT, questionCount)
            putExtra(EXTRA_SLOT_ID, slot.id)
            putExtra(EXTRA_SLOT_LABEL, slot.label)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            slot.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!slot.enabled) {
            alarmManager.cancel(pendingIntent)
            return
        }

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, slot.hour)
            set(Calendar.MINUTE, slot.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                pendingIntent
            )
        }
    }
}