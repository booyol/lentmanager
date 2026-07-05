package com.lentmanager.app.ui.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lentmanager.app.network.ApiClient
import com.lentmanager.app.network.dto.ManualEntryRequest
import com.lentmanager.app.network.dto.UnitDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ManualEntryViewModel(private val apiClient: ApiClient) : ViewModel() {

    private val _activeUnits = MutableStateFlow<List<UnitDto>>(emptyList())
    val activeUnits: StateFlow<List<UnitDto>> = _activeUnits.asStateFlow()

    init {
        viewModelScope.launch {
            _activeUnits.value = apiClient.getUnits().filter { it.isActive }
        }
    }

    suspend fun save(unitId: Long, amount: Long, yearMonth: String, note: String?) {
        apiClient.manualEntry(ManualEntryRequest(unitId, amount, yearMonth, note))
    }
}
