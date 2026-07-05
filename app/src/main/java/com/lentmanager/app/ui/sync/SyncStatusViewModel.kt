package com.lentmanager.app.ui.sync

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lentmanager.app.data.SmsSendLogDao
import com.lentmanager.app.data.SmsSendLogEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class SyncStatusViewModel(sendLogDao: SmsSendLogDao) : ViewModel() {
    val entries: StateFlow<List<SmsSendLogEntity>> = sendLogDao.observeRecent()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}
