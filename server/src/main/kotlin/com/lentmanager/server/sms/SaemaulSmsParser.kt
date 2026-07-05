package com.lentmanager.server.sms

/**
 * 새마을금고 입금 알림 SMS 파서.
 *
 * 실제 샘플 (docs/SMS_PARSING.md):
 * ```
 * [Web발신]
 * <새마을금고> 382719**6 홍길동
 * 입금310,000 잔액1,234,567원
 * 12/01 01:30
 * ```
 */
object SaemaulSmsParser : BankSmsParser {

    private val NAME_REGEX = Regex("""<\s*새마을금고\s*>\s*\S+\s+(\S+)""")
    private val AMOUNT_REGEX = Regex("""입금\s*([0-9,]+)""")

    override fun matches(sender: String, body: String): Boolean =
        body.contains("새마을금고") && body.contains("입금")

    override fun parse(sender: String, body: String): ParsedDeposit? {
        val name = NAME_REGEX.find(body)?.groupValues?.get(1)?.trim() ?: return null
        val amountRaw = AMOUNT_REGEX.find(body)?.groupValues?.get(1) ?: return null
        val amount = amountRaw.replace(",", "").toLongOrNull() ?: return null
        if (name.isEmpty() || amount <= 0) return null
        return ParsedDeposit(depositorName = name, amount = amount, bankName = "새마을금고")
    }
}
