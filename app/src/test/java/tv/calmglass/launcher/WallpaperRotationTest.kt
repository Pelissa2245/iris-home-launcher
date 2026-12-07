package tv.calmglass.launcher

import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperRotationTest {
    @Test
    fun selectionIsStableForTheSameLocalDate() {
        val date = LocalDate.of(2026, 12, 3)

        assertEquals(wallpaperIndexFor(date), wallpaperIndexFor(date))
    }

    @Test
    fun tenConsecutiveLocalDatesSelectAllPhotosAndThenRepeat() {
        val firstDate = LocalDate.of(2026, 12, 3)
        val firstCycle = (0L until 10L).map { offset -> wallpaperIndexFor(firstDate.plusDays(offset)) }

        assertEquals((0..9).toSet(), firstCycle.toSet())
        assertEquals(firstCycle.first(), wallpaperIndexFor(firstDate.plusDays(10)))
        assertNotEquals(wallpaperIndexFor(firstDate), wallpaperIndexFor(firstDate.plusDays(1)))
    }

    @Test
    fun automaticInterfaceUsesLocalSevenToNineteenBoundaries() {
        assertFalse(isLightForMode("auto", LocalTime.of(6, 59)))
        assertTrue(isLightForMode("auto", LocalTime.of(7, 0)))
        assertTrue(isLightForMode("auto", LocalTime.of(18, 59)))
        assertFalse(isLightForMode("auto", LocalTime.of(19, 0)))
    }

    @Test
    fun manualLightAndDarkOverrideTheLocalTime() {
        assertTrue(isLightForMode("light", LocalTime.of(23, 59)))
        assertTrue(isLightForMode("light", LocalTime.of(0, 0)))
        assertFalse(isLightForMode("dark", LocalTime.of(12, 0)))
        assertFalse(isLightForMode("dark", LocalTime.of(7, 0)))
    }
}
