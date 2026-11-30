package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [DraftEntity::class, CalendarEntity::class, MenuItemEntity::class],
    version = 3,
    exportSchema = false
)
abstract class MagicBrewDatabase : RoomDatabase() {
    abstract fun magicBrewDao(): MagicBrewDao

    companion object {
        @Volatile
        private var INSTANCE: MagicBrewDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cafe_menu_items` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `price` TEXT NOT NULL,
                        `isAvailable` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `cafe_menu_items` ADD COLUMN `imageUrl` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `cafe_menu_items` ADD COLUMN `sourceId` TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): MagicBrewDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MagicBrewDatabase::class.java,
                    "magic_brew_boss.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
