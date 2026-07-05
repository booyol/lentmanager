# SMS 파싱 설계

**이 문서가 설명하는 파싱/매칭 로직은 `server/` 모듈(Kotlin, `.../sms`, `.../matching`)에서 실행된다.**
Android는 SMS를 캡처해서 원문을 그대로 서버로 전달할 뿐, 파싱하지 않는다 (아래 "Android 구현 방향"은
캡처+전달 부분만 설명 — 파서/매칭 엔진 자체는 서버 코드). 자세한 이유는
[docs/ARCHITECTURE.md](ARCHITECTURE.md) 참고.

## 파싱 대상이 무엇인지 (중요)

세입자가 아니라 **임대인 본인**이 받는 입금 알림 SMS를 파싱한다. 즉 포맷은 임대인이 월세를
수취하는 **은행(들)**의 알림 문자 포맷을 따른다. 임대인이 계좌를 하나만 쓰면 지원할 포맷도
하나면 되고, 여러 은행 계좌로 나눠 받으면 그만큼 포맷을 지원해야 한다.

예시 (형태 예시일 뿐, 실제 은행별 문구는 다를 수 있음):

```
[Web발신]
<새마을금고> 382719**6 홍길동 입금310,000 잔액1,234,567원
12/01 01:30
```

```
신한 07/05 09:11 홍길동 500,000원 입금 잔액3,456,789원
```

새마을금고 포맷은 실제 샘플로 확보/검증 완료. 다른 은행 계좌를 추가로 쓰게 되면 그 은행 SMS
원문(금액/이름 마스킹 가능)을 확보해 `server/`에 파서를 추가한다.

## Android 구현 방향 (캡처 + 전달만, 파싱 아님)

- `RECEIVE_SMS` / `READ_SMS` 권한 필요. 개인 사이드로드 앱이라 Play Store 심사 제약은 없음.
- 실시간 감지: `BroadcastReceiver` + `SMS_RECEIVED` 인텐트 → 원문을 `SmsSendLog`에 기록 후
  `POST /api/sms/ingest`로 전달 ([docs/ARCHITECTURE.md](ARCHITECTURE.md) "SMS 전달 신뢰성" 참고)
- 과거 수신함 재스캔(앱 미실행 중 놓친 문자 보완용): `ContentResolver`로 `content://sms/inbox` 조회,
  마찬가지로 원문만 전달
- 배터리 최적화/Doze 모드로 백그라운드 수신이 씹히는 문제 대응 → 배터리 최적화 예외 요청 UI
- 은행 앱 알림(Notification) 자체를 읽는 `NotificationListenerService` 방식도 대안이 될 수 있음 (SMS 대신/병행). 필요 시 비교 검토.

## 파서 설계 (server/ 모듈)

은행별로 포맷이 다르므로 인터페이스 + 은행별 구현체 패턴을 사용한다.

```kotlin
interface BankSmsParser {
    fun matches(sender: String, body: String): Boolean   // 이 파서가 처리할 문자인지
    fun parse(sender: String, body: String): ParsedDeposit?
}

data class ParsedDeposit(
    val depositorName: String,
    val amount: Long,
    val bankName: String,
)
```

- 새 은행 추가 = 새 구현체 추가. 기존 파서 수정 최소화.
- 여러 파서 중 `matches()`가 true인 것을 찾아 `parse()` 실행. 실패 시 원문을 미매칭으로 보관(사람이 나중에 봐야 하므로 절대 버리지 않음).
- 파서 단위 테스트 필수: 실제(마스킹된) SMS 샘플을 테스트 픽스처로 저장해두고 회귀 테스트.

## 매칭 알고리즘 (초안)

입력: `ParsedDeposit(depositorName, amount)`

1. 활성 세대(`isActive = true`) 중 `depositorAliases`에 `depositorName`이 포함된 세대 후보를 찾는다.
2. 후보가 정확히 1개이고, `amount == unit.monthlyRent` → **자동 확정 (AUTO_MATCHED)**
3. 후보가 정확히 1개인데 금액이 다름(부분 납부/초과 납부) → **PENDING_REVIEW** (임대인이 부분납인지 확인 필요)
4. 후보가 2개 이상 (동명이인 등) → **PENDING_REVIEW**, 후보 목록을 함께 보여줌
5. 이름 매칭 후보가 0개인데, 금액이 어느 한 세대의 `monthlyRent`와 정확히 일치하고 유일함 → **PENDING_REVIEW** (이름 다른 입금자 가능성, 참고용으로 그 세대를 추천)
6. 그 외 (이름도 금액도 매칭 안 됨) → **UNMATCHED**로 보관

이름 비교는 공백/특수문자 제거 후 완전 일치를 기본으로 하되, 은행별로 일부 문자가 마스킹되는
경우(예: "홍*동")가 있을 수 있어 착수 시 실제 샘플을 보고 부분/유사 매칭 필요 여부를 재검토한다.

## 원칙

- **애매하면 자동 확정하지 않는다.** 오매칭으로 "누가 냈는데 안 낸 걸로 표시"되는 것이
  "낸 걸 확인 안 한 것"보다 훨씬 나쁘다.
- 파싱에 실패해도 원문 SMS는 항상 보존 (미매칭 목록에서 나중에 수동 처리 가능해야 함).
