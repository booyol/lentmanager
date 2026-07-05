package com.lentmanager.app

import android.content.Context
import com.lentmanager.app.data.SmsSendLogDatabase
import com.lentmanager.app.network.ApiClient
import com.lentmanager.app.network.TokenStore
import com.lentmanager.app.sms.SmsRescanner

/**
 * 수동 조립 DI 컨테이너. 도메인 데이터(Room)는 더 이상 없다 — 서버가 유일한 저장소.
 * 여기 있는 로컬 상태는 TokenStore(로그인 정보)와 SmsSendLogDao(배달 감사 로그)뿐이다.
 */
class AppContainer(context: Context) {
    val tokenStore = TokenStore(context)
    val apiClient = ApiClient(tokenStore)

    val sendLogDao = SmsSendLogDatabase.getInstance(context).sendLogDao()
    val smsRescanner = SmsRescanner(context.applicationContext, sendLogDao)
}
