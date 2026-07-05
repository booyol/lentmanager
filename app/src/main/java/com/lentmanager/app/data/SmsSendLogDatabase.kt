package com.lentmanager.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

class SendStatusConverters {
    @TypeConverter
    fun fromStatus(status: SendStatus): String = status.name

    @TypeConverter
    fun toStatus(value: String): SendStatus = SendStatus.valueOf(value)
}

@Database(entities = [SmsSendLogEntity::class], version = 1, exportSchema = false)
@TypeConverters(SendStatusConverters::class)
abstract class SmsSendLogDatabase : RoomDatabase() {
    abstract fun sendLogDao(): SmsSendLogDao

    companion object {
        @Volatile
        private var instance: SmsSendLogDatabase? = null

        fun getInstance(context: Context): SmsSendLogDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SmsSendLogDatabase::class.java,
                    "sms_send_log.db",
                ).build().also { instance = it }
            }
    }
}
