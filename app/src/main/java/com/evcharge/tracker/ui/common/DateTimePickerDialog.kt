package com.evcharge.tracker.ui.common

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import java.util.Calendar
import java.util.TimeZone

/**
 * Material3 [DatePicker], seçili tarihi her zaman UTC gece yarısı olarak temsil eder
 * (cihazın yerel saat dilimini değil). Bu yüzden yerel-UTC dönüşümünü burada elle
 * yapıyoruz — aksi halde örneğin Türkiye saatiyle 00:00-03:00 arası açılan bir tarih
 * seçici, aslında bir gün önceki tarihi seçili gösterebilir.
 */
private fun localMillisToUtcMidnightMillis(localMillis: Long): Long {
    val local = Calendar.getInstance().apply { timeInMillis = localMillis }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
    }.timeInMillis
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateTimePickerDialog(
    initialMillis: Long,
    onConfirm: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val calendar = Calendar.getInstance().apply { timeInMillis = initialMillis }
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = localMillisToUtcMidnightMillis(initialMillis)
    )
    val timePickerState = rememberTimePickerState(
        initialHour = calendar.get(Calendar.HOUR_OF_DAY),
        initialMinute = calendar.get(Calendar.MINUTE),
        is24Hour = true
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tarih ve saat") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                DatePicker(state = datePickerState, showModeToggle = false)
                HorizontalDivider()
                TimePicker(state = timePickerState)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val selectedUtcMillis = datePickerState.selectedDateMillis
                    ?: localMillisToUtcMidnightMillis(initialMillis)
                val utcCalendar = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                    timeInMillis = selectedUtcMillis
                }
                val resultCalendar = Calendar.getInstance().apply {
                    set(Calendar.YEAR, utcCalendar.get(Calendar.YEAR))
                    set(Calendar.MONTH, utcCalendar.get(Calendar.MONTH))
                    set(Calendar.DAY_OF_MONTH, utcCalendar.get(Calendar.DAY_OF_MONTH))
                    set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                    set(Calendar.MINUTE, timePickerState.minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                onConfirm(resultCalendar.timeInMillis)
            }) {
                Text("Tamam")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        }
    )
}
