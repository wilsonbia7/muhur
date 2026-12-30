package io.github.wilsonbia7.muhur.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import io.github.wilsonbia7.muhur.R
import io.github.wilsonbia7.muhur.core.RelockDelay
import io.github.wilsonbia7.muhur.data.LockSettings

@Composable
fun SettingsScreen(
    settings: LockSettings,
    newAttempts: Int,
    canKeepRunning: Boolean,
    version: String,
    onRelock: () -> Unit,
    onSchedule: () -> Unit,
    onAttempts: () -> Unit,
    onAskForNewApps: (Boolean) -> Unit,
    onBattery: () -> Unit,
    onSource: () -> Unit,
    onBack: () -> Unit,
) = SubPage(stringResource(R.string.settings), onBack) {
    val palette = LocalPalette.current
    // With large text a value no longer fits beside its name and goes below it.
    val largeText = LocalDensity.current.fontScale > 1.3f
    val delay = stringResource(settings.relockDelay.label)
    val hours = if (settings.schedule.on) hoursText(settings.schedule) else stringResource(R.string.always)
    val unseen = pluralStringResource(R.plurals.new_count, newAttempts, newAttempts)
    PageBody {
        SectionLabel(stringResource(R.string.app_lock))
        CardRow(
            stringResource(R.string.relock),
            subtitle = delay.takeIf { largeText },
            last = false,
            action = Modifier.clickable(role = Role.Button, onClick = onRelock),
            leading = { Tile(R.drawable.ic_timer, TileColor.Blue) },
            trailing = { ValueAndArrow(if (largeText) "" else delay) },
        )
        CardRow(
            stringResource(R.string.hours),
            subtitle = hours.takeIf { largeText },
            first = false,
            last = false,
            action = Modifier.clickable(role = Role.Button, onClick = onSchedule),
            leading = { Tile(R.drawable.ic_clock, TileColor.Indigo) },
            trailing = { ValueAndArrow(if (largeText) "" else hours) },
        )
        CardRow(
            stringResource(R.string.ask_new),
            subtitle = stringResource(R.string.ask_new_text),
            first = false,
            action = Modifier.toggleable(settings.askForNewApps, role = Role.Switch, onValueChange = onAskForNewApps),
            leading = { Tile(R.drawable.ic_bell, TileColor.Orange) },
            trailing = { SwitchMark(settings.askForNewApps) },
        )
        SectionLabel(stringResource(R.string.protection))
        CardRow(
            stringResource(R.string.attempts),
            subtitle = unseen.takeIf { largeText && newAttempts > 0 },
            last = false,
            action = Modifier.clickable(role = Role.Button, onClick = onAttempts),
            leading = { Tile(R.drawable.ic_history, TileColor.Red) },
            trailing = { ValueAndArrow(if (largeText || newAttempts == 0) "" else unseen, palette.accent) },
        )
        CardRow(
            stringResource(R.string.battery),
            subtitle = stringResource(if (canKeepRunning) R.string.battery_ok else R.string.battery_text),
            first = false,
            action = Modifier.clickable(role = Role.Button, onClick = onBattery),
            leading = { Tile(R.drawable.ic_battery, TileColor.Green) },
            trailing = { ValueAndArrow() },
        )
        SectionLabel(stringResource(R.string.about))
        CardRow(
            stringResource(R.string.privacy),
            subtitle = stringResource(R.string.privacy_text),
            last = false,
            leading = { Tile(R.drawable.ic_wifi_off, TileColor.Gray) },
        )
        CardRow(
            stringResource(R.string.source),
            subtitle = "GPL-3.0",
            first = false,
            last = false,
            action = Modifier.clickable(role = Role.Button, onClick = onSource),
            leading = { Tile(R.drawable.ic_code, TileColor.Gray) },
            trailing = { ValueAndArrow() },
        )
        CardRow(
            stringResource(R.string.version),
            subtitle = version,
            first = false,
            leading = { Tile(R.drawable.ic_info, TileColor.Gray) },
        )
    }
}

@Composable
fun RelockScreen(chosen: RelockDelay, onDelay: (RelockDelay) -> Unit, onBack: () -> Unit) =
    SubPage(stringResource(R.string.relock), onBack) {
        PageBody {
            Column(Modifier.selectableGroup()) {
                RelockDelay.entries.forEachIndexed { index, delay ->
                    CardRow(
                        stringResource(delay.label),
                        first = index == 0,
                        last = index == RelockDelay.entries.lastIndex,
                        action = Modifier.selectable(delay == chosen, role = Role.RadioButton) { onDelay(delay) },
                        leading = { RadioMark(delay == chosen) },
                    )
                }
            }
            Note(stringResource(R.string.relock_note))
        }
    }

private val RelockDelay.label: Int
    get() = when (this) {
        RelockDelay.IMMEDIATE -> R.string.relock_now
        RelockDelay.SECONDS_30 -> R.string.relock_30s
        RelockDelay.MINUTE_1 -> R.string.relock_1m
        RelockDelay.MINUTES_5 -> R.string.relock_5m
        RelockDelay.SCREEN_OFF -> R.string.relock_screen
    }
