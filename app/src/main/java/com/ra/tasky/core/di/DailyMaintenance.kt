package com.ra.tasky.core.di

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

class DailyMaintenance(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        applicationContext.graph.refresh()
        return Result.success()
    }

    companion object {
        fun schedule(context: Context) {
            val now = ZonedDateTime.now()
            val midnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
            val work = PeriodicWorkRequestBuilder<DailyMaintenance>(1, TimeUnit.DAYS)
                .setInitialDelay(Duration.between(now, midnight))
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork("daily", ExistingPeriodicWorkPolicy.KEEP, work)
        }
    }
}
