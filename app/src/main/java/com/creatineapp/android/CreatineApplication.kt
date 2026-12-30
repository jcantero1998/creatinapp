package com.creatineapp.android

import android.app.Application
import com.creatineapp.android.data.CreatineRepository
import com.creatineapp.android.notifications.NotificationHelper

class CreatineApplication : Application() {
    val repository: CreatineRepository by lazy { CreatineRepository(this) }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)
    }
}
