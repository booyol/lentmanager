package com.lentmanager.app.ui.unit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lentmanager.app.network.dto.UnitDto
import com.lentmanager.app.ui.GenericViewModelFactory
import com.lentmanager.app.ui.rememberAppContainer
import kotlinx.coroutines.launch

@Composable
fun UnitEditScreen(
    unitId: Long,
    onDone: () -> Unit,
) {
    val container = rememberAppContainer()
    val viewModel: UnitEditViewModel = viewModel(
        factory = GenericViewModelFactory { UnitEditViewModel(container.apiClient) },
    )
    val scope = rememberCoroutineScope()

    var roomNumber by remember { mutableStateOf("") }
    var tenantName by remember { mutableStateOf("") }
    var monthlyRentText by remember { mutableStateOf("") }
    var dueDayText by remember { mutableStateOf("5") }
    var aliasesText by remember { mutableStateOf("") }
    var isActive by remember { mutableStateOf(true) }
    var memo by remember { mutableStateOf("") }

    LaunchedEffect(unitId) {
        val existing = viewModel.loadUnit(unitId)
        if (existing != null) {
            roomNumber = existing.roomNumber
            tenantName = existing.tenantName
            monthlyRentText = existing.monthlyRent.toString()
            dueDayText = existing.dueDay.toString()
            aliasesText = existing.aliases.joinToString(", ")
            isActive = existing.isActive
            memo = existing.memo ?: ""
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (unitId == 0L) "세대 추가" else "세대 수정") },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "뒤로")
                    }
                },
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = roomNumber,
                onValueChange = { roomNumber = it },
                label = { Text("호수 (예: 301호)") },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = tenantName,
                onValueChange = { tenantName = it },
                label = { Text("세입자명") },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = monthlyRentText,
                onValueChange = { monthlyRentText = it.filter { c -> c.isDigit() } },
                label = { Text("월세 (원)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = dueDayText,
                onValueChange = { dueDayText = it.filter { c -> c.isDigit() }.take(2) },
                label = { Text("매월 납부일 (1~31)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = aliasesText,
                onValueChange = { aliasesText = it },
                label = { Text("입금자명 (여러 명이면 쉼표로 구분, 예: 홍길동, 김영희)") },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = memo,
                onValueChange = { memo = it },
                label = { Text("메모 (선택)") },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))

            Row(
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("현재 임대 중", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = isActive, onCheckedChange = { isActive = it })
            }

            Spacer(Modifier.height(24.dp))

            Button(
                onClick = {
                    val rent = monthlyRentText.toLongOrNull() ?: 0L
                    val dueDay = (dueDayText.toIntOrNull() ?: 5).coerceIn(1, 31)
                    if (roomNumber.isBlank() || tenantName.isBlank() || rent <= 0) return@Button

                    val aliases = aliasesText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    val dto = UnitDto(
                        id = unitId,
                        roomNumber = roomNumber.trim(),
                        tenantName = tenantName.trim(),
                        monthlyRent = rent,
                        dueDay = dueDay,
                        isActive = isActive,
                        memo = memo.trim().ifBlank { null },
                        aliases = aliases,
                    )

                    scope.launch {
                        viewModel.save(dto)
                        onDone()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("저장")
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
