package com.lentmanager.app.sms

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkRequest
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.lentmanager.app.LentManagerApp
import com.lentmanager.app.data.SendStatus
import com.lentmanager.app.network.dto.SmsIngestRequest
import java.util.concurrent.TimeUnit

/**
 * SmsSendLog 한 행을 읽어 서버로 전달한다. 실패하면 WorkManager가 지수 백오프로 자동 재시도한다
 * (만료 없음, NetworkType.CONNECTED 제약) — docs/ARCHITECTURE.md "SMS 전달 신뢰성" 참고.
 */
class SmsForwardWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val logId = inputData.getLong(KEY_LOG_ID, -1)
        if (logId == -1L) return Result.failure()

        val container = (applicationContext as LentManagerApp).container
        val entry = container.sendLogDao.getById(logId) ?: return Result.failure()

        return try {
            container.apiClient.ingestSms(
                SmsIngestRequest(sender = entry.sender, body = entry.body, receivedAt = entry.receivedAt),
            )
            container.sendLogDao.update(
                entry.copy(status = SendStatus.SENT, attempts = entry.attempts + 1, lastAttemptAt = System.currentTimeMillis(), lastError = null),
            )
            Result.success()
        } catch (e: Exception) {
            container.sendLogDao.update(
                entry.copy(status = SendStatus.FAILED, attempts = entry.attempts + 1, lastAttemptAt = System.currentTimeMillis(), lastError = e.message),
            )
            Result.retry()
        }
    }

    companion object {
        private const val KEY_LOG_ID = "logId"

        fun enqueue(context: Context, logId: Long) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = OneTimeWorkRequestBuilder<SmsForwardWorker>()
                .setInputData(workDataOf(KEY_LOG_ID to logId))
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, WorkRequest.MIN_BACKOFF_MILLIS, TimeUnit.MILLISECONDS)
                .build()

            WorkManager.getInstance(context).enqueue(request)
        }
    }
}
