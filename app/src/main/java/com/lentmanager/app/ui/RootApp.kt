package com.lentmanager.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import com.lentmanager.app.ui.login.LoginScreen
import kotlinx.coroutines.launch

/**
 * 로그인 게이트가 SMS 권한 게이트보다 먼저다: 서버에 로그인되어 있지 않으면 SMS를 보낼 곳이
 * 없으므로 권한부터 요구할 이유가 없다.
 */
@Composable
fun RootApp() {
    val container = rememberAppContainer()
    val token by container.tokenStore.tokenFlow.collectAsState(initial = null)
    val scope = rememberCoroutineScope()

    if (token == null) {
        LoginScreen(onLoggedIn = { })
    } else {
        PermissionGate {
            AppScaffold(
                onLogout = {
                    scope.launch { container.tokenStore.clear() }
                },
            )
        }
    }
}
