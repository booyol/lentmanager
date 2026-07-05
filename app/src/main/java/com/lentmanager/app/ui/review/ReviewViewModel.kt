package com.lentmanager.app.ui.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lentmanager.app.network.ApiClient
import com.lentmanager.app.network.dto.PaymentRecordDto
import com.lentmanager.app.network.dto.UnitDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ReviewViewModel(private val apiClient: ApiClient) : ViewModel() {

    private val _pendingReview = MutableStateFlow<List<PaymentRecordDto>>(emptyList())
    val pendingReview: StateFlow<List<PaymentRecordDto>> = _pendingReview.asStateFlow()

    private val _unmatched = MutableStateFlow<List<PaymentRecordDto>>(emptyList())
    val unmatched: StateFlow<List<PaymentRecordDto>> = _unmatched.asStateFlow()

    private val _activeUnits = MutableStateFlow<List<UnitDto>>(emptyList())
    val activeUnits: StateFlow<List<UnitDto>> = _activeUnits.asStateFlow()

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
                _pendingReview.value = apiClient.pendingReview()
                _unmatched.value = apiClient.unmatched()
                _activeUnits.value = apiClient.getUnits().filter { it.isActive }
            } catch (e: Exception) {
                _error.value = e.message ?: "불러오지 못했습니다"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun assignToUnit(payment: PaymentRecordDto, unitId: Long) {
        viewModelScope.launch {
            try {
                apiClient.assignPayment(payment.id, unitId)
                refresh()
            } catch (e: Exception) {
                _error.value = e.message ?: "매칭 지정에 실패했습니다"
            }
        }
    }
}
