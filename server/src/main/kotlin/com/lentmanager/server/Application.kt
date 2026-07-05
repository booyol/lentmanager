package com.lentmanager.server

import com.lentmanager.server.db.DatabaseFactory
import com.lentmanager.server.plugins.configureRouting
import com.lentmanager.server.plugins.configureSecurity
import com.lentmanager.server.plugins.configureSerialization
import com.lentmanager.server.plugins.configureStatusPages
import com.lentmanager.server.repository.UserRepository
import io.ktor.server.application.Application
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty

fun main() {
    val port = System.getenv("PORT")?.toIntOrNull() ?: 8080
    embeddedServer(Netty, port = port, host = "0.0.0.0", module = Application::module)
        .start(wait = true)
}

fun Application.module() {
    DatabaseFactory.init()
    UserRepository.seedAdminIfEmpty(
        username = System.getenv("ADMIN_USERNAME") ?: "admin",
        plaintextPassword = System.getenv("ADMIN_PASSWORD") ?: "changeme",
    )

    configureSerialization()
    configureSecurity()
    configureStatusPages()
    configureRouting()
}
