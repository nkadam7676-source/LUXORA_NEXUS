package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        TransactionEntity::class,
        LedgerEntryEntity::class,
        ReferralEntity::class,
        NotificationEntity::class,
        AuditLogEntity::class,
        SupportTicketEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class LuxoraDatabase : RoomDatabase() {
    abstract fun dao(): LuxoraDao

    companion object {
        @Volatile
        private var INSTANCE: LuxoraDatabase? = null

        fun getInstance(context: Context): LuxoraDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LuxoraDatabase::class.java,
                    "luxora_nexus_sandbox.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
