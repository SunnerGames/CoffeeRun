package ru.coffeerun.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun PickupTimeDialog(now: Long, selected: Long?, close: () -> Unit, choose: (Long) -> Unit) {
    val zone = ZoneId.systemDefault()
    val current = Instant.ofEpochMilli(now).atZone(zone)
    val today = current.toLocalDate()
    val tomorrow = today.plusDays(1)
    val slotsByDay = remember(today, now / 60_000, zone) {
        mapOf(today to customPickupSlots(today, now, zone), tomorrow to customPickupSlots(tomorrow, now, zone))
    }
    val selectedTime = selected?.let { Instant.ofEpochMilli(it).atZone(zone) }
        ?.takeIf { it.minute in slotsByDay[it.toLocalDate()]?.get(it.hour).orEmpty() }
    val initialDay = selectedTime?.toLocalDate()
        ?: if (slotsByDay[today].orEmpty().isNotEmpty()) today else tomorrow
    val initialSlots = slotsByDay[initialDay].orEmpty()
    val initialHour = selectedTime?.hour ?: initialSlots.keys.firstOrNull() ?: customPickupHours.first
    val initialMinute = selectedTime?.minute ?: initialSlots[initialHour]?.firstOrNull() ?: 0
    var date by rememberSaveable { mutableStateOf(initialDay.toEpochDay()) }
    var hour by rememberSaveable { mutableStateOf(initialHour) }
    var minute by rememberSaveable { mutableStateOf(initialMinute) }

    fun selectDate(day: LocalDate) {
        val slots = slotsByDay[day].orEmpty()
        val firstHour = slots.keys.firstOrNull() ?: return
        date = day.toEpochDay()
        hour = firstHour
        minute = slots.getValue(hour).first()
    }

    val day = LocalDate.ofEpochDay(date)
    val hours = slotsByDay[day].orEmpty()
    val minutes = hours[hour].orEmpty()
    val timestamp = pickupTimestamp(day, hour, minute, zone)
    val available = minute in minutes && timestamp != null && isPickupTimeAvailable(timestamp, now, zone)

    AlertDialog(
        onDismissRequest = close,
        title = { Text("Другое время") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = day == today,
                        onClick = { selectDate(today) },
                        enabled = slotsByDay[today].orEmpty().isNotEmpty(),
                        label = { Text("Сегодня") }
                    )
                    FilterChip(
                        selected = day == tomorrow,
                        onClick = { selectDate(tomorrow) },
                        enabled = slotsByDay[tomorrow].orEmpty().isNotEmpty(),
                        label = { Text("Завтра") }
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimeDropdown("Часы", hour, customPickupHours, hours.keys, Modifier.weight(1f)) { picked ->
                        hour = picked
                        val validMinutes = hours.getValue(picked)
                        if (minute !in validMinutes) minute = validMinutes.first()
                    }
                    TimeDropdown("Минуты", minute, customPickupMinutes, minutes, Modifier.weight(1f)) { minute = it }
                }
                Caption(
                    if (available) "Время устройства — ${current.hour.clockText()}:${current.minute.clockText()}"
                    else "Это время недоступно. Выберите другое."
                )
            }
        },
        dismissButton = { TextButton(onClick = close) { Text("Отмена") } },
        confirmButton = {
            TextButton(
                enabled = available,
                onClick = { if (timestamp != null && isPickupTimeAvailable(timestamp)) choose(timestamp) }
            ) { Text("Выбрать время") }
        }
    )
}

@Composable
private fun TimeDropdown(
    label: String,
    value: Int,
    options: IntRange,
    enabledOptions: Collection<Int>,
    modifier: Modifier,
    select: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier) {
        Caption(label)
        Box {
            OutlinedButton(
                onClick = { expanded = true },
                enabled = enabledOptions.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "$label ${value.clockText()}" }
            ) {
                Text(value.clockText(), modifier = Modifier.weight(1f))
                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(
                expanded = expanded && enabledOptions.isNotEmpty(),
                onDismissRequest = { expanded = false },
                modifier = Modifier.heightIn(max = 240.dp)
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.clockText()) },
                        enabled = option in enabledOptions,
                        onClick = {
                            select(option)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

private fun Int.clockText() = toString().padStart(2, '0')
