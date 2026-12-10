package com.medalarm.app.notification

import com.google.common.truth.Truth.assertThat
import com.medalarm.app.domain.model.ItemKind
import com.medalarm.app.ui.common.RoutineCatalog
import org.junit.jupiter.api.Test

class NotificationChannelsTest {

    @Test
    fun `medications always route to medication alarm channel`() {
        assertThat(NotificationChannels.channelIdFor(ItemKind.MEDICATION, null))
            .isEqualTo(NotificationChannels.ID_MEDICATION_ALARM)
        assertThat(NotificationChannels.channelIdFor(ItemKind.MEDICATION, RoutineCatalog.ICON_WATER))
            .isEqualTo(NotificationChannels.ID_MEDICATION_ALARM)
    }

    @Test
    fun `water routine routes to water channel`() {
        assertThat(NotificationChannels.channelIdFor(ItemKind.ROUTINE, RoutineCatalog.ICON_WATER))
            .isEqualTo(NotificationChannels.ID_ROUTINE_WATER)
    }

    @Test
    fun `exercise, walk, and stretch routines route to exercise channel`() {
        assertThat(NotificationChannels.channelIdFor(ItemKind.ROUTINE, RoutineCatalog.ICON_EXERCISE))
            .isEqualTo(NotificationChannels.ID_ROUTINE_EXERCISE)
        assertThat(NotificationChannels.channelIdFor(ItemKind.ROUTINE, RoutineCatalog.ICON_WALK))
            .isEqualTo(NotificationChannels.ID_ROUTINE_EXERCISE)
        assertThat(NotificationChannels.channelIdFor(ItemKind.ROUTINE, RoutineCatalog.ICON_STRETCH))
            .isEqualTo(NotificationChannels.ID_ROUTINE_EXERCISE)
    }

    @Test
    fun `other routines fall back to general routine channel`() {
        assertThat(NotificationChannels.channelIdFor(ItemKind.ROUTINE, RoutineCatalog.ICON_MEDITATION))
            .isEqualTo(NotificationChannels.ID_ROUTINE_REMINDER)
        assertThat(NotificationChannels.channelIdFor(ItemKind.ROUTINE, RoutineCatalog.ICON_SLEEP))
            .isEqualTo(NotificationChannels.ID_ROUTINE_REMINDER)
        assertThat(NotificationChannels.channelIdFor(ItemKind.ROUTINE, null))
            .isEqualTo(NotificationChannels.ID_ROUTINE_REMINDER)
    }
}
