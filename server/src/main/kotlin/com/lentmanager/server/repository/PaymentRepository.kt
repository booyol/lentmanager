package com.lentmanager.server.repository

import com.lentmanager.server.db.PaymentRecords
import com.lentmanager.server.dto.ManualEntryRequest
import com.lentmanager.server.dto.PaymentRecordDto
import com.lentmanager.server.dto.UnitMonthlyTotalDto
import com.lentmanager.server.matching.MatchResult
import com.lentmanager.server.model.MatchStatus
import com.lentmanager.server.sms.ParsedDeposit
import org.jetbrains.exposed.sql.ResultRow
import org.jetbrains.exposed.sql.SortOrder
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import org.jetbrains.exposed.sql.update

private val COUNTED_STATUSES = listOf(MatchStatus.AUTO_MATCHED, MatchStatus.MANUALLY_MATCHED, MatchStatus.MANUAL_ENTRY)

object PaymentRepository {

    fun monthlyTotals(yearMonth: String): List<UnitMonthlyTotalDto> = transaction {
        PaymentRecords.selectAll()
            .where {
                (PaymentRecords.targetYearMonth eq yearMonth) and
                    (PaymentRecords.matchStatus inList COUNTED_STATUSES.map { it.name })
            }
            .mapNotNull { row -> row[PaymentRecords.unitId]?.let { it to row[PaymentRecords.amount] } }
            .groupBy({ it.first }, { it.second })
            .map { (unitId, amounts) -> UnitMonthlyTotalDto(unitId, amounts.sum()) }
    }

    fun pendingReview(): List<PaymentRecordDto> = transaction {
        PaymentRecords.selectAll()
            .where { PaymentRecords.matchStatus eq MatchStatus.PENDING_REVIEW.name }
            .orderBy(PaymentRecords.receivedAt, SortOrder.DESC)
            .map { it.toDto() }
    }

    fun unmatched(): List<PaymentRecordDto> = transaction {
        PaymentRecords.selectAll()
            .where { PaymentRecords.matchStatus eq MatchStatus.UNMATCHED.name }
            .orderBy(PaymentRecords.receivedAt, SortOrder.DESC)
            .map { it.toDto() }
    }

    fun historyForUnit(unitId: Long): List<PaymentRecordDto> = transaction {
        PaymentRecords.selectAll()
            .where { PaymentRecords.unitId eq unitId }
            .orderBy(PaymentRecords.receivedAt, SortOrder.DESC)
            .map { it.toDto() }
    }

    fun assign(id: Long, unitId: Long): PaymentRecordDto? = transaction {
        val updated = PaymentRecords.update({ PaymentRecords.id eq id }) {
            it[PaymentRecords.unitId] = unitId
            it[matchStatus] = MatchStatus.MANUALLY_MATCHED.name
            it[matchNote] = null
        }
        if (updated == 0) return@transaction null
        PaymentRecords.selectAll().where { PaymentRecords.id eq id }.single().toDto()
    }

    fun manualEntry(request: ManualEntryRequest): PaymentRecordDto = transaction {
        val id = PaymentRecords.insert {
            it[unitId] = request.unitId
            it[amount] = request.amount
            it[depositorName] = "수동 입력"
            it[bankName] = null
            it[receivedAt] = System.currentTimeMillis()
            it[targetYearMonth] = request.yearMonth
            it[rawSmsText] = ""
            it[matchStatus] = MatchStatus.MANUAL_ENTRY.name
            it[matchNote] = request.note
            it[createdAt] = System.currentTimeMillis()
        } get PaymentRecords.id

        PaymentRecords.selectAll().where { PaymentRecords.id eq id }.single().toDto()
    }

    fun alreadyIngested(receivedAt: Long, rawSmsText: String): Boolean = transaction {
        !PaymentRecords.selectAll()
            .where { (PaymentRecords.receivedAt eq receivedAt) and (PaymentRecords.rawSmsText eq rawSmsText) }
            .empty()
    }

    fun insertFromSms(deposit: ParsedDeposit, receivedAt: Long, rawSmsText: String, match: MatchResult): PaymentRecordDto = transaction {
        val yearMonth = yearMonthOf(receivedAt)
        val id = PaymentRecords.insert {
            it[unitId] = match.unitId
            it[amount] = deposit.amount
            it[depositorName] = deposit.depositorName
            it[bankName] = deposit.bankName
            it[PaymentRecords.receivedAt] = receivedAt
            it[targetYearMonth] = yearMonth
            it[PaymentRecords.rawSmsText] = rawSmsText
            it[matchStatus] = match.status.name
            it[matchNote] = match.note
            it[createdAt] = System.currentTimeMillis()
        } get PaymentRecords.id

        PaymentRecords.selectAll().where { PaymentRecords.id eq id }.single().toDto()
    }

    private fun yearMonthOf(epochMillis: Long): String {
        val date = java.time.Instant.ofEpochMilli(epochMillis).atZone(java.time.ZoneId.systemDefault())
        return "%04d-%02d".format(date.year, date.monthValue)
    }

    private fun ResultRow.toDto() = PaymentRecordDto(
        id = this[PaymentRecords.id],
        unitId = this[PaymentRecords.unitId],
        amount = this[PaymentRecords.amount],
        depositorName = this[PaymentRecords.depositorName],
        bankName = this[PaymentRecords.bankName],
        receivedAt = this[PaymentRecords.receivedAt],
        targetYearMonth = this[PaymentRecords.targetYearMonth],
        rawSmsText = this[PaymentRecords.rawSmsText],
        matchStatus = MatchStatus.valueOf(this[PaymentRecords.matchStatus]),
        matchNote = this[PaymentRecords.matchNote],
    )
}
