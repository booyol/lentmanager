package com.lentmanager.server.matching

/** 매칭 엔진이 필요로 하는 최소 정보. DB 계층(Exposed)과 분리하기 위한 순수 모델. */
data class UnitCandidate(
    val id: Long,
    val roomNumber: String,
    val monthlyRent: Long,
    val aliases: List<String>,
)
