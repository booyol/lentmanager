package com.lentmanager.app.sms

import android.content.Context
import android.provider.Telephony
import com.lentmanager.app.data.SmsSendLogDao
import com.lentmanager.app.data.SmsSendLogEntity

/**
 * 앱이 꺼져 있던 동안 놓친 SMS를 보완하기 위한 수신함 재스캔.
 * 대시보드의 "문자함 다시 스캔" 버튼에서 호출. ContentResolver 조회는 동기이므로
 * 호출부(ViewModel)에서 Dispatchers.IO 위에서 실행해야 한다.
 * dedupe는 로컬 SmsSendLog 기준(서버에도 receivedAt+body dedupe가 한 번 더 있음 — 이중 안전장치).
 */
class SmsRescanner(
    private val context: Context,
    private val sendLogDao: SmsSendLogDao,
) {
    suspend fun rescanInbox(sinceMillis: Long = 0L): Int {
        var queuedCount = 0
        val projection = arrayOf(
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE,
        )

        context.contentResolver.query(
            Telephony.Sms.Inbox.CONTENT_URI,
            projection,
            "${Telephony.Sms.DATE} >= ?",
            arrayOf(sinceMillis.toString()),
            "${Telephony.Sms.DATE} ASC",
        )?.use { cursor ->
            val addressIndex = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
            val bodyIndex = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
            val dateIndex = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)

            while (cursor.moveToNext()) {
                val sender = cursor.getString(addressIndex) ?: ""
                val body = cursor.getString(bodyIndex) ?: continue
                val receivedAt = cursor.getLong(dateIndex)

                if (!sendLogDao.exists(receivedAt, body)) {
                    val id = sendLogDao.insert(SmsSendLogEntity(sender = sender, body = body, receivedAt = receivedAt))
                    SmsForwardWorker.enqueue(context, id)
                    queuedCount++
                }
            }
        }
        return queuedCount
    }
}
