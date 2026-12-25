package com.lentlog.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [LoanEntity::class, RepaymentEntity::class],
    version = 2,
    exportSchema = true
)
abstract class LentLogDatabase : RoomDatabase() {
    abstract fun loanDao(): LoanDao

    companion object {
        private const val DATABASE_NAME = "lentlog.db"

        const val MIGRATION_1_2_SQL =
            "ALTER TABLE loans ADD COLUMN direction TEXT NOT NULL DEFAULT 'LENT'"

        /**
         * Non-destructive upgrade from v0.1.0/v0.1.1 (schema v1) to v2:
         * adds the non-null `direction` column defaulting all existing rows to 'LENT'.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(MIGRATION_1_2_SQL)
            }
        }

        @Volatile
        private var instance: LentLogDatabase? = null

        fun getInstance(context: Context): LentLogDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    LentLogDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
