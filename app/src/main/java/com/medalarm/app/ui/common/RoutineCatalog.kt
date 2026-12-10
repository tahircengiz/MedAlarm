package com.medalarm.app.ui.common

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.ui.graphics.vector.ImageVector
import com.medalarm.app.R
import com.medalarm.app.domain.model.ItemKind
import com.medalarm.app.domain.model.Medication
import com.medalarm.app.domain.model.ScheduleType
import java.time.LocalTime

/**
 * Filter option shared across Home, History, and Medications & Routines list.
 */
enum class ItemFilter {
    ALL,
    MEDICATIONS,
    ROUTINES;

    fun matches(kind: ItemKind): Boolean = when (this) {
        ALL -> true
        MEDICATIONS -> kind == ItemKind.MEDICATION
        ROUTINES -> kind == ItemKind.ROUTINE
    }
}

/**
 * Selectable icon option for daily wellness routines, persisted via [Medication.iconKey].
 */
data class RoutineIconOption(
    val key: String,
    val icon: ImageVector,
    @StringRes val labelRes: Int
)

/**
 * Ready-to-use wellness routine preset. Picking one pre-fills the routine form with
 * sensible defaults that the user can still customize before saving.
 */
data class RoutineTemplate(
    val key: String,
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    @StringRes val defaultNoteRes: Int?,
    val iconKey: String,
    val colorHex: String,
    val scheduleType: ScheduleType = ScheduleType.DAILY_TIMES,
    val defaultTimes: List<LocalTime> = emptyList(),
    val intervalHours: Int? = null,
    val intervalStartTime: LocalTime? = null,
    val intervalEndTime: LocalTime? = null,
    val defaultDailyGoalTarget: Int? = null,
    @StringRes val defaultDailyGoalUnitRes: Int? = null
)

object RoutineCatalog {

    const val ICON_WATER = "water"
    const val ICON_EXERCISE = "exercise"
    const val ICON_WALK = "walk"
    const val ICON_STRETCH = "stretch"
    const val ICON_MEDITATION = "meditation"
    const val ICON_SLEEP = "sleep"
    const val ICON_NUTRITION = "nutrition"
    const val ICON_WELLNESS = "wellness"

    const val TEMPLATE_CUSTOM = "custom"

    val iconOptions: List<RoutineIconOption> = listOf(
        RoutineIconOption(ICON_WATER, Icons.Outlined.WaterDrop, R.string.routine_icon_water),
        RoutineIconOption(ICON_EXERCISE, Icons.Outlined.FitnessCenter, R.string.routine_icon_exercise),
        RoutineIconOption(ICON_WALK, Icons.AutoMirrored.Outlined.DirectionsWalk, R.string.routine_icon_walk),
        RoutineIconOption(ICON_STRETCH, Icons.Outlined.AccessibilityNew, R.string.routine_icon_stretch),
        RoutineIconOption(ICON_MEDITATION, Icons.Outlined.SelfImprovement, R.string.routine_icon_meditation),
        RoutineIconOption(ICON_SLEEP, Icons.Outlined.Bedtime, R.string.routine_icon_sleep),
        RoutineIconOption(ICON_NUTRITION, Icons.Outlined.Restaurant, R.string.routine_icon_nutrition),
        RoutineIconOption(ICON_WELLNESS, Icons.Outlined.Spa, R.string.routine_icon_wellness),
    )

    val templates: List<RoutineTemplate> = listOf(
        RoutineTemplate(
            key = "water",
            titleRes = R.string.routine_tpl_water_title,
            subtitleRes = R.string.routine_tpl_water_subtitle,
            defaultNoteRes = R.string.routine_tpl_water_note,
            iconKey = ICON_WATER,
            colorHex = "#3F6FBE",
            scheduleType = ScheduleType.INTERVAL_HOURS,
            intervalHours = 2,
            intervalStartTime = LocalTime.of(9, 0),
            intervalEndTime = LocalTime.of(21, 0),
            defaultDailyGoalTarget = 8,
            defaultDailyGoalUnitRes = R.string.routine_goal_unit_glass
        ),
        RoutineTemplate(
            key = "exercise",
            titleRes = R.string.routine_tpl_exercise_title,
            subtitleRes = R.string.routine_tpl_exercise_subtitle,
            defaultNoteRes = R.string.routine_tpl_exercise_note,
            iconKey = ICON_EXERCISE,
            colorHex = "#5C913B",
            defaultTimes = listOf(LocalTime.of(8, 0))
        ),
        RoutineTemplate(
            key = "walk",
            titleRes = R.string.routine_tpl_walk_title,
            subtitleRes = R.string.routine_tpl_walk_subtitle,
            defaultNoteRes = R.string.routine_tpl_walk_note,
            iconKey = ICON_WALK,
            colorHex = "#00696C",
            defaultTimes = listOf(LocalTime.of(18, 0))
        ),
        RoutineTemplate(
            key = "stretch",
            titleRes = R.string.routine_tpl_stretch_title,
            subtitleRes = R.string.routine_tpl_stretch_subtitle,
            defaultNoteRes = R.string.routine_tpl_stretch_note,
            iconKey = ICON_STRETCH,
            colorHex = "#C76A2D",
            scheduleType = ScheduleType.INTERVAL_HOURS,
            intervalHours = 3,
            intervalStartTime = LocalTime.of(10, 0),
            intervalEndTime = LocalTime.of(19, 0),
            defaultDailyGoalTarget = 4,
            defaultDailyGoalUnitRes = R.string.routine_goal_unit_times
        ),
        RoutineTemplate(
            key = "meditation",
            titleRes = R.string.routine_tpl_meditation_title,
            subtitleRes = R.string.routine_tpl_meditation_subtitle,
            defaultNoteRes = R.string.routine_tpl_meditation_note,
            iconKey = ICON_MEDITATION,
            colorHex = "#A33C7A",
            defaultTimes = listOf(LocalTime.of(21, 30))
        ),
        RoutineTemplate(
            key = "sleep",
            titleRes = R.string.routine_tpl_sleep_title,
            subtitleRes = R.string.routine_tpl_sleep_subtitle,
            defaultNoteRes = R.string.routine_tpl_sleep_note,
            iconKey = ICON_SLEEP,
            colorHex = "#3D5A66",
            defaultTimes = listOf(LocalTime.of(22, 30))
        )
    )

    fun templateFor(key: String?): RoutineTemplate? =
        key?.let { k -> templates.firstOrNull { it.key == k } }

    fun iconForKey(iconKey: String?): ImageVector =
        iconOptions.firstOrNull { it.key == iconKey }?.icon ?: Icons.Outlined.Spa

    fun iconFor(item: Medication): ImageVector =
        if (item.isRoutine) iconForKey(item.iconKey) else Icons.Outlined.Medication
}
