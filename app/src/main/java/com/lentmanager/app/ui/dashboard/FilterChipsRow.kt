package com.lentmanager.app.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lentmanager.app.domain.PaymentStatus
import com.lentmanager.app.ui.components.color
import com.lentmanager.app.ui.components.label

@Composable
fun FilterChipsRow(
    selected: PaymentStatus?,
    onSelect: (PaymentStatus?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
        FilterChipItem(text = "전체", isSelected = selected == null, color = MaterialTheme.colorScheme.primary) {
            onSelect(null)
        }
        PaymentStatus.entries.forEach { status ->
            FilterChipItem(text = status.label(), isSelected = selected == status, color = status.color()) {
                onSelect(status)
            }
        }
    }
}

@Composable
private fun FilterChipItem(text: String, isSelected: Boolean, color: androidx.compose.ui.graphics.Color, onClick: () -> Unit) {
    val background = if (isSelected) color else MaterialTheme.colorScheme.surface
    val textColor = if (isSelected) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.onSurfaceVariant

    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = textColor,
        modifier = Modifier
            .background(background, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
}
