package com.echo.accessibility

import android.app.Application
import androidx.room.Room
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.echo.accessibility.data.AlertPreferences
import com.echo.accessibility.data.HistoryCleanupWorker
import com.echo.accessibility.data.HistoryDatabase
import com.echo.accessibility.data.HistoryRepository
import java.util.concurrent.TimeUnit

class EchoApplication : Application() {
    val history by lazy {
        val database = Room.databaseBuilder(this, HistoryDatabase::class.java, "echo.db").build()
        HistoryRepository(database)
    }
    val preferences by lazy { AlertPreferences(this) }

    override fun onCreate() {
        super.onCreate()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "expire-sound-history",
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<HistoryCleanupWorker>(1, TimeUnit.HOURS).build(),
        )
    }
}
