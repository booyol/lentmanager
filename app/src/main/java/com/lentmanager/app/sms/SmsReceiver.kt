package com.lentmanager.app.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.lentmanager.app.data.SmsSendLogDatabase
import com.lentmanager.app.data.SmsSendLogEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * 원문을 파싱하지 않는다 — SmsSendLog에 기록하고 서버로 전달만 한다 (파싱/매칭은 서버 전담,
 * docs/ARCHITECTURE.md 참고). goAsync()로 receiver 수명을 연장해 DB 기록 + Worker enqueue가
 * onReceive 종료 전에 확실히 끝나도록 한다.
 */
class SmsReceiver : BroadcastReceiver() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        val sender = messages[0].originatingAddress ?: ""
        val body = messages.joinToString(separator = "") { it.messageBody ?: "" }
        val receivedAt = messages[0].timestampMillis

        val pendingResult = goAsync()
        scope.launch {
            try {
                val dao = SmsSendLogDatabase.getInstance(context).sendLogDao()
                if (!dao.exists(receivedAt, body)) {
                    val id = dao.insert(SmsSendLogEntity(sender = sender, body = body, receivedAt = receivedAt))
                    SmsForwardWorker.enqueue(context, id)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
