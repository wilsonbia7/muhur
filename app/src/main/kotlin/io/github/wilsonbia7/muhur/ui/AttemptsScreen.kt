package io.github.wilsonbia7.muhur.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.wilsonbia7.muhur.R
import io.github.wilsonbia7.muhur.core.Attempt
import io.github.wilsonbia7.muhur.data.InstalledApps
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun AttemptsScreen(attempts: List<Attempt>, onClear: () -> Unit, onBack: () -> Unit) =
    SubPage(stringResource(R.string.attempts), onBack) {
        if (attempts.isEmpty()) {
            PageBody {
                CardRow(stringResource(R.string.no_attempts), leading = { Tile(R.drawable.ic_check, TileColor.Green) })
                Note(stringResource(R.string.attempts_note))
            }
            return@SubPage
        }
        val byDay = remember(attempts) { attempts.groupBy { it.moment().toLocalDate() } }
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(
                start = 12.dp,
                end = 12.dp,
                bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
            ),
        ) {
            byDay.forEach { (day, list) ->
                item { SectionLabel(dayText(day)) }
                itemsIndexed(list) { index, attempt -> AttemptRow(attempt, index == 0, index == list.lastIndex) }
            }
            item {
                Note(stringResource(R.string.attempts_note))
                CardRow(
                    stringResource(R.string.clear),
                    Modifier.padding(top = 18.dp).fillMaxWidth(),
                    action = Modifier.clickable(role = Role.Button, onClick = onClear),
                )
            }
        }
    }

@Composable
private fun AttemptRow(attempt: Attempt, first: Boolean, last: Boolean) {
    val context = LocalContext.current
    val misses = pluralStringResource(R.plurals.misses, attempt.misses, attempt.misses)
    val time = attempt.moment().toLocalTime().run { hour * 60 + minute }
    CardRow(
        remember(attempt.app) { InstalledApps.label(context, attempt.app) },
        subtitle = when {
            attempt.misses == 0 -> stringResource(R.string.left_closed)
            attempt.opened -> stringResource(R.string.misses_opened, misses)
            else -> stringResource(R.string.misses_closed, misses)
        },
        first = first,
        last = last,
        leading = { AppIcon(attempt.app, 40.dp) },
        trailing = { Label(timeText(time), size = 14.sp, weight = FontWeight.Normal, color = LocalPalette.current.muted) },
    )
}

@Composable
private fun dayText(day: LocalDate): String {
    val today = LocalDate.now()
    return when (day) {
        today -> stringResource(R.string.today)
        today.minusDays(1) -> stringResource(R.string.yesterday)
        else -> day.format(DateTimeFormatter.ofPattern("d MMMM EEEE", LocalConfiguration.current.locales[0]))
    }
}

private fun Attempt.moment() = Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault())
