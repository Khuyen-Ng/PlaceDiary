package com.placediary.data.notify

import android.Manifest
import android.annotation.SuppressLint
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
import com.placediary.MainActivity
import com.placediary.R
import com.placediary.data.local.NotificationEntity

/** Hiện thông báo của hệ điều hành khi nhóm có hoạt động mới (kể cả lúc không mở app). */
class SystemNotifier(private val context: Context) {

    fun createChannel() {
        val channel = NotificationChannel(CHANNEL_ID, "Hoạt động của nhóm", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "Check-in mới và thành viên mới trong nhóm của bạn"
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun canPost(): Boolean =
        (Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()

    @SuppressLint("MissingPermission") // đã kiểm tra trong canPost()
    fun show(items: List<NotificationEntity>) {
        if (items.isEmpty() || !canPost()) return
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val manager = NotificationManagerCompat.from(context)
        items.forEach { item ->
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_bell)
                .setContentTitle(item.content)
                .setContentText(item.detail.ifBlank { null })
                .setStyle(NotificationCompat.BigTextStyle().bigText(item.detail.ifBlank { item.content }))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
            manager.notify(item.id.hashCode(), notification)
        }
    }

    private companion object {
        const val CHANNEL_ID = "group_activity"
    }
}
