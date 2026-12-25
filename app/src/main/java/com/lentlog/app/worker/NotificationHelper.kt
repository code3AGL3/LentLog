package com.lentlog.app.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.lentlog.app.MainActivity
import com.lentlog.app.R
import com.lentlog.app.domain.LoanDirection
import com.lentlog.app.domain.MoneyUtils
import com.lentlog.app.domain.NumberFormatMode
import com.lentlog.app.domain.ReminderDigest

object NotificationHelper {
    const val CHANNEL_ID = "lentlog_due_reminders"
    private const val NOTIFICATION_ID = 1001

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notification_channel_description)
        }
        manager.createNotificationChannel(channel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showReminderNotification(
        context: Context,
        digest: ReminderDigest,
        currencySymbol: String,
        formatMode: NumberFormatMode = NumberFormatMode.AUTO
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val formattedTotal = MoneyUtils.formatCurrency(
            digest.totalActionableMinor,
            currencySymbol,
            formatMode = formatMode
        )
        val title = when {
            digest.overdueCount > 0 && digest.dueTodayCount > 0 ->
                "${digest.overdueCount} overdue, ${digest.dueTodayCount} due today"
            digest.overdueCount == 1 -> "1 entry overdue"
            digest.overdueCount > 1 -> "${digest.overdueCount} entries overdue"
            digest.dueTodayCount == 1 -> "1 entry due today"
            else -> "${digest.dueTodayCount} entries due today"
        }

        val body = when {
            digest.lentActionableMinor > 0L && digest.borrowedActionableMinor > 0L -> {
                val owedToYou = MoneyUtils.formatCurrency(
                    digest.lentActionableMinor,
                    currencySymbol,
                    formatMode = formatMode
                )
                val youOwe = MoneyUtils.formatCurrency(
                    digest.borrowedActionableMinor,
                    currencySymbol,
                    formatMode = formatMode
                )
                "Including ${digest.firstBorrowerName} · $owedToYou owed to you, $youOwe you owe"
            }
            digest.overdueCount + digest.dueTodayCount == 1 -> {
                val directionPhrase = if (digest.firstDirection == LoanDirection.BORROWED) {
                    "you owe"
                } else {
                    "owed to you"
                }
                "${digest.firstBorrowerName} · $formattedTotal $directionPhrase"
            }
            digest.borrowedActionableMinor > 0L ->
                "Including ${digest.firstBorrowerName} · $formattedTotal you owe"
            else ->
                "Including ${digest.firstBorrowerName} · $formattedTotal owed to you"
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Permission may have been revoked between check and notify
        }
    }
}
