# 데이터 모델

**서버(`server/` 모듈) DB에만 존재하는 도메인 데이터.** PostgreSQL, Exposed로 테이블 정의.
Android/웹은 이 데이터를 로컬에 들고 있지 않고 API로만 읽고 쓴다 ([docs/ARCHITECTURE.md](ARCHITECTURE.md) 참고).
아래 스키마는 원래 Android Room 설계를 그대로 옮긴 것이라 필드 모양은 동일하다.

## units (세대)

| 컬럼 | 타입 | 설명 |
|---|---|---|
| id | BIGSERIAL (PK) | |
| room_number | TEXT | 호수 (예: "301호") |
| tenant_name | TEXT | 세입자명 |
| monthly_rent | BIGINT | 월세 금액 (원) |
| due_day | INT | 매월 납부일 (1~31) |
| is_active | BOOLEAN | 현재 임대 중 여부 (이사/계약종료 시 false) |
| memo | TEXT NULL | 메모 |
| created_at | BIGINT | epoch millis |

## depositor_aliases (입금자명 별칭)

| 컬럼 | 타입 | 설명 |
|---|---|---|
| id | BIGSERIAL (PK) | |
| unit_id | BIGINT FK → units.id (CASCADE DELETE) | |
| alias | TEXT | SMS에 찍힐 수 있는 입금자명 (본인 + 가족 등, 세대당 여러 개) |

## payment_records (입금내역)

| 컬럼 | 타입 | 설명 |
|---|---|---|
| id | BIGSERIAL (PK) | |
| unit_id | BIGINT NULL FK → units.id (SET NULL ON DELETE) | 매칭된 세대. null이면 미매칭 |
| amount | BIGINT | 입금 금액 |
| depositor_name | TEXT | SMS에서 추출한 입금자명 원문 |
| bank_name | TEXT NULL | SMS에서 추출/추정된 은행명 |
| received_at | BIGINT | SMS 수신(또는 입금) 시각, epoch millis |
| target_year_month | TEXT | 어느 달의 월세로 처리할지 (예: "2026-07"), 기본은 received_at 기준 당월 |
| raw_sms_text | TEXT | SMS 원문 (디버깅/재파싱용, dedupe 키의 일부) |
| match_status | TEXT (enum) | AUTO_MATCHED / MANUALLY_MATCHED / PENDING_REVIEW / UNMATCHED / MANUAL_ENTRY |
| match_note | TEXT NULL | 자동 확정 안 된 이유 (사람이 읽을 설명) |
| created_at | BIGINT | 서버에 이 레코드가 생성된 시각 |

- `MANUAL_ENTRY`: SMS 없이 사용자가 직접 입력한 입금 (현금 등)
- dedupe: `POST /api/sms/ingest` 처리 시 동일 `received_at`+`raw_sms_text` 존재 여부로 판단
  (같은 SMS가 실시간 수신 + 재스캔으로 중복 전달돼도 한 번만 저장).

## users (인증용, 행 1개만)

| 컬럼 | 타입 | 설명 |
|---|---|---|
| id | BIGSERIAL (PK) | |
| username | TEXT UNIQUE | |
| password_hash | TEXT | bcrypt |

서버 최초 기동 시 비어 있으면 `ADMIN_USERNAME`/`ADMIN_PASSWORD` 환경변수로 1행 시딩
([docs/ARCHITECTURE.md](ARCHITECTURE.md) "인증" 참고).

## 납부 상태 (파생 데이터, 별도 테이블 아님)

세대 × 연월 조합으로 아래 로직으로 계산 (서버가 `GET /api/payments/monthly-totals` 응답을 만들 때,
혹은 클라이언트가 그 응답을 받아 계산):

```
해당 세대·해당 월에 매칭된 payment_records 합계 amount >= monthly_rent
  → 완납
오늘 날짜 > 해당 월의 due_day 이고 미완납
  → 연체
그 외
  → 미납
```

- 부분 납부(합계가 monthly_rent보다 적음) 처리 방식은 [PRD의 열린 질문](PRD.md) 참고 — 아직 정교한 분할 납부 로직 없음.

## 관계 요약

```
units 1 ──< depositor_aliases (CASCADE DELETE)
units 1 ──< payment_records (unit_id nullable, SET NULL ON DELETE)
```

## Android 로컬 전용 (서버 DB와 무관, 도메인 데이터 아님)

`SmsSendLog` — SMS를 서버로 보내려 시도한 기록. 단일 테이블짜리 최소 Room DB, Android 안에만 존재.

| 필드 | 타입 | 설명 |
|---|---|---|
| id | Long (PK) | |
| sender | String | SMS 발신 번호 |
| body | String | SMS 원문 |
| receivedAt | Long | epoch millis |
| status | Enum | PENDING / SENT / FAILED |
| attempts | Int | 재시도 횟수 |
| lastAttemptAt | Long? | |

## 향후 확장 후보 (1차 범위 아님)

- RentAmountHistory: 세대별 월세 금액 변경 이력
- ExtraCharge: 관리비/보증금 등 월세 외 항목
