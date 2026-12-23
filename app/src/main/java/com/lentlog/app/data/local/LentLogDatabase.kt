package com.lentlog.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [LoanEntity::class, RepaymentEntity::class],
    version = 1,
    exportSchema = true
)
abstract class LentLogDatabase : RoomDatabase() {
    abstract fun loanDao(): LoanDao

    companion object {
        private const val DATABASE_NAME = "lentlog.db"

        @Volatile
        private var instance: LentLogDatabase? = null

        fun getInstance(context: Context): LentLogDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    LentLogDatabase::class.java,
                    DATABASE_NAME
                ).build().also { instance = it }
            }
        }
    }
}
