package com.lentmanager.server.sms

class SmsParserRegistry(private val parsers: List<BankSmsParser> = listOf(SaemaulSmsParser)) {

    fun parse(sender: String, body: String): ParsedDeposit? =
        parsers.firstOrNull { it.matches(sender, body) }?.parse(sender, body)
}
