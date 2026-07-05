# 빌드 컨텍스트는 레포 루트: docker build -f server/Dockerfile .
# (web/ 프론트엔드와 server/ 백엔드를 한 이미지로 합치기 위해 루트 컨텍스트가 필요함)

# ---- Stage 1: 웹 프론트엔드 빌드 ----
FROM node:20-alpine AS web-build
WORKDIR /web
COPY web/package.json web/package-lock.json* ./
RUN npm install
COPY web/ ./
RUN npm run build

# ---- Stage 2: 서버 빌드 (server/는 독립 Gradle 빌드 — docs/ARCHITECTURE.md 참고) ----
FROM eclipse-temurin:21-jdk-alpine AS server-build
WORKDIR /workspace
COPY server/ ./
COPY --from=web-build /web/dist src/main/resources/static
RUN chmod +x gradlew && ./gradlew installDist --no-daemon

# ---- Stage 3: 런타임 ----
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=server-build /workspace/build/install/lentmanager-server /app
EXPOSE 8080
ENTRYPOINT ["/app/bin/lentmanager-server"]
