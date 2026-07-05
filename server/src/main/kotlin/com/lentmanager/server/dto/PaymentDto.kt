package com.lentmanager.server.dto

import com.lentmanager.server.model.MatchStatus
import kotlinx.serialization.Serializable

@Serializable
data class PaymentRecordDto(
    val id: Long,
    val unitId: Long?,
    val amount: Long,
    val depositorName: String,
    val bankName: String?,
    val receivedAt: Long,
    val targetYearMonth: String,
    val rawSmsText: String,
    val matchStatus: MatchStatus,
    val matchNote: String?,
)

@Serializable
data class UnitMonthlyTotalDto(
    val unitId: Long,
    val total: Long,
)

@Serializable
data class AssignPaymentRequest(
    val unitId: Long,
)

@Serializable
data class ManualEntryRequest(
    val unitId: Long,
    val amount: Long,
    val yearMonth: String,
    val note: String? = null,
)
