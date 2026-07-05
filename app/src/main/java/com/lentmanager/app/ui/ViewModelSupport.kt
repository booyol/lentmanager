package com.lentmanager.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.lentmanager.app.AppContainer
import com.lentmanager.app.LentManagerApp

@Composable
fun rememberAppContainer(): AppContainer {
    val app = LocalContext.current.applicationContext as LentManagerApp
    return app.container
}

class GenericViewModelFactory<T : ViewModel>(private val creator: () -> T) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <U : ViewModel> create(modelClass: Class<U>): U = creator() as U
}
