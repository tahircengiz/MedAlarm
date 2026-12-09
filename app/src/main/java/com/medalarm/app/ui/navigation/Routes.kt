package com.medalarm.app.ui.navigation

/**
 * Single source of truth for navigation routes. Keeping them as constants
 * (not enum) so they compose cleanly with NavHost's string-based API.
 */
object Routes {
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val SETTINGS_SYSTEM_STATUS = "settings/system_status"
    const val SETTINGS_BACKUP = "settings/backup"
    const val MEDICATIONS = "medications"
    const val STOCK = "stock"
    const val ADD_MEDICATION = "medication/add?oneTime={oneTime}&kind={kind}&template={template}"
    const val EDIT_MEDICATION = "medication/edit/{medicationId}"
    const val MEDICATION_DETAIL = "medication/{medicationId}"
    const val HISTORY = "history"

    /** SavedStateHandle key matching the path placeholder. */
    const val MEDICATION_ID_KEY = "medicationId"

    /** Query arg: whether the add form opens in one-time (single-dose) mode. */
    const val ONE_TIME_KEY = "oneTime"

    /** Query arg: ItemKind name ("MEDICATION" or "ROUTINE"). */
    const val ITEM_KIND_KEY = "kind"

    /** Query arg: optional RoutineCatalog template key (empty = custom). */
    const val TEMPLATE_KEY = "template"

    fun addMedication(oneTime: Boolean) = "medication/add?oneTime=$oneTime&kind=MEDICATION&template="
    fun addRoutine(templateKey: String? = null) =
        "medication/add?oneTime=false&kind=ROUTINE&template=${templateKey.orEmpty()}"
    fun editMedication(id: Long) = "medication/edit/$id"
    fun medicationDetail(id: Long) = "medication/$id"
}
