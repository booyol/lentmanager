package com.lentmanager.app.ui.components

import androidx.compose.ui.graphics.Color
import com.lentmanager.app.domain.PaymentStatus
import com.lentmanager.app.ui.theme.StatusOverdue
import com.lentmanager.app.ui.theme.StatusPaid
import com.lentmanager.app.ui.theme.StatusUnpaid

fun PaymentStatus.color(): Color = when (this) {
    PaymentStatus.PAID -> StatusPaid
    PaymentStatus.UNPAID -> StatusUnpaid
    PaymentStatus.OVERDUE -> StatusOverdue
}

fun PaymentStatus.label(): String = when (this) {
    PaymentStatus.PAID -> "완납"
    PaymentStatus.UNPAID -> "미납"
    PaymentStatus.OVERDUE -> "연체"
}
