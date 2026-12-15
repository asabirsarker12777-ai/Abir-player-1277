package com.example.data.update

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.BuildConfig
import com.example.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class UpdateCheckWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val prefs = UserPreferencesRepository(applicationContext)
        val settings = prefs.settingsFlow.first()
        if (!settings.autoCheckUpdates || settings.updateManifestUrl.isBlank()) {
            return@withContext Result.success()
        }

        val checkResult = AppUpdateManager.checkForUpdate(
            rawManifestUrl = settings.updateManifestUrl,
            currentVersionCode = BuildConfig.VERSION_CODE,
            currentVersionName = BuildConfig.VERSION_NAME
        )

        checkResult.fold(
            onSuccess = { outcome ->
                when (outcome) {
                    is UpdateCheckOutcome.UpdateFound -> {
                        val versionKey = UpdateNotificationHelper.buildVersionKey(outcome.info)
                        if (settings.lastNotifiedUpdateKey != versionKey) {
                            val posted = UpdateNotificationHelper.showUpdateAvailableNotification(
                                context = applicationContext,
                                info = outcome.info
                            )
                            if (posted) {
                                prefs.setLastNotifiedUpdateKey(versionKey)
                            }
                        }
                    }
                    is UpdateCheckOutcome.AlreadyLatest -> {
                        if (!settings.lastNotifiedUpdateKey.isNullOrBlank()) {
                            prefs.setLastNotifiedUpdateKey(null)
                        }
                        UpdateNotificationHelper.cancelUpdateNotification(applicationContext)
                    }
                }
                Result.success()
            },
            onFailure = {
                if (runAttemptCount < MAX_RETRY_ATTEMPTS) Result.retry() else Result.success()
            }
        )
    }

    private companion object {
        const val MAX_RETRY_ATTEMPTS = 2
    }
}

object UpdateCheckScheduler {

    private const val PERIODIC_WORK_NAME = "abir_periodic_app_update_check"
    private const val REPEAT_INTERVAL_HOURS = 6L
    private const val FLEX_INTERVAL_HOURS = 1L

    fun syncSchedule(context: Context, enabled: Boolean) {
        if (enabled) {
            schedulePeriodicChecks(context)
        } else {
            cancelPeriodicChecks(context)
        }
    }

    fun schedulePeriodicChecks(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<UpdateCheckWorker>(
            REPEAT_INTERVAL_HOURS,
            TimeUnit.HOURS,
            FLEX_INTERVAL_HOURS,
            TimeUnit.HOURS
        )
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30L, TimeUnit.MINUTES)
            .build()

        runCatching {
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }

    fun cancelPeriodicChecks(context: Context) {
        runCatching {
            WorkManager.getInstance(context.applicationContext).cancelUniqueWork(PERIODIC_WORK_NAME)
        }
        UpdateNotificationHelper.cancelUpdateNotification(context.applicationContext)
    }
}
