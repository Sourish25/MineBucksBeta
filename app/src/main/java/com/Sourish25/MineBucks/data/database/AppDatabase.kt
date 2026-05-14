package com.Sourish25.MineBucks.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.migration.Migration

@Database(entities = [RevenueSnapshot::class, ExpenseEntity::class], version = 1, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun revenueDao(): RevenueDao
    abstract fun expenseDao(): ExpenseDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        // Define migrations here
        // Example: val MIGRATION_1_2 = object : Migration(1, 2) {
        //     override fun migrate(database: SupportSQLiteDatabase) {
        //         database.execSQL("ALTER TABLE revenue_snapshots ADD COLUMN new_column TEXT")
        //     }
        // }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "app_database"
                )
                    // For production, remove fallbackToDestructiveMigration() and add proper migrations
                    // .addMigrations(MIGRATION_1_2, MIGRATION_2_3, ...)
                    .fallbackToDestructiveMigration() // TODO: Replace with proper migrations before releasing to production
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
