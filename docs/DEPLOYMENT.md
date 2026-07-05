# 배포 가이드 (시놀로지 NAS)

**범위:** 이 문서는 Claude Code가 준비한 `docker-compose.yml`/이미지를 사용자가 직접 자신의
시놀로지 NAS에 올리기 위한 가이드다. Claude Code는 NAS에 네트워크로 접근할 수 없으므로 이 단계는
사용자가 직접 수행해야 한다.

## 사전 준비

- 시놀로지 NAS, DSM 최신 버전, **Container Manager** 패키지 설치됨 (Docker 지원 모델, DS220+급 이상)
- NAS의 CPU 아키텍처 확인 (대부분 x86_64/amd64. 모델명으로 확인: 시놀로지 홈페이지 "사양" 참고)
- 컨테이너 레지스트리 계정 (Docker Hub 또는 GitHub Container Registry) — 개발 PC에서 빌드한 이미지를
  올려두고 NAS가 pull하는 방식
- 라우터 관리자 접근 권한 (포트포워딩용)

## 1. 이미지 빌드 & 푸시 (개발 PC에서)

```powershell
docker build -t <registry>/<user>/lentmanager-server:latest -f server/Dockerfile .
docker push <registry>/<user>/lentmanager-server:latest
```

NAS 자체 CPU로 Gradle+Node 빌드를 돌리면 느리고 디버그하기도 나쁘므로, 이미지는 항상 개발 PC(또는
CI)에서 빌드해서 푸시하고 NAS는 pull만 한다.

## 2. `.env` 채우기

레포 루트의 `.env.example`을 `.env`로 복사 후 채운다:

```
POSTGRES_PASSWORD=<임의의 강한 비밀번호>
JWT_SECRET=<openssl rand -hex 32 등으로 생성한 랜덤 문자열>
ADMIN_USERNAME=<로그인 아이디>
ADMIN_PASSWORD=<최초 1회만 쓰이는 평문 비밀번호, 서버가 기동 시 해시로 저장>
```

`.env`는 `.gitignore`에 포함되어 있으니 커밋하지 말 것. NAS에 올릴 때는 Container Manager
프로젝트의 환경변수 설정 화면에 직접 입력하거나, `.env` 파일 자체를 프로젝트 폴더에 함께 업로드한다.

## 3. NAS에 Compose 프로젝트 올리기

1. DSM → Container Manager → 프로젝트 → 생성
2. `docker-compose.yml`과 `.env`를 NAS의 공유 폴더(예: `/docker/lentmanager/`)에 업로드하거나,
   Container Manager의 "docker-compose.yml 붙여넣기" 기능 사용
3. `image:` 항목이 1단계에서 푸시한 레지스트리 경로를 가리키는지 확인 후 빌드 없이 "생성" (pull만 수행)
4. 프로젝트 시작 → `postgres`, `server` 두 컨테이너가 뜨는지 확인

## 4. 외부 HTTPS 노출 (DSM 리버스 프록시)

1. DSM 제어판 → 로그인 포털 → 고급 → **리버스 프록시** → 생성
   - 소스: 프로토콜 HTTPS, 호스트명(서브도메인), 포트 443
   - 목적지: 프로토콜 HTTP, 호스트명 `localhost`, 포트는 `server` 컨테이너가 노출한 포트
     (compose에서 지정한 포트, 예: 8080)
2. DSM 제어판 → 보안 → 인증서 → **인증서 관리자**에서 Let's Encrypt 인증서 발급, 위 리버스 프록시
   규칙에 연결
3. DSM 제어판 → 외부 액세스 → **DDNS** 설정 (또는 자체 도메인의 A 레코드를 집 공인 IP로)
4. 공유기에서 포트포워딩: 443(HTTPS) → NAS IP:443 (Let's Encrypt 갱신용 80도 임시로 필요할 수 있음,
   DSM 인증서 관리자가 안내하는 방식 그대로 따를 것)

## 5. 동작 확인

```powershell
curl https://<도메인>/api/auth/login -X POST -H "Content-Type: application/json" `
  -d '{"username":"<ADMIN_USERNAME>","password":"<ADMIN_PASSWORD>"}'
```

토큰이 응답으로 오면 성공. 브라우저로 `https://<도메인>/`에 접속하면 웹앱 로그인 화면이 떠야 한다.
Android 앱 설정에서 서버 URL을 이 도메인으로 입력하고 로그인한다.

## 백업

- `postgres` 데이터는 bind mount volume으로 NAS 파일시스템에 저장되므로 시놀로지 스냅샷 대상에
  포함시킬 수 있으나, **살아있는 DB 디렉토리의 스냅샷은 crash-consistent일 뿐**이라 별도로 주기적
  `pg_dump`를 NAS의 백업 작업(Hyper Backup 등)과 함께 도는 스케줄러(Task Scheduler)로 돌려두는 것을
  권장.
- Antivirus Essential/Recycle Bin이 postgres 데이터 폴더를 실시간 스캔하지 않도록 예외 처리 권장
  (성능/락 이슈 방지).

## 운영 시 주의

- `restart: unless-stopped`로 NAS 재부팅 시 자동 기동되도록 설정됨 (`docker-compose.yml` 참고).
- healthcheck 실패가 지속되면(예: DB 연결 끊김) 외부 업타임 모니터링(예: UptimeRobot 무료 플랜)을
  붙여두면 SMS 전달 실패를 조용히 놓치는 상황을 줄일 수 있다.
