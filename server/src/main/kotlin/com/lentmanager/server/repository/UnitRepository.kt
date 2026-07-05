package com.lentmanager.server.repository

import com.lentmanager.server.db.DepositorAliases
import com.lentmanager.server.db.Units
import com.lentmanager.server.dto.UnitDto
import com.lentmanager.server.matching.UnitCandidate
import org.jetbrains.exposed.sql.ResultRow
import org.jetbrains.exposed.sql.SqlExpressionBuilder
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import org.jetbrains.exposed.sql.update

object UnitRepository {

    fun findAll(): List<UnitDto> = transaction {
        Units.selectAll().orderBy(Units.roomNumber).map { it.toDto() }
    }

    fun findActiveCandidates(): List<UnitCandidate> = transaction {
        Units.selectAll().where { Units.isActive eq true }.map { row ->
            val aliases = DepositorAliases.selectAll().where { DepositorAliases.unitId eq row[Units.id] }
                .map { it[DepositorAliases.alias] }
            UnitCandidate(
                id = row[Units.id],
                roomNumber = row[Units.roomNumber],
                monthlyRent = row[Units.monthlyRent],
                aliases = aliases,
            )
        }
    }

    fun create(dto: UnitDto): UnitDto = transaction {
        val id = Units.insert {
            it[roomNumber] = dto.roomNumber
            it[tenantName] = dto.tenantName
            it[monthlyRent] = dto.monthlyRent
            it[dueDay] = dto.dueDay
            it[isActive] = dto.isActive
            it[memo] = dto.memo
            it[createdAt] = System.currentTimeMillis()
        } get Units.id

        replaceAliases(id, dto.aliases)
        get(id)!!
    }

    fun update(id: Long, dto: UnitDto): UnitDto? = transaction {
        val updated = Units.update({ Units.id eq id }) {
            it[roomNumber] = dto.roomNumber
            it[tenantName] = dto.tenantName
            it[monthlyRent] = dto.monthlyRent
            it[dueDay] = dto.dueDay
            it[isActive] = dto.isActive
            it[memo] = dto.memo
        }
        if (updated == 0) return@transaction null
        replaceAliases(id, dto.aliases)
        get(id)
    }

    fun delete(id: Long): Boolean = transaction {
        Units.deleteWhere { SqlExpressionBuilder.run { Units.id eq id } } > 0
    }

    fun get(id: Long): UnitDto? = transaction {
        Units.selectAll().where { Units.id eq id }.singleOrNull()?.toDto()
    }

    private fun replaceAliases(unitId: Long, aliases: List<String>) {
        DepositorAliases.deleteWhere { SqlExpressionBuilder.run { DepositorAliases.unitId eq unitId } }
        aliases.map { it.trim() }.filter { it.isNotEmpty() }.forEach { alias ->
            DepositorAliases.insert {
                it[DepositorAliases.unitId] = unitId
                it[DepositorAliases.alias] = alias
            }
        }
    }

    private fun ResultRow.toDto(): UnitDto {
        val unitId = this[Units.id]
        val aliases = DepositorAliases.selectAll().where { DepositorAliases.unitId eq unitId }
            .map { it[DepositorAliases.alias] }
        return UnitDto(
            id = unitId,
            roomNumber = this[Units.roomNumber],
            tenantName = this[Units.tenantName],
            monthlyRent = this[Units.monthlyRent],
            dueDay = this[Units.dueDay],
            isActive = this[Units.isActive],
            memo = this[Units.memo],
            aliases = aliases,
        )
    }
}
