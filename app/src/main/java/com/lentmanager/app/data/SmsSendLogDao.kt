package com.lentmanager.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SmsSendLogDao {

    @Insert
    suspend fun insert(entry: SmsSendLogEntity): Long

    @Update
    suspend fun update(entry: SmsSendLogEntity)

    @Query("SELECT * FROM sms_send_log WHERE id = :id")
    suspend fun getById(id: Long): SmsSendLogEntity?

    @Query("SELECT * FROM sms_send_log ORDER BY receivedAt DESC LIMIT 200")
    fun observeRecent(): Flow<List<SmsSendLogEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM sms_send_log WHERE receivedAt = :receivedAt AND body = :body)")
    suspend fun exists(receivedAt: Long, body: String): Boolean
}
