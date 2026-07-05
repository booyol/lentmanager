package com.lentmanager.server.matching

import com.lentmanager.server.model.MatchStatus
import com.lentmanager.server.sms.ParsedDeposit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MatchingEngineTest {

    private val unit301 = UnitCandidate(id = 1, roomNumber = "301호", monthlyRent = 500_000, aliases = listOf("홍길동"))
    private val unit302 = UnitCandidate(id = 2, roomNumber = "302호", monthlyRent = 450_000, aliases = listOf("김철수"))

    private val engine = MatchingEngine()

    @Test
    fun `exact name and amount match auto confirms`() {
        val result = engine.match(ParsedDeposit("홍길동", 500_000, "새마을금고"), listOf(unit301, unit302))

        assertEquals(MatchStatus.AUTO_MATCHED, result.status)
        assertEquals(1L, result.unitId)
    }

    @Test
    fun `name match but amount mismatch goes to pending review`() {
        val result = engine.match(ParsedDeposit("홍길동", 480_000, "새마을금고"), listOf(unit301, unit302))

        assertEquals(MatchStatus.PENDING_REVIEW, result.status)
        assertEquals(1L, result.unitId)
    }

    @Test
    fun `ambiguous name across units goes to pending review without unit`() {
        val duplicateAliasUnit = unit302.copy(aliases = listOf("홍길동"))

        val result = engine.match(ParsedDeposit("홍길동", 500_000, "새마을금고"), listOf(unit301, duplicateAliasUnit))

        assertEquals(MatchStatus.PENDING_REVIEW, result.status)
        assertNull(result.unitId)
    }

    @Test
    fun `unknown name with unique amount match goes to pending review with suggestion`() {
        val result = engine.match(ParsedDeposit("이영희", 450_000, "새마을금고"), listOf(unit301, unit302))

        assertEquals(MatchStatus.PENDING_REVIEW, result.status)
        assertEquals(2L, result.unitId)
    }

    @Test
    fun `no name or amount match is unmatched`() {
        val result = engine.match(ParsedDeposit("이영희", 999_000, "새마을금고"), listOf(unit301, unit302))

        assertEquals(MatchStatus.UNMATCHED, result.status)
        assertNull(result.unitId)
    }
}
