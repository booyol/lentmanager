package com.lentmanager.server.repository

import com.lentmanager.server.auth.PasswordHasher
import com.lentmanager.server.db.Users
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction

object UserRepository {

    /** 서버 최초 기동 시 관리자 계정이 없으면 환경변수로 1회 시딩. */
    fun seedAdminIfEmpty(username: String, plaintextPassword: String) = transaction {
        if (Users.selectAll().empty()) {
            Users.insert {
                it[Users.username] = username
                it[passwordHash] = PasswordHasher.hash(plaintextPassword)
            }
        }
    }

    fun verify(username: String, password: String): Boolean = transaction {
        val row = Users.selectAll().where { Users.username eq username }.singleOrNull()
            ?: return@transaction false
        PasswordHasher.verify(password, row[Users.passwordHash])
    }
}
