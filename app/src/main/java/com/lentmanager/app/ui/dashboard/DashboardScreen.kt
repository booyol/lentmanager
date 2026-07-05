package com.lentmanager.app.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lentmanager.app.ui.GenericViewModelFactory
import com.lentmanager.app.ui.rememberAppContainer
import com.lentmanager.app.ui.theme.StatusOverdue

@Composable
fun DashboardScreen(
    onReviewClick: () -> Unit,
    onSyncStatusClick: () -> Unit,
    onLogout: () -> Unit,
) {
    val container = rememberAppContainer()
    val viewModel: DashboardViewModel = viewModel(
        factory = GenericViewModelFactory { DashboardViewModel(container.apiClient, container.smsRescanner) },
    )

    val yearMonth by viewModel.selectedYearMonth.collectAsState()
    val filter by viewModel.filter.collectAsState()
    val statuses by viewModel.unitStatuses.collectAsState()
    val pendingCount by viewModel.pendingCount.collectAsState()
    val rescanning by viewModel.rescanning.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val snackbarMessage by viewModel.snackbarMessage.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeSnackbarMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp),
        ) {
            Spacer(Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Text("월세 현황", style = MaterialTheme.typography.headlineMedium)

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onSyncStatusClick) {
                        Icon(Icons.Filled.History, contentDescription = "SMS 전달 현황")
                    }
                    BadgedBox(
                        badge = {
                            if (pendingCount > 0) {
                                Badge { Text(pendingCount.toString()) }
                            }
                        },
                    ) {
                        IconButton(onClick = onReviewClick) {
                            Icon(Icons.Filled.Notifications, contentDescription = "확인 대기 항목")
                        }
                    }
                    IconButton(onClick = onLogout) {
                        Icon(Icons.Filled.Logout, contentDescription = "로그아웃")
                    }
                }
            }

            if (isLoading) {
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            if (error != null) {
                Spacer(Modifier.height(8.dp))
                Text(error!!, color = StatusOverdue, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(Modifier.height(8.dp))
            MonthSelector(selected = yearMonth, onSelect = viewModel::selectYearMonth)

            Spacer(Modifier.height(16.dp))
            SummaryCard(statuses = statuses, rescanning = rescanning, onRescanClick = viewModel::rescanInbox)

            Spacer(Modifier.height(16.dp))
            FilterChipsRow(selected = filter, onSelect = viewModel::selectFilter)

            Spacer(Modifier.height(12.dp))

            val filtered = remember(statuses, filter) {
                statuses.filter { filter == null || it.status == filter }
            }

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        if (statuses.isEmpty()) "등록된 세대가 없습니다. 세대관리에서 추가해주세요." else "해당하는 세대가 없습니다.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 96.dp, top = 4.dp),
                ) {
                    items(filtered, key = { it.unit.id }) { status ->
                        UnitStatusCard(status = status, onClick = { })
                    }
                }
            }
        }
    }
}
