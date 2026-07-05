# API 계약

베이스 경로: `/api`. `POST /api/auth/login` 제외 모든 엔드포인트는 `Authorization: Bearer <jwt>`
헤더 필요. Content-Type은 전부 `application/json`. 날짜/월은 `YYYY-MM-DD`(receivedAt은 epoch millis
정수), 대상 월은 `YYYY-MM` 문자열(`java.time.YearMonth.toString()`과 동일 포맷).

## 인증

### POST /api/auth/login
요청: `{ "username": string, "password": string }`
응답 200: `{ "token": string, "expiresAt": number(epoch millis) }`
응답 401: 아이디/비밀번호 불일치

## 세대 (Unit)

### GET /api/units
전체 세대 목록 (활성/비활성 모두, `isActive`로 구분).
응답 200:
```json
[
  {
    "id": 1,
    "roomNumber": "301호",
    "tenantName": "홍길동",
    "monthlyRent": 500000,
    "dueDay": 5,
    "isActive": true,
    "memo": null,
    "aliases": ["홍길동", "김영희"]
  }
]
```

### POST /api/units
요청: 위 객체에서 `id` 제외 (신규 생성).
응답 201: 생성된 세대 객체.

### PUT /api/units/{id}
요청: 전체 필드 (부분 업데이트 아님, PRD 규모상 단순함 우선).
응답 200: 수정된 세대 객체. 404: 없는 id.

### DELETE /api/units/{id}
응답 204. 연결된 `payment_records.unit_id`는 NULL로 (미매칭 상태가 됨, 데이터 보존).

## 입금 (Payment)

### GET /api/payments/monthly-totals?yearMonth=2026-07
대시보드용: 세대별 해당 월 매칭 완료(AUTO_MATCHED/MANUALLY_MATCHED/MANUAL_ENTRY) 합계.
응답 200: `[{ "unitId": 1, "total": 500000 }, ...]` (매칭 하나도 없는 세대는 배열에 없음 → 클라이언트가 0으로 취급)

### GET /api/payments/pending-review
응답 200: `PaymentRecord[]` (matchStatus = PENDING_REVIEW)

### GET /api/payments/unmatched
응답 200: `PaymentRecord[]` (matchStatus = UNMATCHED)

`PaymentRecord` 공통 모양:
```json
{
  "id": 10,
  "unitId": 1,
  "amount": 500000,
  "depositorName": "홍길동",
  "bankName": "새마을금고",
  "receivedAt": 1751500000000,
  "targetYearMonth": "2026-07",
  "rawSmsText": "...",
  "matchStatus": "PENDING_REVIEW",
  "matchNote": "이름은 301호와 일치하지만 금액이 다릅니다 ..."
}
```

### PATCH /api/payments/{id}/assign
요청: `{ "unitId": number }`
응답 200: 갱신된 `PaymentRecord` (matchStatus → MANUALLY_MATCHED, matchNote → null)

### POST /api/payments/manual-entry
요청: `{ "unitId": number, "amount": number, "yearMonth": "2026-07", "note": string | null }`
응답 201: 생성된 `PaymentRecord` (matchStatus = MANUAL_ENTRY, depositorName = "수동 입력",
receivedAt = 서버 현재 시각)

### GET /api/payments/unit/{unitId}
세대 상세 화면용 입금 이력 (최신순). 응답 200: `PaymentRecord[]`

## SMS 수집 (Android 전용)

### POST /api/sms/ingest
요청: `{ "sender": string, "body": string, "receivedAt": number(epoch millis) }`
서버 동작: dedupe(동일 receivedAt+body 존재 확인) → 은행 파서로 파싱 → 매칭 엔진 실행 →
`payment_records` insert.
응답 200:
```json
{ "status": "PROCESSED", "matchStatus": "AUTO_MATCHED", "unitId": 1, "note": null }
```
또는 파싱 실패/은행 미지원 시: `{ "status": "IGNORED", "reason": "no parser matched" }`
또는 중복: `{ "status": "DUPLICATE" }`

## 에러 포맷

```json
{ "error": "메시지" }
```
401 (토큰 없음/만료), 404 (리소스 없음), 400 (검증 실패) 공통 사용.
