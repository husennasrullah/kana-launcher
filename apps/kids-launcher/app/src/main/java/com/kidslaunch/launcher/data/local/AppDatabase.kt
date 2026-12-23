package com.kidslaunch.launcher.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.kidslaunch.launcher.data.local.dao.UsageEventDao
import com.kidslaunch.launcher.data.local.dao.WhitelistedAppDao
import com.kidslaunch.launcher.data.local.entity.UsageEventEntity
import com.kidslaunch.launcher.data.local.entity.WhitelistedAppEntity
import com.kidslaunch.shared.UsageEventType

@Database(
    entities = [WhitelistedAppEntity::class, UsageEventEntity::class],
    version = 2,
    exportSchema = false,
)
@TypeConverters(AppDatabase.Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun whitelistedAppDao(): WhitelistedAppDao
    abstract fun usageEventDao(): UsageEventDao

    class Converters {
        @TypeConverter
        fun fromEventType(type: UsageEventType): String = type.name

        @TypeConverter
        fun toEventType(value: String): UsageEventType = UsageEventType.valueOf(value)
    }

    companion object {
        const val NAME = "kids_launcher.db"

        /** Kategori pilihan orang tua. Migrasi biasa supaya whitelist dan riwayat yang belum terkirim tidak hilang. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE whitelisted_apps ADD COLUMN category TEXT")
            }
        }
    }
}
