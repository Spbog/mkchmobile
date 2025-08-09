package com.mkfunproj.mobilemkch.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.mkfunproj.mobilemkch.data.ApiClient
import com.mkfunproj.mobilemkch.data.SettingsStore
import com.mkfunproj.mobilemkch.data.SubscriptionsStore
import com.mkfunproj.mobilemkch.util.NotificationHelper
import kotlinx.coroutines.flow.first

class ThreadsCheckWorker(appContext: Context, workerParams: WorkerParameters) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result {
        val settings = SettingsStore(applicationContext).data.first()
        if (!settings.notificationsEnabled) return Result.success()
        val subs = SubscriptionsStore(applicationContext).flow.first()
        if (subs.isEmpty()) return Result.success()
        val api = ApiClient(applicationContext)
        var notified = 0
        subs.forEach { board ->
            try {
                val list = api.checkNewThreads(board)
                list.forEach { t ->
                    NotificationHelper.notifyThread(applicationContext, board, t.id, t.title)
                    notified += 1
                }
            } catch (_: Throwable) {}
        }
        return Result.success()
    }
}


