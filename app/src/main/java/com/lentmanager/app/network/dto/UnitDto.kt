package com.lentmanager.app.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class UnitDto(
    val id: Long = 0,
    val roomNumber: String,
    val tenantName: String,
    val monthlyRent: Long,
    val dueDay: Int,
    val isActive: Boolean = true,
    val memo: String? = null,
    val aliases: List<String> = emptyList(),
)
