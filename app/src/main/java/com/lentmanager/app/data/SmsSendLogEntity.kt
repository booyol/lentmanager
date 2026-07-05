package com.lentmanager.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class SendStatus { PENDING, SENT, FAILED }

/**
 * 도메인 데이터가 아니다 — "이 SMS를 서버로 보내려 시도했다"는 배달 감사 로그.
 * 서버가 유일한 도메인 저장소라는 원칙과 별개로, 배달 신뢰성/가시성을 위해 존재.
 * docs/ARCHITECTURE.md "SMS 전달 신뢰성" 참고.
 */
@Entity(tableName = "sms_send_log")
data class SmsSendLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val sender: String,
    val body: String,
    val receivedAt: Long,
    val status: SendStatus = SendStatus.PENDING,
    val attempts: Int = 0,
    val lastAttemptAt: Long? = null,
    val lastError: String? = null,
)
