package com.lentmanager.server.auth

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import java.util.Date

/**
 * 개인용 단일 사용자 시스템이라 만료를 넉넉히(180일) 잡는다 — 잦은 재로그인 번거로움이 짧은
 * 만료로 얻는 보안 이득보다 크다고 판단. docs/ARCHITECTURE.md "인증" 참고.
 */
object JwtConfig {
    private val secret = System.getenv("JWT_SECRET") ?: "dev-secret-change-me"
    const val ISSUER = "lentmanager"
    const val AUDIENCE = "lentmanager-clients"
    const val REALM = "lentmanager"
    private const val EXPIRY_MILLIS = 180L * 24 * 60 * 60 * 1000

    val algorithm: Algorithm = Algorithm.HMAC256(secret)

    fun generateToken(username: String): Pair<String, Long> {
        val expiresAt = System.currentTimeMillis() + EXPIRY_MILLIS
        val token = JWT.create()
            .withIssuer(ISSUER)
            .withAudience(AUDIENCE)
            .withClaim("username", username)
            .withExpiresAt(Date(expiresAt))
            .sign(algorithm)
        return token to expiresAt
    }
}
