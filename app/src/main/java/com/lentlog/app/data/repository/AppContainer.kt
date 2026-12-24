package com.lentlog.app.data.repository

import android.content.Context
import com.lentlog.app.data.local.LentLogDatabase
import com.lentlog.app.data.preferences.SettingsStore
import com.lentlog.app.worker.ReminderScheduler

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: LentLogDatabase by lazy { LentLogDatabase.getInstance(appContext) }
    val loanRepository: LoanRepository by lazy { RoomLoanRepository(database.loanDao(), database) }
    val settingsStore: SettingsStore by lazy { SettingsStore(appContext) }
    val reminderScheduler: ReminderScheduler by lazy { ReminderScheduler(appContext) }
}
