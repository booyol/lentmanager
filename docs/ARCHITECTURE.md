# 아키텍처

## 개요

```
[임대인 폰: Android]                  [PC/스마트폰 브라우저]
   SMS 수신 (BroadcastReceiver)           React SPA (web/)
   → SmsSendLog(로컬, 감사용)만 기록        │  같은 오리진 /api/* 호출
   → WorkManager가 서버로 POST             │
   → 나머지 화면은 서버 API로 조회/조작      │
        \                                /
         \                              /
          v                            v
        Synology NAS — Docker Compose
   ┌───────────────────────────────────────┐
   │ server 컨테이너 (Ktor)                  │
   │  - REST API (JWT 인증)                  │
   │  - SMS 파싱(BankSmsParser) + 매칭        │  ← 유일한 사본. app/web은 결과만 소비
   │    엔진(MatchingEngine)                 │
   │  - web/ 빌드 결과(dist/) 정적 서빙        │
   └───────────────────┬─────────────────────┘
                        │ JDBC
                   postgres 컨테이너
                        │
              (bind mount volume, pg_dump 백업)

   ↑ 시놀로지 DSM 리버스 프록시 + Let's Encrypt + DDNS로 외부 HTTPS 노출
   ↑ 라우터는 443(+ACID 갱신용 80)만 NAS로 포트포워딩
```

## 왜 이렇게 나눴는가

- **서버가 유일한 저장소**: Android/웹이 각자 로컬 상태를 가지면 동기화 로직이 필요해지고, "어느 쪽이
  진실이냐"는 문제가 생긴다. 사용자가 명시적으로 "NAS가 유일한 저장소, Android는 SMS만 전달"로
  범위를 정했다.
- **파싱/매칭 로직은 서버에 한 벌만**: 이미 Android에서 짜고 테스트한 `BankSmsParser`/
  `MatchingEngine`을 서버로 이식해서 재사용. Android와 웹 양쪽에 같은 로직을 두 번 구현/유지보수하지
  않는다.
- **Kotlin + Ktor + Exposed**: 이미 검증된 Kotlin 로직을 거의 그대로 옮길 수 있고, 이 프로젝트를
  진행한 개발 환경(JDK+Gradle)을 그대로 재사용할 수 있어서 새 툴체인을 갖출 필요가 없다.
- **PostgreSQL (SQLite 아님)**: 서버가 폰+웹+여러 브라우저 탭에서 동시에 쓰기 요청을 받는 진짜
  다중 클라이언트 환경이 됐다. SQLite의 단일 writer 제약보다 Postgres가 이 상황에 맞다.
- **Ktor가 웹 정적 파일도 서빙**: 컨테이너/리버스프록시 대상을 하나로 유지해 배포를 단순하게 만든다
  (nginx 등 별도 프론트 서버 없음). 트래픽 규모(가구 1곳, 동시 사용자 2~3명)에서는 성능 문제가 안 됨.
- **DSM 내장 리버스 프록시 + Let's Encrypt**: 별도 Traefik/nginx-proxy 컨테이너 없이 시놀로지가
  이미 제공하는 기능으로 외부 HTTPS 노출을 해결한다.

## 인증

- 사용자는 임대인 1명뿐. `users` 테이블에 행 하나만 존재.
- 서버 최초 기동 시 `users`가 비어 있으면 `ADMIN_USERNAME`/`ADMIN_PASSWORD`(평문, 환경변수)를
  읽어 bcrypt 해시로 저장. 이후 이 값들은 지워도 됨 (DB에 해시로 남아 있으므로).
- `POST /api/auth/login`이 아이디/비밀번호를 검증하고 JWT 발급 (만료 180일 — 개인용이라 재로그인
  번거로움보다 편의를 우선).
- 이후 모든 API 호출은 `Authorization: Bearer <jwt>` 헤더 필요.
- HTTPS는 DSM 리버스 프록시가 담당 (서버 컨테이너 자체는 내부에서 HTTP로만 통신).

## SMS 전달 신뢰성 (Android)

서버가 유일한 저장소이므로, SMS 하나가 서버에 전달되지 못하고 유실되면 그 달의 입금 기록 하나가
영구히 사라진다. 이를 막기 위한 설계:

1. `SmsReceiver.onReceive`에서 **가장 먼저** 로컬 `SmsSendLog`(단일 테이블, 최소 Room DB)에
   PENDING 행을 동기로 기록한다. 이건 도메인 데이터가 아니라 "서버로 보내려 시도했다"는 배달
   감사 로그다 — "서버가 유일한 도메인 저장소" 원칙과 충돌하지 않는다.
2. 그 다음 `SmsForwardWorker`(WorkManager `OneTimeWorkRequest`, `NetworkType.CONNECTED` 제약,
   지수 백오프, 만료 없음)를 enqueue한다. WorkManager의 내부 큐는 프로세스 종료/재부팅에도
   살아남는다.
3. Worker가 `/api/sms/ingest`에 성공적으로 POST하면 로그를 SENT로 갱신. 실패하면 WorkManager가
   자동 재시도(백오프 적용)한다.
4. `ui/sync/SyncStatusScreen`에서 PENDING/FAILED 건수를 눈으로 확인할 수 있다.
5. 최초 실행 시 배터리 최적화 예외(`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`)를 1회 요청한다 —
   본인 폰 1대뿐이라 부담 없고, OEM 배터리 킬러로 인한 WorkManager 지연/차단을 줄여준다.
6. **명시적으로 받아들이는 리스크**: 서버 전달 전에 앱 데이터가 삭제되거나 앱이 삭제되면 그 SMS는
   유실된다. 개인용 단일 기기 앱이라 이 엣지케이스는 범위 밖으로 둔다.

## SMS 수신함 재스캔

앱이 꺼져 있던 동안 놓친 SMS를 보완하기 위해 `SmsRescanner`가 `content://sms/inbox`를 재조회한다.
로컬 dedupe는 "이미 같은 `receivedAt`+`body`의 `SmsSendLog` 행이 있는가"로 판단한다 (도메인
`PaymentRecord`는 이제 로컬에 없으므로 서버 쪽 dedupe(`/api/sms/ingest`가 동일 payload면 DUPLICATE
반환)에도 한 번 더 걸린다 — 이중 안전장치).

## 배포 형태

- `docker-compose.yml`: `postgres` + `server` 두 서비스.
- 이미지는 개발 PC에서 빌드해 레지스트리(Docker Hub/GHCR)에 푸시 → NAS Container Manager에서
  pull해서 기동 (NAS 자체 빌드는 느리고 디버그 루프가 나쁨).
- 단계별 절차는 [docs/DEPLOYMENT.md](DEPLOYMENT.md).

## 빌드 구조: server/는 왜 독립 Gradle 빌드인가

`server/`는 루트 `settings.gradle.kts`에 포함된 서브모듈이 아니라 **자체 `settings.gradle.kts`/
`gradlew`를 가진 완전히 별도의 Gradle 빌드**다. 이유: Android Gradle Plugin은 `:app`을 구성하는
시점에 Android SDK를 요구하는데, 서버 이미지를 빌드하는 Docker 컨테이너(`server/Dockerfile`)에는
Android SDK가 없다. 같은 멀티모듈 빌드에 묶으면 서버만 빌드하려 해도 Gradle이 기본적으로 모든
서브프로젝트를 구성 단계에서 평가하기 때문에 `:app` 구성에서 실패한다. 그래서 `server/` 디렉토리
자체가 하나의 완결된 Gradle 프로젝트(루트 `LentManager` 빌드와 무관)로 존재한다.

## 이번 아키텍처 전환에서 제거된 것 (Android)

- 로컬 Room 기반 도메인 DB(`UnitEntity`/`DepositorAliasEntity`/`PaymentRecordEntity`와 그 DAO/Repository)
- 로컬 `BankSmsParser`/`SmsParserRegistry`/`MatchingEngine`/`DepositProcessor` (서버로 이식됨)

이 코드들은 `server/` 모듈에 (테스트 포함) 이식되어 있다. Android에서 파싱/매칭 로직을 다시 찾고
싶으면 `server/src/main/kotlin/.../sms`, `.../matching`을 볼 것.
