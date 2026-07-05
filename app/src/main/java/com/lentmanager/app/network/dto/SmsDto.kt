package com.lentmanager.app.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class SmsIngestRequest(
    val sender: String,
    val body: String,
    val receivedAt: Long,
)

@Serializable
data class SmsIngestResponse(
    val status: String,
    val matchStatus: MatchStatus? = null,
    val unitId: Long? = null,
    val note: String? = null,
    val reason: String? = null,
)
