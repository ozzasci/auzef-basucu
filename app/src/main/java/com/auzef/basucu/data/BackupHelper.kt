package com.auzef.basucu.data

import android.content.Context
import com.auzef.basucu.alarm.AlarmHelper
import com.auzef.basucu.alarm.AlarmSlotConfig
import com.google.gson.GsonBuilder

data class BackupSlot(
    val id: Int,
    val keyPrefix: String,
    val label: String,
    val enabled: Boolean,
    val hour: Int,
    val minute: Int
)

data class AppBackupData(
    val version: Int = 1,
    val exportDate: Long = System.currentTimeMillis(),
    val themeMode: String = "system",
    val fontScale: String = "normal",
    val soundEnabled: Boolean = true,
    val hapticEnabled: Boolean = true,
    val examName: String = "AUZEF Final",
    val examDay: Int = 10,
    val examMonth: Int = 1,
    val examYear: Int = 2027,
    val examSet: Boolean = false,
    val alarmQuestionCount: Int = 5,
    val alarmSlots: List<BackupSlot> = emptyList(),
    val starredIds: List<Long> = emptyList(),
    val testGecmisi: List<TestGecmisiEntity> = emptyList()
)

object BackupHelper {
    private val gson = GsonBuilder().setPrettyPrinting().create()

    suspend fun createBackupJson(context: Context, dao: AuzefDao): String {
        val prefs = context.getSharedPreferences(AlarmHelper.PREFS_NAME, Context.MODE_PRIVATE)
        val slots = AlarmHelper.getSlotConfigs(context).map {
            BackupSlot(it.id, it.keyPrefix, it.label, it.enabled, it.hour, it.minute)
        }
        val data = AppBackupData(
            themeMode = prefs.getString("theme_mode", "system") ?: "system",
            fontScale = prefs.getString("font_scale", "normal") ?: "normal",
            soundEnabled = prefs.getBoolean("sound_enabled", true),
            hapticEnabled = prefs.getBoolean("haptic_enabled", true),
            examName = prefs.getString("exam_name", "AUZEF Final") ?: "AUZEF Final",
            examDay = prefs.getInt("exam_day", 10),
            examMonth = prefs.getInt("exam_month", 1),
            examYear = prefs.getInt("exam_year", 2027),
            examSet = prefs.getBoolean("exam_set", false),
            alarmQuestionCount = prefs.getInt("alarm_q_count", 5),
            alarmSlots = slots,
            starredIds = StudyStateHelper.getStarredIds(context).toList(),
            testGecmisi = dao.getAllTestGecmisiList()
        )
        return gson.toJson(data)
    }

    suspend fun restoreFromBackupJson(context: Context, dao: AuzefDao, json: String): Result<AppBackupData> {
        return try {
            val data = gson.fromJson(json, AppBackupData::class.java)
                ?: return Result.failure(IllegalArgumentException("Geçersiz yedek dosyası."))

            // 1. Ayarları geri yükle
            val prefs = context.getSharedPreferences(AlarmHelper.PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putString("theme_mode", data.themeMode)
                .putString("font_scale", data.fontScale)
                .putBoolean("sound_enabled", data.soundEnabled)
                .putBoolean("haptic_enabled", data.hapticEnabled)
                .putString("exam_name", data.examName)
                .putInt("exam_day", data.examDay)
                .putInt("exam_month", data.examMonth)
                .putInt("exam_year", data.examYear)
                .putBoolean("exam_set", data.examSet)
                .putInt("alarm_q_count", data.alarmQuestionCount)
                .apply()

            // 2. Bildirim slotlarını geri yükle ve yeniden kur
            if (data.alarmSlots.isNotEmpty()) {
                val slots = data.alarmSlots.map {
                    AlarmSlotConfig(it.id, it.keyPrefix, it.label, it.enabled, it.hour, it.minute)
                }
                AlarmHelper.saveAndScheduleAll(context, slots, data.alarmQuestionCount)
            }

            // 3. Yıldızlı soruları geri yükle
            StudyStateHelper.clearAllStars(context)
            data.starredIds.forEach { StudyStateHelper.toggleStar(context, it) }

            // 4. Test geçmişini geri yükle
            dao.clearTestGecmisi()
            if (data.testGecmisi.isNotEmpty()) {
                val cleanList = data.testGecmisi.map { it.copy(id = 0) }
                dao.insertAllTestGecmisi(cleanList)
            }

            Result.success(data)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}