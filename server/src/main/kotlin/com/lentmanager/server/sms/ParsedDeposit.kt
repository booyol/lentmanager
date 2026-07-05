package com.lentmanager.server.sms

data class ParsedDeposit(
    val depositorName: String,
    val amount: Long,
    val bankName: String,
)
