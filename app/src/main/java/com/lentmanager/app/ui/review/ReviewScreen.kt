package com.lentmanager.app.ui.review

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.material3.LinearProgressIndicator
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lentmanager.app.network.dto.PaymentRecordDto
import com.lentmanager.app.network.dto.UnitDto
import com.lentmanager.app.ui.GenericViewModelFactory
import com.lentmanager.app.ui.rememberAppContainer
import com.lentmanager.app.ui.theme.StatusOverdue
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val dateFormatter = DateTimeFormatter.ofPattern("MM/dd HH:mm")

@Composable
fun ReviewScreen() {
    val container = rememberAppContainer()
    val viewModel: ReviewViewModel = viewModel(
        factory = GenericViewModelFactory { ReviewViewModel(container.apiClient) },
    )

    val pendingReview by viewModel.pendingReview.collectAsState()
    val unmatched by viewModel.unmatched.collectAsState()
    val activeUnits by viewModel.activeUnits.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    Scaffold(
        topBar = { TopAppBar(title = { Text("매칭 확인") }) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        val items = pendingReview + unmatched

        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (items.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("확인이 필요한 입금 내역이 없습니다.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(items, key = { it.id }) { payment ->
                        ReviewCard(
                            payment = payment,
                            activeUnits = activeUnits,
                            onAssign = { unitId -> viewModel.assignToUnit(payment, unitId) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewCard(
    payment: PaymentRecordDto,
    activeUnits: List<UnitDto>,
    onAssign: (Long) -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val receivedAt = remember(payment.receivedAt) {
        Instant.ofEpochMilli(payment.receivedAt).atZone(ZoneId.systemDefault()).format(dateFormatter)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text(
                "${payment.depositorName} · ${"%,d".format(payment.amount)}원",
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                "$receivedAt · ${payment.bankName ?: "은행 미상"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (payment.matchNote != null) {
                Spacer(Modifier.height(6.dp))
                Text(payment.matchNote, style = MaterialTheme.typography.bodySmall, color = StatusOverdue)
            }

            Spacer(Modifier.height(10.dp))

            Box {
                OutlinedButton(onClick = { menuExpanded = true }) {
                    Text("세대 지정")
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    if (activeUnits.isEmpty()) {
                        DropdownMenuItem(text = { Text("등록된 세대가 없습니다") }, onClick = { menuExpanded = false })
                    }
                    activeUnits.forEach { unit ->
                        DropdownMenuItem(
                            text = { Text("${unit.roomNumber} (${unit.tenantName})") },
                            onClick = {
                                onAssign(unit.id)
                                menuExpanded = false
                            },
                        )
                    }
                }
            }
        }
    }
}
