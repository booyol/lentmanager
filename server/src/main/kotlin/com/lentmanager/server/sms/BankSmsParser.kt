package com.lentmanager.server.sms

/**
 * 은행별 입금 알림 SMS 파서. docs/SMS_PARSING.md 참고.
 * Android 앱은 이 로직을 갖지 않는다 — 원문만 이 서버로 전달하고, 파싱/매칭은 여기서 실행된다.
 * 새 은행 지원 시: 구현체를 추가하고 SmsParserRegistry.parsers에 등록.
 */
interface BankSmsParser {
    fun matches(sender: String, body: String): Boolean
    fun parse(sender: String, body: String): ParsedDeposit?
}
