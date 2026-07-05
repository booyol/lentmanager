# 개발 진행 상황

세션이 끊겨도 여기부터 이어서 파악할 것. 새 세션에서는 이 파일 + [CLAUDE.md](../CLAUDE.md) +
[docs/ARCHITECTURE.md](ARCHITECTURE.md)를 먼저 읽을 것.

## 2026-07-04: 3-티어 전환 완료 (문서/코드는 다 됨, 실행 검증은 부분적)

Android 로컬 전용 MVP → Android + Web(PC) + Synology NAS 백엔드 3-티어로 전면 재설계 및 구현
완료. 배경은 [docs/ARCHITECTURE.md](ARCHITECTURE.md), 승인된 계획은
`C:\Users\booyol\.claude\plans\floating-juggling-cerf.md` 참고.

**중요 — 이 세션 개발 환경의 한계로 검증하지 못한 것 (다음 세션 최우선):**
- 이 PC에 **Docker가 설치되어 있지 않음** → `server/Dockerfile` 빌드, `docker-compose.yml`
  기동을 실제로 실행해보지 못했다. 문법/구조상 맞게 작성했지만 실제 빌드 성공 여부는 미확인.
- 이 PC에 **PostgreSQL도 설치되어 있지 않음** → `server` 앱을 실제로 기동해서 DB 연결 +
  HTTP 요청/응답까지 붙여보는 end-to-end 테스트는 못 했다. (Gradle 컴파일 + 단위 테스트는 통과)
- 따라서 Android 앱의 로그인 → SMS 전달 → 서버 반영 흐름도 실제 서버가 없어 실기기로 검증 못 함.
- **다음에 할 일**: Docker Desktop 설치 후 `docker compose up --build`로 로컬에서 postgres+server를
  띄우고 curl로 스모크 테스트, 그다음 실기기 앱에서 로컬 IP로 로그인해서 SMS 재스캔까지 확인.

## 확정된 프로젝트 설정

- 모노레포: `app/`(Android, Kotlin+Compose) + `server/`(Ktor 백엔드, **독립 Gradle 빌드** —
  이유는 아래) + `web/`(React+TS+Vite) + 루트 `docker-compose.yml`.
- **`server/`는 루트 `settings.gradle.kts`에 포함되지 않는다.** 자체 `server/settings.gradle.kts`
  + `server/gradlew`를 가진 완전히 별도의 Gradle 빌드. Android Gradle Plugin이 `:app` 구성 시
  Android SDK를 요구하는데 Docker 빌드 컨테이너엔 SDK가 없어서, 같이 묶으면 서버만 빌드해도
  실패하기 때문 ([docs/ARCHITECTURE.md](ARCHITECTURE.md) "빌드 구조" 참고).
- **app**: `com.lentmanager.app`, compileSdk/targetSdk 35, minSdk 26. Ktor-client(OkHttp 엔진)로
  서버 API 호출, kotlinx.serialization으로 JSON. 로컬 저장은 `SmsSendLog`(단일 테이블, 배달
  감사 로그) + `TokenStore`(DataStore, 서버 URL+JWT)뿐 — 도메인 데이터는 로컬에 없음.
- **server**: Kotlin + Ktor 3.0.3 + Exposed 0.56.0 + PostgreSQL(JDBC, HikariCP). JWT 인증
  (com.auth0:java-jwt), bcrypt(jBCrypt). 포트 8080, `/health`(무인증) + `/api/*`(로그인 제외
  전부 JWT 필요) + `/`(web 정적 파일 서빙).
- **web**: Vite + React 18 + TypeScript + **순수 CSS**(Tailwind 대신 — 아래 "계획과 달라진 점"
  참고), react-router-dom. `npm run build` 성공 확인함.
- **배포**: `docker-compose.yml`(postgres + server), `.env.example` 있음. 이미지는 개발 PC에서
  빌드해 레지스트리 푸시 → NAS pull 방식 ([docs/DEPLOYMENT.md](DEPLOYMENT.md)).
- 로컬 개발 환경: JAVA_HOME은 Android Studio 번들 JBR(`C:\Program Files\Android\Android Studio\jbr`,
  OpenJDK 21), Android SDK `C:\Users\booyol\AppData\Local\Android\Sdk`, Gradle 8.9(로컬 캐시),
  AGP 8.7.3, Kotlin 2.1.0. Node.js v24.15.0 설치되어 있음(web 빌드용). **Docker/PostgreSQL 없음.**
- 1호 지원 은행: 새마을금고 — 파싱/매칭 로직은 이제 `server/src/main/kotlin/.../sms`,
  `.../matching`에 있고 이게 유일한 사본이다 (app에는 더 이상 없음).

## 계획과 달라진 점 (실행하며 내린 실용적 판단)

- **웹 스타일링을 Tailwind 대신 순수 CSS로**: 원래 계획엔 Tailwind CSS였으나, 추가 빌드 도구
  체인(postcss, autoprefixer) 없이도 Android와 같은 퍼플 팔레트를 CSS 커스텀 프로퍼티로 충분히
  재현할 수 있어 의존성을 줄이는 쪽을 택함. 기능/디자인 언어 일관성에는 영향 없음.
- **웹 로그인 화면엔 서버 URL 입력란이 없음**: 웹은 Ktor가 같은 오리진에서 서빙하므로 "이 서버가
  곧 현재 접속한 origin"이라 서버 URL을 물어볼 필요가 없다 (Android는 다른 서버를 가리킬 수 있어
  URL 입력이 필요하지만, 웹은 항상 자기 자신에게 요청한다). API 계약(docs/API.md)은 동일.
- **Exposed 0.56 `deleteWhere` 특이사항**: `.where{}`/`.update({})`와 달리 `deleteWhere`의
  트레일링 람다에는 `SqlExpressionBuilder`가 암시적 리시버로 안 잡혀서 `eq`가 unresolved로 남는다.
  `deleteWhere { SqlExpressionBuilder.run { Table.col eq value } }` 형태로 명시해야 함
  (`UnitRepository.kt` 참고). 다음에 Exposed 코드 짤 때 참고.

## 체크리스트

### 0. Android 로컬 전용 MVP (2026-07-02~03, 이후 전량 리팩터됨)
- [x] 최초 기획 문서, Gradle 스캐폴딩, Room 로컬 DB, 로컬 SMS 파서+매칭엔진, 5개 화면, 실기기 설치 확인
  (지금은 서버 기반으로 대체됨 — 아래 참고)

### 1. 문서 갱신 (2026-07-04) — 완료
- [x] CLAUDE.md, docs/PRD.md, docs/DATA_MODEL.md, docs/SMS_PARSING.md 3-티어로 개정
- [x] docs/ARCHITECTURE.md, docs/API.md, docs/DEPLOYMENT.md 신규

### 2. server 모듈 — 완료 (컴파일+단위테스트 통과, docker/실행 미검증)
- [x] 독립 Gradle 빌드 스캐폴딩 (`server/settings.gradle.kts`, `server/gradlew`)
- [x] Ktor 세팅 (Application.kt, Serialization/Security/StatusPages/Routing 플러그인)
- [x] Exposed 테이블(units/depositor_aliases/payment_records/users) + DatabaseFactory
- [x] sms/matching 로직 이식(BankSmsParser, SaemaulSmsParser, SmsParserRegistry, MatchingEngine,
      UnitCandidate) + 단위 테스트 이식, `gradlew test` 통과
- [x] UnitRepository/PaymentRepository/UserRepository (Exposed 쿼리)
- [x] 인증 라우트(로그인+관리자 시딩), units/payments/sms-ingest 라우트, `/health` 라우트
- [x] Dockerfile (3-stage: node web 빌드 → JDK server 빌드 → JRE 런타임), `.dockerignore`
- [x] `gradlew installDist`를 로컬에서 직접 돌려서 산출물 경로가 Dockerfile이 기대하는
      `build/install/lentmanager-server/bin/lentmanager-server`와 정확히 일치함을 확인함
      (Docker 없이 할 수 있는 최대한의 사전 검증)
- [ ] **`docker build`/`docker compose up` 실제 실행 미검증** (이 PC에 Docker 없음)

### 3. app 리팩터 — 완료 (컴파일+단위테스트+assembleDebug 통과, 서버 연동 실행은 미검증)
- [x] Room 도메인 코드/matching/로컬 sms파서 삭제
- [x] network/ (ApiClient-Ktor client, DTO, TokenStore-DataStore)
- [x] data/SmsSendLogEntity(최소 Room) + sms/SmsForwardWorker(WorkManager, 지수백오프+무제한재시도)
- [x] SmsReceiver/SmsRescanner를 send-log 기록 + 서버 전달 방식으로 교체
- [x] ui/login/LoginScreen+ViewModel, ui/sync/SyncStatusScreen, ui/PermissionGate에 배터리
      최적화 예외 1회 프롬프트 추가
- [x] ui/RootApp (로그인 게이트 → SMS 권한 게이트 → AppScaffold 순서)
- [x] 전 ViewModel(Dashboard/UnitList/UnitEdit/Review/ManualEntry)을 ApiClient 기반으로 교체,
      로딩/에러 상태 추가
- [x] `gradlew :app:testDebugUnitTest`, `:app:assembleDebug` 통과
- [ ] **실제 서버에 로그인해서 SMS 전달~대시보드 반영까지 실기기로 확인 미완료** (서버 없어서)

### 4. web 신규 — 완료 (빌드 성공, 브라우저 실행 미검증)
- [x] Vite+React+TS 스캐폴딩, react-router-dom
- [x] api/client.ts, auth/AuthContext.tsx
- [x] 로그인/대시보드/세대관리(목록+폼)/매칭확인/수동입력 5개 페이지
- [x] 퍼플 테마 CSS
- [x] `npm run build` 성공
- [ ] 실제 서버 붙여서 브라우저로 로그인~4개 화면 동작 확인 미완료 (서버 없어서)

### 5. 배포 파일 — 완료
- [x] `docker-compose.yml` (postgres + server, healthcheck 포함)
- [x] `.env.example`

### 6. 로컬 검증 — 부분 완료 (Docker/Postgres 없어서 일부 스킵)
- [x] `:server:test` 통과
- [x] `:app:testDebugUnitTest`, `:app:assembleDebug` 통과
- [x] `web` `npm run build` 성공
- [ ] `docker compose up`으로 실제 기동 + curl 스모크 테스트 — **Docker 미설치로 스킵**
- [ ] 실기기 설치 후 로그인+SMS 전달 확인 — **서버가 없어서 스킵**

### 7. 실제 NAS 배포 (사용자가 직접 수행)
- [ ] NAS CPU 아키텍처 확인, 이미지 빌드+푸시, Container Manager 기동, DSM 리버스 프록시+DDNS 설정

## 다음에 할 일 (우선순위 순)

1. **개발 PC에 Docker Desktop 설치** → `docker build -f server/Dockerfile .` 로 이미지 빌드가
   실제로 되는지 확인 (Gradle 멀티스테이지, npm 멀티스테이지 둘 다 처음 실행이라 예상 못 한
   에러가 나올 수 있음 — 특히 Alpine 기반 이미지에서 Gradle wrapper 다운로드/네트워크 이슈,
   npm install 캐시 이슈 등 점검)
2. `docker compose up`으로 postgres+server 로컬 기동 → curl로 로그인/세대생성/sms-ingest 스모크
   테스트
3. Android 앱에서 서버 URL을 개발 PC의 로컬 IP(예: `http://192.168.x.x:8080`)로 설정해 로그인 →
   SMS 재스캔 → 서버 DB에 반영되는지 실기기로 확인
4. 브라우저에서 `http://localhost:8080`으로 웹앱 로그인~4개 화면 확인
5. 문제없으면 docs/DEPLOYMENT.md 따라 실제 NAS에 배포

## 알려진 미해결 사항

- 부분 납부 / 여러 달치 한번에 입금, 월세 금액 변경 이력, 세대별 계약 종료 처리 — [PRD 열린 질문](PRD.md) 참고
- 세대 상세(입금 이력) 화면 없음 — 대시보드 카드 클릭이 아직 아무 동작 안 함 (API는
  `GET /api/payments/unit/{unitId}`로 이미 준비돼 있음, 화면만 없음)
- 웹/Android 모두 실시간 반영 없음 (폴링/수동 새로고침만) — 트래픽 규모상 충분하다고 판단, 필요하면
  추후 WebSocket 고려
