package com.medalarm.app.ui.common

import com.google.common.truth.Truth.assertThat
import com.medalarm.app.data.backup.MedicationDto
import com.medalarm.app.domain.model.ItemKind
import com.medalarm.app.domain.model.Schedule
import com.medalarm.app.domain.model.ScheduleType
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test

class RoutineCatalogTest {

    private val lenientJson = Json { ignoreUnknownKeys = true }

    @Test
    fun `item filter matches expected kinds`() {
        assertThat(ItemFilter.ALL.matches(ItemKind.MEDICATION)).isTrue()
        assertThat(ItemFilter.ALL.matches(ItemKind.ROUTINE)).isTrue()

        assertThat(ItemFilter.MEDICATIONS.matches(ItemKind.MEDICATION)).isTrue()
        assertThat(ItemFilter.MEDICATIONS.matches(ItemKind.ROUTINE)).isFalse()

        assertThat(ItemFilter.ROUTINES.matches(ItemKind.MEDICATION)).isFalse()
        assertThat(ItemFilter.ROUTINES.matches(ItemKind.ROUTINE)).isTrue()
    }

    @Test
    fun `every routine template has unique key, valid schedule config, and valid icon`() {
        val keys = RoutineCatalog.templates.map { it.key }
        assertThat(keys).containsNoDuplicates()
        val validIconKeys = RoutineCatalog.iconOptions.map { it.key }.toSet()
        RoutineCatalog.templates.forEach { tpl ->
            assertThat(validIconKeys).contains(tpl.iconKey)
            assertThat(RoutineCatalog.templateFor(tpl.key)).isEqualTo(tpl)
            if (tpl.scheduleType == ScheduleType.INTERVAL_HOURS) {
                assertThat(tpl.intervalHours).isGreaterThan(0)
                assertThat(tpl.intervalStartTime).isNotNull()
                val preview = Schedule.boundedIntervalTimes(
                    tpl.intervalHours!!,
                    tpl.intervalStartTime!!,
                    tpl.intervalEndTime
                )
                assertThat(preview).isNotEmpty()
                assertThat(preview).isInOrder()
            } else {
                assertThat(tpl.defaultTimes).isNotEmpty()
                assertThat(tpl.defaultTimes).isInOrder()
            }
        }
        assertThat(RoutineCatalog.templateFor(null)).isNull()
        assertThat(RoutineCatalog.templateFor("unknown")).isNull()
    }

    @Test
    fun `legacy backup json without itemKind decodes as MEDICATION`() {
        val legacyJson = """
            {
              "id": 1,
              "name": "Aspirin",
              "unit": "TABLET",
              "dosageAmount": 1.0,
              "startDate": "2025-01-10",
              "createdAt": "2025-01-10T07:00:00Z",
              "updatedAt": "2025-01-15T07:55:00Z"
            }
        """.trimIndent()
        val dto = lenientJson.decodeFromString(MedicationDto.serializer(), legacyJson)
        assertThat(dto.itemKind).isEqualTo(ItemKind.MEDICATION)
    }
}
