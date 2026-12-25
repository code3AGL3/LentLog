package com.lentlog.app.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.lentlog.app.LentLogApp
import com.lentlog.app.domain.DateUtils
import com.lentlog.app.domain.ReminderPlanner
import kotlinx.coroutines.flow.first

class DueDateReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? LentLogApp ?: return Result.failure()
        val settings = app.container.settingsStore.settings.first()
        if (!settings.remindersEnabled) {
            return Result.success()
        }

        val today = DateUtils.todayEpochDay()
        val summaries = app.container.loanRepository.getAllLoansWithRepayments()
            .map { it.toSummary(today) }

        val digest = ReminderPlanner.buildDigest(summaries, today)
        if (digest != null) {
            NotificationHelper.showReminderNotification(
                context = applicationContext,
                digest = digest,
                currencySymbol = settings.currencySymbol,
                formatMode = settings.numberFormatMode
            )
        }
        return Result.success()
    }
}
