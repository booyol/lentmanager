package com.lentmanager.app.ui.dashboard

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lentmanager.app.domain.PaymentStatus
import com.lentmanager.app.domain.UnitPaymentStatus
import com.lentmanager.app.ui.components.ProgressRing
import com.lentmanager.app.ui.theme.Purple40

@Composable
fun SummaryCard(
    statuses: List<UnitPaymentStatus>,
    rescanning: Boolean,
    onRescanClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val paidCount = statuses.count { it.status == PaymentStatus.PAID }
    val total = statuses.size
    val rate = if (total == 0) 0f else paidCount.toFloat() / total

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Purple40),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "이번 달 수납 현황",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "$paidCount / $total 세대 완납",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }

            Spacer(Modifier.width(12.dp))

            ProgressRing(
                progress = rate,
                color = MaterialTheme.colorScheme.onPrimary,
                label = "${(rate * 100).toInt()}%",
                size = 56.dp,
            )

            Spacer(Modifier.width(4.dp))

            if (rescanning) {
                CircularProgressIndicator(
                    modifier = Modifier.width(24.dp).height(24.dp).padding(start = 8.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp,
                )
            } else {
                IconButton(onClick = onRescanClick) {
                    Icon(
                        Icons.Filled.Refresh,
                        contentDescription = "문자함 다시 스캔",
                        tint = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        }
    }
}
