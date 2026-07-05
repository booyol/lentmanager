package com.lentmanager.app.network.dto

import kotlinx.serialization.Serializable

/** 서버 응답의 matchStatus 필드 모양을 그대로 반영 (docs/API.md). 파싱/매칭 로직은 서버에만 있음. */
@Serializable
enum class MatchStatus {
    AUTO_MATCHED,
    MANUALLY_MATCHED,
    PENDING_REVIEW,
    UNMATCHED,
    MANUAL_ENTRY,
}
