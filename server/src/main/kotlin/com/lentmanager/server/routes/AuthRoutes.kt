package com.lentmanager.server.routes

import com.lentmanager.server.auth.JwtConfig
import com.lentmanager.server.dto.ErrorResponse
import com.lentmanager.server.dto.LoginRequest
import com.lentmanager.server.dto.LoginResponse
import com.lentmanager.server.repository.UserRepository
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.call
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.post

fun Route.authRoutes() {
    post("/auth/login") {
        val request = call.receive<LoginRequest>()
        if (!UserRepository.verify(request.username, request.password)) {
            call.respond(HttpStatusCode.Unauthorized, ErrorResponse("아이디 또는 비밀번호가 올바르지 않습니다"))
            return@post
        }
        val (token, expiresAt) = JwtConfig.generateToken(request.username)
        call.respond(LoginResponse(token, expiresAt))
    }
}
