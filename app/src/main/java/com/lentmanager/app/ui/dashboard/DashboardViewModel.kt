package com.lentmanager.app.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lentmanager.app.domain.PaymentStatus
import com.lentmanager.app.domain.UnitPaymentStatus
import com.lentmanager.app.domain.computeUnitPaymentStatuses
import com.lentmanager.app.network.ApiClient
import com.lentmanager.app.sms.SmsRescanner
import java.time.YearMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DashboardViewModel(
    private val apiClient: ApiClient,
    private val smsRescanner: SmsRescanner,
) : ViewModel() {

    private val _selectedYearMonth = MutableStateFlow(YearMonth.now())
    val selectedYearMonth: StateFlow<YearMonth> = _selectedYearMonth.asStateFlow()

    private val _filter = MutableStateFlow<PaymentStatus?>(null)
    val filter: StateFlow<PaymentStatus?> = _filter.asStateFlow()

    private val _unitStatuses = MutableStateFlow<List<UnitPaymentStatus>>(emptyList())
    val unitStatuses: StateFlow<List<UnitPaymentStatus>> = _unitStatuses.asStateFlow()

    private val _pendingCount = MutableStateFlow(0)
    val pendingCount: StateFlow<Int> = _pendingCount.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _rescanning = MutableStateFlow(false)
    val rescanning: StateFlow<Boolean> = _rescanning.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        refresh()
    }

    fun selectYearMonth(yearMonth: YearMonth) {
        _selectedYearMonth.value = yearMonth
        refresh()
    }

    fun selectFilter(status: PaymentStatus?) {
        _filter.value = status
    }

    fun refresh() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val yearMonth = _selectedYearMonth.value
                val units = apiClient.getUnits().filter { it.isActive }
                val totals = apiClient.monthlyTotals(yearMonth.toString())
                _unitStatuses.value = computeUnitPaymentStatuses(units, totals, yearMonth)

                val pending = apiClient.pendingReview()
                val unmatched = apiClient.unmatched()
                _pendingCount.value = pending.size + unmatched.size
            } catch (e: Exception) {
                _error.value = e.message ?: "데이터를 불러오지 못했습니다"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun rescanInbox() {
        viewModelScope.launch {
            _rescanning.value = true
            try {
                val count = withContext(Dispatchers.IO) { smsRescanner.rescanInbox() }
                _snackbarMessage.value = "문자 ${count}건을 서버로 전달 요청했습니다"
                refresh()
            } catch (e: Exception) {
                _snackbarMessage.value = "재스캔 실패: ${e.message}"
            } finally {
                _rescanning.value = false
            }
        }
    }

    fun consumeSnackbarMessage() {
        _snackbarMessage.value = null
    }
}
