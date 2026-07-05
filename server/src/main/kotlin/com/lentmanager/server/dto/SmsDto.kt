package com.lentmanager.server.dto

import com.lentmanager.server.model.MatchStatus
import kotlinx.serialization.Serializable

@Serializable
data class SmsIngestRequest(
    val sender: String,
    val body: String,
    val receivedAt: Long,
)

@Serializable
data class SmsIngestResponse(
    val status: String, // PROCESSED | IGNORED | DUPLICATE
    val matchStatus: MatchStatus? = null,
    val unitId: Long? = null,
    val note: String? = null,
    val reason: String? = null,
)
