package com.lentmanager.app.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun MonthSelector(
    selected: YearMonth,
    onSelect: (YearMonth) -> Unit,
    modifier: Modifier = Modifier,
) {
    val current = YearMonth.now()
    val months = remember(current) { (-6..2).map { current.plusMonths(it.toLong()) } }
    val listState = rememberLazyListState()

    LaunchedEffect(selected) {
        val index = months.indexOf(selected).coerceAtLeast(0)
        listState.animateScrollToItem(maxOf(0, index - 2))
    }

    LazyRow(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 4.dp),
    ) {
        items(months) { month ->
            MonthChip(month = month, isSelected = month == selected, onClick = { onSelect(month) })
        }
    }
}

@Composable
private fun MonthChip(month: YearMonth, isSelected: Boolean, onClick: () -> Unit) {
    val background = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val textColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .padding(end = 10.dp)
            .size(width = 56.dp, height = 64.dp)
            .background(background, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = month.month.getDisplayName(TextStyle.SHORT, Locale.KOREAN),
                style = MaterialTheme.typography.labelMedium,
                color = textColor,
            )
            Text(
                text = month.year.toString().takeLast(2) + "'",
                style = MaterialTheme.typography.bodySmall,
                color = textColor,
            )
        }
    }
}
