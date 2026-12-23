package com.lentlog.app

import android.app.Application
import com.lentlog.app.data.repository.AppContainer
import com.lentlog.app.worker.NotificationHelper

class LentLogApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.ensureChannel(this)
    }
}
