package com.echo.accessibility.data

import android.content.Context
import androidx.room.withTransaction
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.echo.accessibility.EchoApplication
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.onStart
import java.util.concurrent.TimeUnit

class HistoryRepository(private val database: HistoryDatabase) {
    private val events = database.soundHistory()

    fun observe() = events.observe().onStart { expireOldEvents() }

    suspend fun add(event: SoundEvent) {
        database.withTransaction {
            expireOldEvents()
            events.add(event)
        }
    }

    suspend fun clear() = events.clear()

    suspend fun expireOldEvents() {
        events.deleteOlderThan(System.currentTimeMillis() - TimeUnit.DAYS.toMillis(30))
    }
}

class HistoryCleanupWorker(context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result = try {
        (applicationContext as EchoApplication).history.expireOldEvents()
        Result.success()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        Result.retry()
    }
}
