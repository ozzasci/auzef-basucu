package com.auzef.basucu.alarm

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.auzef.basucu.MainActivity

class QuizAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        AlarmHelper.createNotificationChannel(context)
        val qCount = intent.getIntExtra(AlarmHelper.EXTRA_QUESTION_COUNT, 5)

        // Bildirime tıklandığında MainActivity'yi doğrudan test modunda aç
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(AlarmHelper.EXTRA_FROM_NOTIFICATION, true)
            putExtra(AlarmHelper.EXTRA_QUESTION_COUNT, qCount)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            2001,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, AlarmHelper.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("AUZEF Test Zamanı!")
            .setContentText("Senin için $qCount soruluk hızlı bir tekrar testi hazır. Başlamak için dokun.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(3001, notification)

        // Ertesi günün aynı dakikasına tam zamanlı alarmı yeniden kur
        val prefs = context.getSharedPreferences(AlarmHelper.PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean("alarm_enabled", false)) {
            AlarmHelper.saveAndScheduleAlarm(
                context = context,
                enabled = true,
                hour = prefs.getInt("alarm_hour", 9),
                minute = prefs.getInt("alarm_minute", 0),
                questionCount = prefs.getInt("alarm_q_count", qCount)
            )
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val prefs = context.getSharedPreferences(AlarmHelper.PREFS_NAME, Context.MODE_PRIVATE)
            if (prefs.getBoolean("alarm_enabled", false)) {
                AlarmHelper.saveAndScheduleAlarm(
                    context = context,
                    enabled = true,
                    hour = prefs.getInt("alarm_hour", 9),
                    minute = prefs.getInt("alarm_minute", 0),
                    questionCount = prefs.getInt("alarm_q_count", 5)
                )
            }
        }
    }
}