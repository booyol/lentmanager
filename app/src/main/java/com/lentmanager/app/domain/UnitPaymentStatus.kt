package com.lentmanager.app.domain

import com.lentmanager.app.network.dto.UnitDto
import com.lentmanager.app.network.dto.UnitMonthlyTotalDto
import java.time.LocalDate
import java.time.YearMonth

enum class PaymentStatus { PAID, UNPAID, OVERDUE }

data class UnitPaymentStatus(
    val unit: UnitDto,
    val paidAmount: Long,
    val status: PaymentStatus,
) {
    val progress: Float
        get() = if (unit.monthlyRent <= 0) 0f else (paidAmount.toFloat() / unit.monthlyRent).coerceIn(0f, 1f)
}

/** docs/DATA_MODEL.md의 완납/미납/연체 계산 로직. 조회 대상 달이 과거면 미납은 곧 연체로 취급한다. */
fun computeUnitPaymentStatuses(
    units: List<UnitDto>,
    totals: List<UnitMonthlyTotalDto>,
    yearMonth: YearMonth,
    today: LocalDate = LocalDate.now(),
): List<UnitPaymentStatus> {
    val totalByUnit = totals.associateBy({ it.unitId }, { it.total })
    val isPastMonth = yearMonth < YearMonth.from(today)

    return units.map { unit ->
        val paid = totalByUnit[unit.id] ?: 0L
        val fullyPaid = paid >= unit.monthlyRent

        val status = when {
            fullyPaid -> PaymentStatus.PAID
            isPastMonth -> PaymentStatus.OVERDUE
            yearMonth == YearMonth.from(today) && today.dayOfMonth > unit.dueDay -> PaymentStatus.OVERDUE
            else -> PaymentStatus.UNPAID
        }

        UnitPaymentStatus(unit, paid, status)
    }
}
