package ru.coffeerun.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class PickupScheduleTest {
    private val zone = ZoneId.of("Europe/Moscow")
    private val day = LocalDate.of(2026, 12, 3)

    @Test
    fun todayRequiresAFutureTimeThroughClosing() {
        val now = at(3, 20, 45)
        assertFalse(isPickupTimeAvailable(at(3, 20, 44), now, zone))
        assertFalse(isPickupTimeAvailable(now, now, zone))
        assertTrue(isPickupTimeAvailable(at(3, 21, 0), now, zone))
        assertFalse(isPickupTimeAvailable(at(3, 21, 1), now, zone))
    }

    @Test
    fun quickPickupCannotBeScheduledBeforeOpeningToday() {
        val night = at(3, 3, 39)
        assertFalse(isPickupTimeAvailable(night + 15 * 60_000L, night, zone))
        assertFalse(isPickupTimeAvailable(night + 30 * 60_000L, night, zone))
        val beforeOpening = at(3, 6, 44)
        assertFalse(isPickupTimeAvailable(beforeOpening + 15 * 60_000L, beforeOpening, zone))
        assertTrue(isPickupTimeAvailable(at(3, 7, 0), beforeOpening, zone))
        assertTrue(isPickupTimeAvailable(beforeOpening + 30 * 60_000L, beforeOpening, zone))
    }

    @Test
    fun tomorrowHasOpeningAndClosingAndLaterDaysAreUnavailable() {
        val now = at(3, 23, 50)
        assertFalse(isPickupTimeAvailable(now + 15 * 60_000L, now, zone))
        assertFalse(isPickupTimeAvailable(at(4, 6, 59), now, zone))
        assertTrue(isPickupTimeAvailable(at(4, 7, 0), now, zone))
        assertTrue(isPickupTimeAvailable(at(4, 21, 0), now, zone))
        assertFalse(isPickupTimeAvailable(at(4, 21, 1), now, zone))
        assertFalse(isPickupTimeAvailable(at(5, 7, 0), now, zone))
    }

    @Test
    fun parsesClockFieldsInTheDeviceTimeZone() {
        assertNull(pickupTimestamp(day, 24, 0, zone))
        assertNull(pickupTimestamp(day, 21, 60, zone))
        assertNull(pickupTimestamp(day, null, 0, zone))
        assertEquals(at(3, 12, 34), pickupTimestamp(day, 12, 34, zone))
    }

    @Test
    fun dropdownListsOnlyAllowFutureMinutesWithinHoursSevenThroughTwenty() {
        val now = at(3, 19, 58) + 10_000
        val today = customPickupSlots(day, now, zone)
        assertEquals(setOf(19, 20), today.keys)
        assertEquals(listOf(59), today[19])
        assertEquals((0..59).toList(), today[20])
        assertTrue(customPickupSlots(day, at(3, 20, 59), zone).isEmpty())
        val tomorrow = customPickupSlots(day.plusDays(1), now, zone)
        assertEquals((7..20).toSet(), tomorrow.keys)
        assertEquals((0..59).toList(), tomorrow[7])
    }

    private fun at(day: Int, hour: Int, minute: Int): Long =
        LocalDateTime.of(2026, 12, day, hour, minute).atZone(zone).toInstant().toEpochMilli()
}
