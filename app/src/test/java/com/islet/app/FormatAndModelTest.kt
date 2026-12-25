package com.islet.app

import com.islet.app.data.PetType
import com.islet.app.data.ThemeMode
import com.islet.app.util.FormatUtils
import org.junit.Assert.assertEquals
import org.junit.Test

class FormatAndModelTest {

    @Test
    fun formatDurationFormatsMinutesAndHours() {
        assertEquals("00:05", FormatUtils.formatDuration(4_200L))
        assertEquals("02:00", FormatUtils.formatDuration(120_000L))
        assertEquals("1:01:00", FormatUtils.formatDuration(3_660_000L))
    }

    @Test
    fun formatStopwatchIncludesTenthsUnderOneHour() {
        assertEquals("00:04.5", FormatUtils.formatStopwatch(4_500L))
        assertEquals("01:02.3", FormatUtils.formatStopwatch(62_300L))
        assertEquals("1:00:00", FormatUtils.formatStopwatch(3_600_000L))
    }

    @Test
    fun enumLookupFallsBackGracefully() {
        assertEquals(ThemeMode.MINIMAL, ThemeMode.fromId("minimal"))
        assertEquals(ThemeMode.NORMAL, ThemeMode.fromId("unknown"))
        assertEquals(PetType.CAPYBARA, PetType.fromId("capybara"))
        assertEquals(PetType.FOX, PetType.fromId("fox"))
        assertEquals(PetType.PENGUIN, PetType.fromId("penguin"))
        assertEquals(PetType.BUNNY, PetType.fromId("bunny"))
        assertEquals(PetType.PANDA, PetType.fromId("panda"))
        assertEquals(PetType.FROG, PetType.fromId("frog"))
        assertEquals(PetType.SHIBA, PetType.fromId("shiba"))
        assertEquals(PetType.CAT, PetType.fromId("invalid"))
        assertEquals(8, PetType.entries.size)
    }
}
