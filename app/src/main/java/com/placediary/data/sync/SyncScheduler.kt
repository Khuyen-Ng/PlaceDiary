package com.placediary.data.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.CoroutineWorker
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.placediary.PlaceDiaryApp
import java.util.concurrent.TimeUnit

/**
 * Đưa việc đồng bộ vào WorkManager. Không dùng ràng buộc CONNECTED vì nó đòi mạng đã được Android kiểm chứng,
 * khiến đồng bộ không bao giờ chạy trên một số Wi-Fi; thay vào đó cứ chạy và tự thử lại nếu chưa có mạng.
 */
class SyncScheduler(context: Context) {

    private val workManager = WorkManager.getInstance(context)

    fun schedule() {
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.NOT_REQUIRED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        workManager.enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.APPEND_OR_REPLACE, request)
    }

    /** Kiểm tra định kỳ (tối thiểu 15 phút theo giới hạn của Android) để báo hoạt động mới của nhóm. */
    fun schedulePeriodicNotifications() {
        val request = PeriodicWorkRequestBuilder<NotificationWorker>(15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.NOT_REQUIRED).build())
            .build()
        workManager.enqueueUniquePeriodicWork(PERIODIC_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    private companion object {
        const val WORK_NAME = "placediary-sync"
        const val PERIODIC_NAME = "placediary-notify"
    }
}

class NotificationWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as PlaceDiaryApp).container
        val userId = container.sessionStore.currentUserId() ?: return Result.success()
        container.syncManager.sync()
        val since = container.sessionStore.lastNotifiedAt()
        if (since == null) {
            // Lần chạy đầu: chỉ đặt mốc, không báo dồn các thông báo cũ
            container.sessionStore.setLastNotifiedAt(System.currentTimeMillis())
            return Result.success()
        }
        val fresh = container.notificationRepository.unreadSince(userId, since)
        container.systemNotifier.show(fresh)
        fresh.maxOfOrNull { it.createdAt }?.let { container.sessionStore.setLastNotifiedAt(it) }
        return Result.success()
    }
}

class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as PlaceDiaryApp).container
        return if (container.syncManager.sync()) Result.success() else Result.retry()
    }
}
