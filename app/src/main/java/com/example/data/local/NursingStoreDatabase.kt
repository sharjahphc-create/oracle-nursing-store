package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [LocalTransactionEntity::class, AuditEventEntity::class],
  version = 1,
  exportSchema = false,
)
abstract class NursingStoreDatabase : RoomDatabase() {
  abstract fun nursingStoreDao(): NursingStoreDao

  companion object {
    @Volatile private var instance: NursingStoreDatabase? = null

    fun getInstance(context: Context): NursingStoreDatabase {
      return instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
              context.applicationContext,
              NursingStoreDatabase::class.java,
              "nursing_store_phase1.db",
            )
              .build()
              .also { instance = it }
        }
    }
  }
}
