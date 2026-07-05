package com.lentmanager.server.db

import org.jetbrains.exposed.sql.ReferenceOption
import org.jetbrains.exposed.sql.Table

object Units : Table("units") {
    val id = long("id").autoIncrement()
    val roomNumber = text("room_number")
    val tenantName = text("tenant_name")
    val monthlyRent = long("monthly_rent")
    val dueDay = integer("due_day")
    val isActive = bool("is_active").default(true)
    val memo = text("memo").nullable()
    val createdAt = long("created_at")

    override val primaryKey = PrimaryKey(id)
}

object DepositorAliases : Table("depositor_aliases") {
    val id = long("id").autoIncrement()
    val unitId = long("unit_id").references(Units.id, onDelete = ReferenceOption.CASCADE)
    val alias = text("alias")

    override val primaryKey = PrimaryKey(id)
}

object PaymentRecords : Table("payment_records") {
    val id = long("id").autoIncrement()
    val unitId = (long("unit_id").references(Units.id, onDelete = ReferenceOption.SET_NULL)).nullable()
    val amount = long("amount")
    val depositorName = text("depositor_name")
    val bankName = text("bank_name").nullable()
    val receivedAt = long("received_at")
    val targetYearMonth = varchar("target_year_month", 7)
    val rawSmsText = text("raw_sms_text")
    val matchStatus = varchar("match_status", 32)
    val matchNote = text("match_note").nullable()
    val createdAt = long("created_at")

    override val primaryKey = PrimaryKey(id)
}

object Users : Table("users") {
    val id = long("id").autoIncrement()
    val username = varchar("username", 64).uniqueIndex()
    val passwordHash = text("password_hash")

    override val primaryKey = PrimaryKey(id)
}
