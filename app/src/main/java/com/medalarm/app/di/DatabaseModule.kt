package com.medalarm.app.di

import android.content.Context
import androidx.room.Room
import com.medalarm.app.data.local.MedAlarmDatabase
import com.medalarm.app.data.local.dao.DailyHealthNoteDao
import com.medalarm.app.data.local.dao.DoseLogDao
import com.medalarm.app.data.local.dao.MedicationDao
import com.medalarm.app.data.local.dao.RoutineDailyLogDao
import com.medalarm.app.data.local.dao.ScheduleDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context
    ): MedAlarmDatabase = Room.databaseBuilder(
        context,
        MedAlarmDatabase::class.java,
        MedAlarmDatabase.DB_NAME
    )
        .addMigrations(
            MedAlarmDatabase.MIGRATION_1_2,
            MedAlarmDatabase.MIGRATION_2_3,
            MedAlarmDatabase.MIGRATION_3_4,
            MedAlarmDatabase.MIGRATION_4_5,
            MedAlarmDatabase.MIGRATION_5_6
        )
        // Explicit migrations only — never silently wipe user medication/dose history.
        .build()

    @Provides fun provideMedicationDao(db: MedAlarmDatabase): MedicationDao = db.medicationDao()
    @Provides fun provideScheduleDao(db: MedAlarmDatabase): ScheduleDao = db.scheduleDao()
    @Provides fun provideDoseLogDao(db: MedAlarmDatabase): DoseLogDao = db.doseLogDao()
    @Provides fun provideRoutineDailyLogDao(db: MedAlarmDatabase): RoutineDailyLogDao = db.routineDailyLogDao()
    @Provides fun provideDailyHealthNoteDao(db: MedAlarmDatabase): DailyHealthNoteDao = db.dailyHealthNoteDao()
}
