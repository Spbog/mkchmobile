package com.mkfunproj.mobilemkch.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import com.mkfunproj.mobilemkch.R

object NotificationHelper {
    private const val CHANNEL_ID = "mkch_threads"

    private fun ensureChannel(nm: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(CHANNEL_ID, "Новые треды", NotificationManager.IMPORTANCE_DEFAULT)
            nm.createNotificationChannel(ch)
        }
    }

    fun notifyThread(context: Context, board: String, threadId: Int, title: String) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureChannel(nm)
        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Новый тред /" + board + "/")
            .setContentText(title)
            .setAutoCancel(true)
            .build()
        nm.notify((board.hashCode() xor threadId), notif)
    }

    fun notifyTest(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureChannel(nm)
        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Тестовое уведомление")
            .setContentText("Новый тред: Тестовый тред в /test/")
            .setAutoCancel(true)
            .build()
        nm.notify(0x777777, notif)
    }
}


