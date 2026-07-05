package com.lentmanager.app.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

private val SMS_PERMISSIONS = listOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS)
private const val PREFS_NAME = "permission_gate"
private const val KEY_ASKED_BATTERY = "asked_battery_optimization"

private fun hasSmsPermissions(context: Context): Boolean =
    SMS_PERMISSIONS.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }

private fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    return powerManager.isIgnoringBatteryOptimizations(context.packageName)
}

private fun hasAskedBatteryOptimization(context: Context): Boolean =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_ASKED_BATTERY, false)

private fun markAskedBatteryOptimization(context: Context) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean(KEY_ASKED_BATTERY, true).apply()
}

/**
 * 1) SMS 권한 (핵심 기능, 필수) 2) 배터리 최적화 예외(1회만 물어봄, 건너뛰기 가능 — WorkManager가
 * SMS를 서버로 안정적으로 전달하는 데 도움됨, docs/ARCHITECTURE.md "SMS 전달 신뢰성" 참고)
 * 순서로 게이트를 통과해야 content()를 보여준다. 알림 권한(POST_NOTIFICATIONS)은 부가 기능이라
 * 거부돼도 막지 않고, SMS 권한 요청에 함께 끼워 요청만 한다.
 */
@Composable
fun PermissionGate(content: @Composable () -> Unit) {
    val context = LocalContext.current
    var smsGranted by remember { mutableStateOf(hasSmsPermissions(context)) }
    var batteryStepDone by remember {
        mutableStateOf(hasAskedBatteryOptimization(context) || isIgnoringBatteryOptimizations(context))
    }

    val requestedPermissions = remember {
        buildList {
            addAll(SMS_PERMISSIONS)
            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
        }.toTypedArray()
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        smsGranted = hasSmsPermissions(context)
    }
    val batteryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        markAskedBatteryOptimization(context)
        batteryStepDone = true
    }

    LaunchedEffect(Unit) {
        if (!smsGranted) permissionLauncher.launch(requestedPermissions)
    }

    when {
        !smsGranted -> PermissionRationale(onRequestClick = { permissionLauncher.launch(requestedPermissions) })
        !batteryStepDone -> BatteryOptimizationRationale(
            onRequestClick = {
                val intent = Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:${context.packageName}"),
                )
                batteryLauncher.launch(intent)
            },
            onSkip = {
                markAskedBatteryOptimization(context)
                batteryStepDone = true
            },
        )
        else -> content()
    }
}

@Composable
private fun PermissionRationale(onRequestClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "SMS 권한이 필요합니다",
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "은행 입금 알림 문자를 읽어 서버로 전달해야 세대별 월세 납부 현황을 자동으로 정리할 수 " +
                "있습니다. 문자 원문은 로그인한 본인 서버로만 전송됩니다.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onRequestClick) {
            Text("권한 허용하기")
        }
    }
}

@Composable
private fun BatteryOptimizationRationale(onRequestClick: () -> Unit, onSkip: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "배터리 최적화 예외 설정",
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "일부 제조사 배터리 절약 기능이 SMS를 서버로 전달하는 백그라운드 작업을 지연시킬 수 " +
                "있습니다. 이 앱을 배터리 최적화 예외로 설정하면 입금 알림이 더 안정적으로 전달됩니다.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onRequestClick) {
            Text("설정하기")
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onSkip) {
            Text("나중에")
        }
    }
}
