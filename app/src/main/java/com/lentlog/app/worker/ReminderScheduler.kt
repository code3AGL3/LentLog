package com.lentlog.app.worker

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

class ReminderScheduler(private val context: Context) {

    fun scheduleDailyReminder() {
        val initialDelayMinutes = computeInitialDelayMinutes(targetHour = 9, targetMinute = 0)
        val request = PeriodicWorkRequestBuilder<DueDateReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun cancelDailyReminder() {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    private fun computeInitialDelayMinutes(targetHour: Int, targetMinute: Int): Long {
        val now = LocalDateTime.now()
        var nextRun = now.with(LocalTime.of(targetHour, targetMinute))
        if (!nextRun.isAfter(now)) {
            nextRun = nextRun.plusDays(1)
        }
        return Duration.between(now, nextRun).toMinutes().coerceAtLeast(15L)
    }

    companion object {
        private const val WORK_NAME = "lentlog_daily_due_reminder"
    }
}
