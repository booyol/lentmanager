package com.lentmanager.app.network

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.authDataStore by preferencesDataStore(name = "auth")

/** 서버 URL + JWT를 저장. 도메인 데이터가 아니라 "이 폰이 어느 서버에 로그인했는가"일 뿐이다. */
class TokenStore(private val context: Context) {
    private val serverUrlKey = stringPreferencesKey("server_url")
    private val tokenKey = stringPreferencesKey("jwt_token")

    val serverUrlFlow: Flow<String?> = context.authDataStore.data.map { it[serverUrlKey] }
    val tokenFlow: Flow<String?> = context.authDataStore.data.map { it[tokenKey] }

    suspend fun isLoggedIn(): Boolean = tokenFlow.first() != null

    suspend fun save(serverUrl: String, token: String) {
        context.authDataStore.edit {
            it[serverUrlKey] = serverUrl
            it[tokenKey] = token
        }
    }

    suspend fun clear() {
        context.authDataStore.edit { it.clear() }
    }
}
