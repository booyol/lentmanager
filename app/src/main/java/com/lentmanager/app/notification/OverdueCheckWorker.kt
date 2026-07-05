package com.lentmanager.app.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.lentmanager.app.LentManagerApp
import java.time.LocalDate

/**
 * 매일 한 번 실행되어, 납부일이 지났는데 이번 달 완납이 안 된 세대가 있으면 알림을 띄운다.
 * 판단에 필요한 세대/입금 데이터는 서버 API로 조회한다 (로컬에 도메인 데이터가 없음).
 * 서버에 로그인/연결이 안 돼 있으면 조용히 스킵한다 (WorkManager가 다음 주기에 다시 시도).
 */
class OverdueCheckWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as LentManagerApp).container

        return try {
            val today = LocalDate.now()
            val yearMonth = "%04d-%02d".format(today.year, today.monthValue)

            val units = container.apiClient.getUnits().filter { it.isActive }
            val totals = container.apiClient.monthlyTotals(yearMonth).associateBy({ it.unitId }, { it.total })

            val overdueRooms = units.filter { unit ->
                val paid = totals[unit.id] ?: 0L
                today.dayOfMonth > unit.dueDay && paid < unit.monthlyRent
            }.map { it.roomNumber }

            NotificationHelper.postOverdueNotification(applicationContext, overdueRooms)
            Result.success()
        } catch (e: Exception) {
            Result.success() // 서버 미연결 등으로 실패해도 다음 주기 재시도로 충분, 알림 실패로 앱을 방해하지 않음
        }
    }
}
