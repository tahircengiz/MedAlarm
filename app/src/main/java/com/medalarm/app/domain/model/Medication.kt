package com.medalarm.app.domain.model

import java.time.Instant
import java.time.LocalDate

/**
 * A medication the user wants to be reminded about.
 *
 * Pure Kotlin — no Room/Android dependencies. Mapped from [MedicationEntity]
 * by the data layer.
 */
data class Medication(
    val id: Long = 0,
    val name: String,
    val itemKind: ItemKind = ItemKind.MEDICATION,
    val unit: MedicationUnit,
    /** Amount per single dose, in [unit]s. E.g. 1.0 tablet, 5.0 ml. */
    val dosageAmount: Float,
    val notes: String? = null,
    /** Hex string `#RRGGBB`, used as accent for the medication card. Null = default. */
    val colorHex: String? = null,
    /** Key into a fixed icon set bundled with the app. Null = default pill icon. */
    val iconKey: String? = null,
    /** Absolute path of the box photo in app-internal storage. Null = no photo.
     *  The file may be missing after a backup restore on another device — UI must
     *  fall back to the letter/icon avatar. */
    val photoPath: String? = null,

    /** Treatment start date (inclusive). */
    val startDate: LocalDate,
    /** Treatment end date (inclusive). Null = open-ended (chronic medication). */
    val endDate: LocalDate? = null,

    /** Current stock in [unit]s. Null = stock tracking disabled for this medication. */
    val stockAmount: Float? = null,
    /** Notify when [stockAmount] falls to or below this value. Null = no notifications. */
    val stockThreshold: Float? = null,
    /** True once the low-stock notification has been posted, to avoid nagging. Reset
     *  when [stockAmount] is raised above [stockThreshold] (e.g. user refills). */
    val lowStockNotified: Boolean = false,

    /** Soft-delete + pause. Inactive medications keep their history but no new
     *  doses are scheduled. */
    val isActive: Boolean = true,

    /** Optional daily numeric goal for routines (e.g. 8 glasses of water). Null = off. */
    val dailyGoalTarget: Int? = null,
    /** Optional unit label for [dailyGoalTarget] (e.g. "bardak", "dk", "kez"). */
    val dailyGoalUnit: String? = null,
    /** Optional notification sound override ("pill", "water", "exercise", "default", "silent"). Null = automatic. */
    val soundKey: String? = null,
    /** Optional inclusive date through which reminders are temporarily paused (vacation / break). */
    val pausedUntil: LocalDate? = null,

    /** True for PRN ("as-needed") medications that have no fixed alarm schedule. */
    val isAsNeeded: Boolean = false,
    /** Optional minimum hours between doses for PRN safety guidance (e.g. 6h for paracetamol). */
    val minIntervalHours: Int? = null,

    /** Optional temporary dosage override (e.g. half tablet for X days). */
    val tempDosageAmount: Float? = null,
    /** Inclusive date through which [tempDosageAmount] applies; reverts to [dosageAmount] next day. */
    val tempDosageUntil: LocalDate? = null,

    /** Optional paired medication ID that must be spaced apart from this medication. */
    val spacingMedicationId: Long? = null,
    /** Minimum separation in hours between this medication and [spacingMedicationId]. */
    val spacingHours: Int? = null,

    val createdAt: Instant,
    val updatedAt: Instant
) {
    val isRoutine: Boolean get() = itemKind == ItemKind.ROUTINE
    val isMedication: Boolean get() = itemKind == ItemKind.MEDICATION
    val hasDailyGoal: Boolean get() = isRoutine && (dailyGoalTarget ?: 0) > 0

    fun isTemporarilyPausedOn(date: LocalDate = LocalDate.now()): Boolean =
        pausedUntil != null && !date.isAfter(pausedUntil)

    fun hasActiveTempDosageOn(date: LocalDate = LocalDate.now()): Boolean =
        tempDosageAmount != null && tempDosageUntil != null && !date.isAfter(tempDosageUntil)

    fun effectiveDosageOn(date: LocalDate = LocalDate.now()): Float =
        if (hasActiveTempDosageOn(date)) tempDosageAmount!! else dosageAmount
}
