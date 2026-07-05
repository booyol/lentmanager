package com.lentmanager.server.sms

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SaemaulSmsParserTest {

    private val sampleBody = """
        [Web발신]
        <새마을금고> 382719**6 홍길동
        입금310,000 잔액1,234,567원
        12/01 01:30
    """.trimIndent()

    @Test
    fun `matches recognizes saemaul deposit sms`() {
        assertTrue(SaemaulSmsParser.matches(sender = "15991000", body = sampleBody))
    }

    @Test
    fun `matches rejects unrelated sms`() {
        assertFalse(SaemaulSmsParser.matches(sender = "1234", body = "택배가 도착했습니다"))
    }

    @Test
    fun `parse extracts depositor name and amount`() {
        val result = SaemaulSmsParser.parse(sender = "15991000", body = sampleBody)

        assertEquals("홍길동", result?.depositorName)
        assertEquals(310_000L, result?.amount)
        assertEquals("새마을금고", result?.bankName)
    }

    @Test
    fun `parse handles amount without thousands separator`() {
        val body = """
            [Web발신]
            <새마을금고> 382719**6 김철수
            입금50000 잔액999,000원
            07/05 09:11
        """.trimIndent()

        val result = SaemaulSmsParser.parse(sender = "15991000", body = body)

        assertEquals("김철수", result?.depositorName)
        assertEquals(50_000L, result?.amount)
    }

    @Test
    fun `parse returns null when body does not contain amount`() {
        val body = "<새마을금고> 출금 안내"
        assertNull(SaemaulSmsParser.parse(sender = "15991000", body = body))
    }
}
