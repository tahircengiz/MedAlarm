package com.medalarm.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.medalarm.app.data.local.converter.Converters
import com.medalarm.app.data.local.dao.DoseLogDao
import com.medalarm.app.data.local.dao.MedicationDao
import com.medalarm.app.data.local.dao.RoutineDailyLogDao
import com.medalarm.app.data.local.dao.ScheduleDao
import com.medalarm.app.data.local.entity.DoseLogEntity
import com.medalarm.app.data.local.entity.MedicationEntity
import com.medalarm.app.data.local.entity.RoutineDailyLogEntity
import com.medalarm.app.data.local.entity.ScheduleEntity

@Database(
    entities = [
        MedicationEntity::class,
        ScheduleEntity::class,
        DoseLogEntity::class,
        RoutineDailyLogEntity::class
    ],
    version = 5,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class MedAlarmDatabase : RoomDatabase() {
    abstract fun medicationDao(): MedicationDao
    abstract fun scheduleDao(): ScheduleDao
    abstract fun doseLogDao(): DoseLogDao
    abstract fun routineDailyLogDao(): RoutineDailyLogDao

    companion object {
        const val DB_NAME = "medalarm.db"

        /** v2: box photo support — medications.photoPath (nullable, app-internal file path). */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE medications ADD COLUMN photoPath TEXT")
            }
        }

        /**
         * v3: daily wellness routines (medications.itemKind) + optional daily cutoff
         * for interval schedules (schedules.intervalEndTime).
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE medications ADD COLUMN itemKind TEXT NOT NULL DEFAULT 'MEDICATION'"
                )
                db.execSQL("ALTER TABLE schedules ADD COLUMN intervalEndTime TEXT")
            }
        }

        /**
         * v4: daily routine numeric goals (medications.dailyGoalTarget, dailyGoalUnit) +
         * quick-log counter table (routine_daily_logs).
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE medications ADD COLUMN dailyGoalTarget INTEGER")
                db.execSQL("ALTER TABLE medications ADD COLUMN dailyGoalUnit TEXT")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `routine_daily_logs` (
                        `medicationId` INTEGER NOT NULL,
                        `date` TEXT NOT NULL,
                        `extraCount` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`medicationId`, `date`),
                        FOREIGN KEY(`medicationId`) REFERENCES `medications`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_routine_daily_logs_medicationId` ON `routine_daily_logs` (`medicationId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_routine_daily_logs_date` ON `routine_daily_logs` (`date`)"
                )
            }
        }

        /**
         * v5: per-item notification sound override (medications.soundKey) +
         * timed vacation/break pause date (medications.pausedUntil).
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE medications ADD COLUMN soundKey TEXT")
                db.execSQL("ALTER TABLE medications ADD COLUMN pausedUntil TEXT")
            }
        }
    }
}
