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
        val slotId = intent.getIntExtra(AlarmHelper.EXTRA_SLOT_ID, AlarmHelper.SLOT_MORNING)
        val slotLabel = intent.getStringExtra(AlarmHelper.EXTRA_SLOT_LABEL) ?: "Günlük"

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(AlarmHelper.EXTRA_FROM_NOTIFICATION, true)
            putExtra(AlarmHelper.EXTRA_QUESTION_COUNT, qCount)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            2000 + slotId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, AlarmHelper.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("AUZEF $slotLabel Test Zamanı!")
            .setContentText("Senin için $qCount soruluk hızlı bir tekrar testi hazır. Başlamak için dokun.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(3000 + slotId, notification)

        // Sadece çalan slotu ertesi günün aynı dakikasına yeniden kur
        val prefs = context.getSharedPreferences(AlarmHelper.PREFS_NAME, Context.MODE_PRIVATE)
        val savedCount = prefs.getInt("alarm_q_count", qCount)
        AlarmHelper.getSlotConfigs(context)
            .find { it.id == slotId && it.enabled }
            ?.let { AlarmHelper.scheduleSlot(context, it, savedCount) }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val prefs = context.getSharedPreferences(AlarmHelper.PREFS_NAME, Context.MODE_PRIVATE)
            val savedCount = prefs.getInt("alarm_q_count", 5)
            AlarmHelper.getSlotConfigs(context)
                .filter { it.enabled }
                .forEach { AlarmHelper.scheduleSlot(context, it, savedCount) }
        }
    }
}