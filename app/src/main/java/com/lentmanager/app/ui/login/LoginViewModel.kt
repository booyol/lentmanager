package com.lentmanager.app.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lentmanager.app.network.ApiClient
import com.lentmanager.app.network.TokenStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val loading: Boolean = false,
    val error: String? = null,
)

class LoginViewModel(
    private val apiClient: ApiClient,
    private val tokenStore: TokenStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun login(serverUrl: String, username: String, password: String, onSuccess: () -> Unit) {
        if (serverUrl.isBlank() || username.isBlank() || password.isBlank()) {
            _uiState.update { it.copy(error = "모든 항목을 입력해주세요") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, error = null) }
            try {
                val normalizedUrl = serverUrl.trim().trimEnd('/')
                val response = apiClient.login(normalizedUrl, username.trim(), password)
                tokenStore.save(normalizedUrl, response.token)
                _uiState.update { it.copy(loading = false) }
                onSuccess()
            } catch (e: Exception) {
                _uiState.update { it.copy(loading = false, error = e.message ?: "로그인에 실패했습니다") }
            }
        }
    }
}
