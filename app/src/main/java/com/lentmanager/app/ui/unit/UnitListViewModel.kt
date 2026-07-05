package com.lentmanager.app.ui.unit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lentmanager.app.network.ApiClient
import com.lentmanager.app.network.dto.UnitDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class UnitListViewModel(private val apiClient: ApiClient) : ViewModel() {

    private val _units = MutableStateFlow<List<UnitDto>>(emptyList())
    val units: StateFlow<List<UnitDto>> = _units.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                _units.value = apiClient.getUnits().sortedBy { it.roomNumber }
            } catch (e: Exception) {
                _error.value = e.message ?: "세대 목록을 불러오지 못했습니다"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun deleteUnit(id: Long) {
        viewModelScope.launch {
            try {
                apiClient.deleteUnit(id)
                refresh()
            } catch (e: Exception) {
                _error.value = e.message ?: "삭제하지 못했습니다"
            }
        }
    }
}
