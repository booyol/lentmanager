# 월세 관리 시스템 (LentManager)

18세대 다가구 주택 임대인이 SMS 입금 알림을 기반으로 세대별 월세 납부 현황을 관리하는 시스템.
**3-티어 구조**: Android 앱(SMS 캡처 + 클라이언트) + 웹앱(PC, 동등 기능) + 시놀로지 NAS에 Docker로
띄우는 백엔드(유일한 저장소 + SMS 파싱/매칭 로직).

## 프로젝트 상태

- 단계: 3-티어 구조로 전환 진행 중 (원래 Android 로컬 전용 MVP였다가 웹+서버 요구사항이 추가되어
  아키텍처를 다시 짬)
- **새 세션은 반드시 [docs/PROGRESS.md](docs/PROGRESS.md)를 먼저 읽고 이어갈 것.** 무엇이 끝났고 무엇이
  남았는지, 확정된 스택/버전/포트 등 설정이 여기 있음. 작업할 때마다 이 파일의 체크리스트를 갱신할 것.
- 관련 문서: [docs/PRD.md](docs/PRD.md), [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md),
  [docs/API.md](docs/API.md), [docs/DATA_MODEL.md](docs/DATA_MODEL.md),
  [docs/SMS_PARSING.md](docs/SMS_PARSING.md), [docs/DEPLOYMENT.md](docs/DEPLOYMENT.md)

## 핵심 컨셉

- 임대인 본인 계좌(들)로 세입자가 월세를 입금하면, **임대인 폰**에 은행 앱의 입금 알림 SMS가 온다.
  → 파싱 대상 SMS는 **임대인이 쓰는 수신 은행**의 알림 포맷이다 (세입자 은행 포맷이 아님).
- Android 앱은 이 SMS를 감지해 **원문 그대로 서버로 전달**만 한다. 파싱(입금자명+금액 추출) →
  등록된 세대와 매칭 → 저장은 전부 **서버(NAS)** 에서 일어난다.
- 매칭이 모호하면 자동 확정하지 않고 **수동 확인**으로 넘긴다 (오매칭 방지가 최우선). 이 원칙은
  서버의 매칭 엔진에 구현되어 있고 Android/웹 둘 다 그 결과만 보여준다.
- **NAS 서버가 유일한 도메인 데이터 저장소.** Android/웹 둘 다 그 서버의 REST API를 호출하는
  클라이언트일 뿐, 자체적으로 세대/입금 데이터를 들고 있지 않는다 (단, Android는 SMS 서버 전달의
  신뢰성을 위한 최소한의 로컬 감사 로그(send-log)는 예외적으로 가짐 — [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) 참고).

## 구성 요소

| 모듈 | 역할 | 스택 |
|---|---|---|
| `app/` | Android 앱: SMS 캡처+서버 전달, 대시보드/세대관리/매칭확인/수동입력 UI | Kotlin, Jetpack Compose, Retrofit |
| `server/` | 유일한 백엔드: REST API, SMS 파싱+매칭 엔진, DB | Kotlin, Ktor, Exposed, PostgreSQL |
| `web/` | PC용 웹앱, Android와 동등 기능 | React, TypeScript, Vite, Tailwind |
| (배포) | `docker-compose.yml`로 NAS의 Docker(Container Manager)에서 `server`+DB 구동, DSM 리버스 프록시로 외부 HTTPS 노출 | Docker, 시놀로지 DSM |

## 도메인 용어

- **세대 (Unit)**: 다가구 주택의 한 호실. 18개 존재.
- **세입자 (Tenant)**: 세대에 거주하며 월세를 납부하는 사람. 세대와 1:1 또는 1:N(가족 등 여러 입금자) 관계.
- **입금자명 별칭 (Depositor Alias)**: SMS에 찍히는 입금자 이름. 세입자 본인이 아닌 가족이 대신 입금할 수 있어
  세대당 여러 별칭을 등록 가능해야 함.
- **입금내역 (PaymentRecord)**: SMS에서 파싱된 원시 입금 기록 (금액, 입금자명, 시각, 원문). **서버 DB에만 존재.**
- **매칭 (Matching)**: 입금내역을 세대에 연결하는 것. 자동(이름/금액 기준) 또는 수동. **서버에서 수행.**
- **납부 상태**: 세대 × 월 단위로 완납 / 미납 / 연체 를 계산해서 보여줌 (파생 데이터).
- **전달 로그 (SmsSendLog)**: Android 로컬에만 존재하는, "이 SMS를 서버로 보내려 시도했다"는 감사
  기록. 도메인 데이터가 아니라 배달 신뢰성/가시성용.

## 설계 원칙 (요구사항 확정 사항)

1. **오매칭보다 미매칭이 낫다.** 이름/금액으로 애매하면 무조건 수동 확인 큐로.
2. **서버가 유일한 진실의 원천.** Android/웹은 도메인 데이터를 자체 저장하지 않고 API로만 접근.
3. **파싱/매칭 로직은 서버에 한 벌만 존재.** Android/웹에서 중복 구현하지 않는다.
4. **수동 보정이 항상 가능해야 한다.** 자동 파싱 실패/오류를 사람이 항상 덮어쓸 수 있어야.
5. **월세는 세대별 고정 금액 + 고정 납부일**로 관리 (변동 관리비/보증금 등은 1차 범위 밖).
6. **개인용, 단일 사용자.** 인증은 "적당히" — 관리자 계정 하나 + JWT + HTTPS. 엔터프라이즈급 보안은 과함.

## 1차 개발 범위 (MVP)

- SMS 자동 파싱(서버) → 입금 자동 매칭 → Android/웹 어디서든 확인
- 세대별 월세 현황 대시보드 (완납/미납/연체, 18세대 한눈에) — Android/웹 동일 기능
- 미납/연체 로컬 알림 (Android)
- 수동 입력/수정 (세대 정보, 입금 내역, 매칭 보정) — Android/웹 동일 기능
- 로그인 (서버 URL + 계정)

범위 밖 (필요 시 논의 후 추가): 보증금/관리비 등 월세 외 항목, 멀티 계좌 자동 합산, 계약서/문서 관리,
다중 사용자/권한 분리, 실시간 push(WebSocket) — 폴링/새로고침으로 충분하다고 판단.

## 코딩 컨벤션

- **파싱/매칭 로직 수정은 `server/` 모듈에서만.** `app/`에는 이 로직의 사본을 두지 않는다.
- `server/`: 라우트/서비스/DB 계층 분리, Exposed 테이블 정의는 `db/` 패키지에 모음.
- `app/`: feature-first 패키지 구조 유지 (`ui/dashboard`, `ui/unit`, `ui/review`, `ui/login`,
  `ui/sync`, `network/`), Repository는 이제 HTTP 클라이언트 래퍼.
- `web/`: 기능별 폴더 (`features/dashboard`, `features/units`, ...), API 클라이언트는 상대경로
  `/api/*` 사용 (Ktor가 같은 오리진에서 SPA를 서빙하므로 CORS 불필요).
- 테스트: 파서/매칭 엔진(`server/`)은 반드시 단위 테스트 우선 (실제 사고파일이 걸린 핵심 로직).

## 빌드/실행

PowerShell 기준. `JAVA_HOME`은 Android Studio 번들 JBR 사용 (별도 JDK 설치 불필요):

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"

# Android
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:installDebug        # adb devices로 기기 연결 확인 먼저

# 서버
.\gradlew.bat :server:test
.\gradlew.bat :server:run              # 로컬에서 바로 띄우기 (DB는 docker compose로)

# 전체 스택 로컬 구동
docker compose up --build              # postgres + server (+ web 정적 빌드 포함)
```

```powershell
# 웹 (Node 설치돼 있으면 로컬 개발 서버로 빠르게 반복 가능; 없어도 docker build 안에서 빌드됨)
cd web
npm install
npm run dev
```

`local.properties`(Android SDK 경로), `.env`(서버/DB 시크릿)는 둘 다 `.gitignore` 대상이라 새
환경에서는 다시 만들어야 함. `.env.example`을 복사해서 채울 것.
