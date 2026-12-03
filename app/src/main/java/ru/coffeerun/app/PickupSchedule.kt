package ru.coffeerun.app

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

val pickupOptions = listOf(15, 30)
val customPickupHours = 7..20
val customPickupMinutes = 0..59
private val opening = LocalTime.of(7, 0)
private val closing = LocalTime.of(21, 0)

fun isPickupTimeAvailable(
    timestamp: Long,
    now: Long = System.currentTimeMillis(),
    zone: ZoneId = ZoneId.systemDefault()
): Boolean {
    if (timestamp <= now) return false
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val pickup = Instant.ofEpochMilli(timestamp).atZone(zone)
    val pickupDate = pickup.toLocalDate()
    return (pickupDate == today || pickupDate == today.plusDays(1)) &&
        pickup.toLocalTime() in opening..closing
}

fun pickupTimestamp(date: LocalDate, hour: Int?, minute: Int?, zone: ZoneId): Long? {
    if (hour == null || hour !in 0..23 || minute == null || minute !in 0..59) return null
    val local = date.atTime(hour, minute)
    val offsets = zone.rules.getValidOffsets(local)
    return offsets.firstOrNull()?.let { local.toInstant(it).toEpochMilli() }
}

fun customPickupSlots(date: LocalDate, now: Long, zone: ZoneId): Map<Int, List<Int>> =
    customPickupHours.associateWith { hour ->
        customPickupMinutes.filter { minute ->
            pickupTimestamp(date, hour, minute, zone)?.let { isPickupTimeAvailable(it, now, zone) } == true
        }
    }.filterValues { it.isNotEmpty() }
