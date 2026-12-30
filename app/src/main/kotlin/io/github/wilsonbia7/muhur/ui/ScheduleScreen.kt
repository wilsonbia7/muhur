package io.github.wilsonbia7.muhur.ui

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.wilsonbia7.muhur.R
import io.github.wilsonbia7.muhur.core.Schedule
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

@Composable
fun ScheduleScreen(
    schedule: Schedule,
    onChange: (Schedule) -> Unit,
    /** Opens the phone's own clock dialog at a time and reports the chosen one, in minutes since midnight. */
    onPickTime: (minutes: Int, onPicked: (Int) -> Unit) -> Unit,
    onBack: () -> Unit,
) = SubPage(stringResource(R.string.hours), onBack) {
    PageBody {
        CardRow(
            stringResource(R.string.hours_on),
            action = Modifier.toggleable(schedule.on, role = Role.Switch) { onChange(schedule.copy(on = it)) },
            trailing = { SwitchMark(schedule.on) },
        )
        if (!schedule.on) {
            Note(stringResource(R.string.hours_off_note))
            return@PageBody
        }
        SectionLabel(stringResource(R.string.days))
        Days(schedule.days) { onChange(schedule.copy(days = it)) }
        SectionLabel(stringResource(R.string.time))
        CardRow(
            stringResource(R.string.start),
            last = false,
            action = Modifier.clickable(role = Role.Button) { onPickTime(schedule.start) { onChange(schedule.copy(start = it)) } },
            trailing = { ValueAndArrow(timeText(schedule.start), LocalPalette.current.accent) },
        )
        CardRow(
            stringResource(R.string.end),
            subtitle = if (schedule.endsNextDay) stringResource(R.string.next_day) else null,
            first = false,
            action = Modifier.clickable(role = Role.Button) { onPickTime(schedule.end) { onChange(schedule.copy(end = it)) } },
            trailing = { ValueAndArrow(timeText(schedule.end), LocalPalette.current.accent) },
        )
        Note(stringResource(R.string.hours_note))
    }
}

@Composable
private fun Days(chosen: Set<DayOfWeek>, onChange: (Set<DayOfWeek>) -> Unit) {
    val palette = LocalPalette.current
    val locale = LocalConfiguration.current.locales[0]
    // A language chosen without a country says nothing about the week; most of the world begins it on Monday.
    val first = if (locale.country.isEmpty()) DayOfWeek.MONDAY else WeekFields.of(locale).firstDayOfWeek
    Row(
        Modifier.fillMaxWidth().background(palette.card, RoundedCornerShape(26.dp)).padding(horizontal = 12.dp, vertical = 14.dp),
        Arrangement.SpaceBetween,
    ) {
        repeat(7) { offset ->
            val day = first.plus(offset.toLong())
            val on = day in chosen
            val name = day.getDisplayName(TextStyle.FULL_STANDALONE, locale)
            Box(
                // At least one day stays chosen; to lock on none, the switch above is there.
                Modifier.weight(1f).padding(horizontal = 2.dp).widthIn(max = 48.dp).aspectRatio(1f).clip(CircleShape)
                    .background(if (on) palette.accent else palette.line)
                    .toggleable(on, role = Role.Checkbox) { onChange(if (!on) chosen + day else if (chosen.size > 1) chosen - day else chosen) }
                    .semantics { contentDescription = name },
                Alignment.Center,
            ) {
                Label(
                    day.shortName(locale),
                    Modifier.clearAndSetSemantics {},
                    // The circles cannot grow with the text, so it stays within them.
                    (13f * minOf(1f, 1.15f / LocalDensity.current.fontScale)).sp,
                    FontWeight.SemiBold,
                    if (on) palette.onAccent else palette.muted,
                )
            }
        }
    }
}

private fun DayOfWeek.shortName(locale: Locale): String =
    getDisplayName(TextStyle.SHORT_STANDALONE, locale).trimEnd('.').take(3)

@Composable
fun timeText(minutes: Int): String {
    val pattern = if (DateFormat.is24HourFormat(LocalContext.current)) "HH:mm" else "h:mm a"
    return LocalTime.of(minutes / 60, minutes % 60).format(DateTimeFormatter.ofPattern(pattern, LocalConfiguration.current.locales[0]))
}

@Composable
fun hoursText(schedule: Schedule): String =
    if (schedule.start == schedule.end) stringResource(R.string.all_day) else "${timeText(schedule.start)}–${timeText(schedule.end)}"
