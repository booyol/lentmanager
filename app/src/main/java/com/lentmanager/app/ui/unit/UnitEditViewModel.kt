package com.lentmanager.app.ui.unit

import androidx.lifecycle.ViewModel
import com.lentmanager.app.network.ApiClient
import com.lentmanager.app.network.dto.UnitDto

class UnitEditViewModel(private val apiClient: ApiClient) : ViewModel() {

    suspend fun loadUnit(unitId: Long): UnitDto? =
        if (unitId == 0L) null else apiClient.getUnits().firstOrNull { it.id == unitId }

    suspend fun save(dto: UnitDto) {
        if (dto.id == 0L) apiClient.createUnit(dto) else apiClient.updateUnit(dto.id, dto)
    }
}
