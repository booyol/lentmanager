package com.lentmanager.server.plugins

import com.lentmanager.server.routes.authRoutes
import com.lentmanager.server.routes.paymentRoutes
import com.lentmanager.server.routes.smsRoutes
import com.lentmanager.server.routes.unitRoutes
import io.ktor.server.application.Application
import io.ktor.server.application.call
import io.ktor.server.auth.authenticate
import io.ktor.server.http.content.staticResources
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.route
import io.ktor.server.routing.routing

fun Application.configureRouting() {
    routing {
        get("/health") { call.respondText("OK") }

        route("/api") {
            authRoutes()
            authenticate("auth-jwt") {
                unitRoutes()
                paymentRoutes()
                smsRoutes()
            }
        }
        // web/ 빌드 결과(dist/)가 Docker 이미지 빌드 시 이 리소스 경로로 복사된다 (server/Dockerfile 참고).
        staticResources("/", "static")
    }
}
