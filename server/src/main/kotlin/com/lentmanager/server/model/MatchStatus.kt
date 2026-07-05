package com.lentmanager.server.model

import kotlinx.serialization.Serializable

@Serializable
enum class MatchStatus {
    AUTO_MATCHED,
    MANUALLY_MATCHED,
    PENDING_REVIEW,
    UNMATCHED,
    MANUAL_ENTRY,
}
