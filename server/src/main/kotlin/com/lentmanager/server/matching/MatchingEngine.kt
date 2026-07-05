package com.lentmanager.server.matching

import com.lentmanager.server.model.MatchStatus
import com.lentmanager.server.sms.ParsedDeposit

/**
 * docs/SMS_PARSING.md의 "매칭 알고리즘" 절을 그대로 구현.
 * 원칙: 애매하면 자동 확정하지 않고 PENDING_REVIEW로 보류한다.
 * 원래 Android 앱(app/ 모듈)에 있던 것과 동일 로직 — 유일한 사본은 여기(server).
 */
class MatchingEngine {

    fun match(deposit: ParsedDeposit, activeUnits: List<UnitCandidate>): MatchResult {
        val nameCandidates = activeUnits.filter { unit ->
            unit.aliases.any { normalize(it) == normalize(deposit.depositorName) }
        }

        if (nameCandidates.size == 1) {
            val unit = nameCandidates[0]
            return if (deposit.amount == unit.monthlyRent) {
                MatchResult(MatchStatus.AUTO_MATCHED, unit.id, null)
            } else {
                MatchResult(
                    MatchStatus.PENDING_REVIEW,
                    unit.id,
                    "이름은 ${unit.roomNumber}와 일치하지만 금액이 다릅니다 " +
                        "(세대 월세 ${unit.monthlyRent}원, 입금 ${deposit.amount}원)",
                )
            }
        }

        if (nameCandidates.size > 1) {
            val rooms = nameCandidates.joinToString(", ") { it.roomNumber }
            return MatchResult(
                MatchStatus.PENDING_REVIEW,
                null,
                "입금자명 '${deposit.depositorName}'과(와) 일치하는 세대가 여럿입니다 ($rooms)",
            )
        }

        val amountCandidates = activeUnits.filter { it.monthlyRent == deposit.amount }
        if (amountCandidates.size == 1) {
            val unit = amountCandidates[0]
            return MatchResult(
                MatchStatus.PENDING_REVIEW,
                unit.id,
                "입금자명 '${deposit.depositorName}'은 등록되어 있지 않지만, " +
                    "금액이 ${unit.roomNumber} 월세와 일치합니다",
            )
        }

        return MatchResult(
            MatchStatus.UNMATCHED,
            null,
            "입금자명 '${deposit.depositorName}', 금액 ${deposit.amount}원과 일치하는 세대를 찾지 못했습니다",
        )
    }

    private fun normalize(s: String) = s.replace(" ", "").trim()
}
