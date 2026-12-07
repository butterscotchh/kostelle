package org.umn.utsmap.notification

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
import org.umn.utsmap.MainActivity
import org.umn.utsmap.R
import kotlin.math.absoluteValue

object KostellaNotificationHelper {
    const val CHANNEL_BILLING_ID = "kostella_billing"
    const val CHANNEL_SYNC_ID = "kostella_sync"

    fun requiresRuntimePermission(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun ensureNotificationChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val billingChannel = NotificationChannel(
            CHANNEL_BILLING_ID,
            "Tagihan & Pengajuan Sewa",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifikasi tagihan kos baru dan status persetujuan pengajuan sewa."
        }

        val syncChannel = NotificationChannel(
            CHANNEL_SYNC_ID,
            "Sinkronisasi Otomatis",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Konfirmasi saat perubahan offline selesai disinkronkan ke cloud."
        }

        manager.createNotificationChannel(billingChannel)
        manager.createNotificationChannel(syncChannel)
    }

    fun showBillingNotification(
        context: Context,
        title: String,
        message: String,
        idKey: String
    ) {
        postNotification(
            context = context,
            channelId = CHANNEL_BILLING_ID,
            notificationId = 1000 + (idKey.hashCode().absoluteValue % 50000),
            title = title,
            message = message,
            priority = NotificationCompat.PRIORITY_HIGH
        )
    }

    fun showApplicationStatusNotification(
        context: Context,
        title: String,
        message: String,
        idKey: String
    ) {
        postNotification(
            context = context,
            channelId = CHANNEL_BILLING_ID,
            notificationId = 2000 + (idKey.hashCode().absoluteValue % 50000),
            title = title,
            message = message,
            priority = NotificationCompat.PRIORITY_HIGH
        )
    }

    fun showSyncCompletedNotification(
        context: Context,
        syncedItemCount: Int
    ) {
        if (syncedItemCount <= 0) return
        val title = "Sinkronisasi Cloud Selesai"
        val message = "$syncedItemCount perubahan lokal berhasil dikirim ke server Supabase."
        postNotification(
            context = context,
            channelId = CHANNEL_SYNC_ID,
            notificationId = 9001,
            title = title,
            message = message,
            priority = NotificationCompat.PRIORITY_DEFAULT
        )
    }

    private fun postNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        message: String,
        priority: Int
    ) {
        if (!hasNotificationPermission(context)) return
        ensureNotificationChannels(context)

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_kostella_notif)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(priority)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }
}
