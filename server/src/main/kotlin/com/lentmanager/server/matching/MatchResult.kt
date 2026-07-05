package com.lentmanager.server.matching

import com.lentmanager.server.model.MatchStatus

data class MatchResult(
    val status: MatchStatus,
    val unitId: Long?,
    val note: String?,
)
