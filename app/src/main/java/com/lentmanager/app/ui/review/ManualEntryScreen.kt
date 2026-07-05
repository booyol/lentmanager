package com.lentmanager.app.ui.review

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import com.lentmanager.app.ui.dashboard.MonthSelector
import com.lentmanager.app.ui.rememberAppContainer
import java.time.YearMonth
import kotlinx.coroutines.launch

@Composable
fun ManualEntryScreen(onDone: () -> Unit) {
    val container = rememberAppContainer()
    val viewModel: ManualEntryViewModel = viewModel(
        factory = GenericViewModelFactory { ManualEntryViewModel(container.apiClient) },
    )
    val scope = rememberCoroutineScope()
    val activeUnits by viewModel.activeUnits.collectAsState()

    var selectedUnit by remember { mutableStateOf<UnitDto?>(null) }
    var yearMonth by remember { mutableStateOf(YearMonth.now()) }
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var unitMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(activeUnits) {
        if (selectedUnit == null && activeUnits.isNotEmpty()) {
            selectedUnit = activeUnits.first()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("입금 수동 입력") },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "뒤로")
                    }
                },
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(8.dp))
            Text("세대", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))

            Box {
                OutlinedButton(onClick = { unitMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        selectedUnit?.let { "${it.roomNumber} (${it.tenantName})" } ?: "등록된 세대가 없습니다",
                    )
                }
                DropdownMenu(expanded = unitMenuExpanded, onDismissRequest = { unitMenuExpanded = false }) {
                    activeUnits.forEach { unit ->
                        DropdownMenuItem(
                            text = { Text("${unit.roomNumber} (${unit.tenantName})") },
                            onClick = {
                                selectedUnit = unit
                                unitMenuExpanded = false
                            },
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text("어느 달 월세인가요", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            MonthSelector(selected = yearMonth, onSelect = { yearMonth = it })

            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { c -> c.isDigit() } },
                label = { Text("입금액 (원)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("메모 (예: 현금 수령)") },
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    val unit = selectedUnit ?: return@Button
                    val amount = amountText.toLongOrNull() ?: return@Button
                    if (amount <= 0) return@Button

                    scope.launch {
                        viewModel.save(unit.id, amount, yearMonth.toString(), note.trim().ifBlank { null })
                        onDone()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("저장")
            }
        }
    }
}
