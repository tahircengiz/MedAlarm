package com.medalarm.app.widget

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Triggers a refresh of all placed MedAlarm home screen widgets whenever
 * today's doses or active medications/routines change.
 */
@Singleton
class WidgetUpdater @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun refresh() {
        MedAlarmWidgetProvider.requestRefresh(context)
    }
}
