package io.github.wilsonbia7.muhur.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.wilsonbia7.muhur.R
import io.github.wilsonbia7.muhur.core.SystemApps
import io.github.wilsonbia7.muhur.data.InstalledApp
import io.github.wilsonbia7.muhur.data.LockSettings

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    /** Null while the list is being read. */
    apps: List<InstalledApp>?,
    settings: LockSettings,
    /** False while the chosen hours leave the apps open. */
    inHours: Boolean,
    newAttempts: Int,
    canKeepRunning: Boolean,
    onEnabled: (Boolean) -> Unit,
    onAttempts: () -> Unit,
    onKeepRunning: () -> Unit,
    onLock: (app: String, locked: Boolean) -> Unit,
    onSettings: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf<String?>(null) }
    // Rows keep their place while being switched; they are sorted again the next time the page opens.
    val lockedAtOpen = remember(apps == null) { settings.lockedApps }
    val (locked, others) = remember(apps, lockedAtOpen) {
        apps.orEmpty().sortedByDescending { it.packageName == SystemApps.SETTINGS }.partition { it.packageName in lockedAtOpen }
    }
    val lockedCount = remember(apps, settings.lockedApps) { apps.orEmpty().count { it.packageName in settings.lockedApps } }
    val row: @Composable (List<InstalledApp>, Int) -> Unit = { list, index ->
        val app = list[index]
        AppRow(app, app.packageName in settings.lockedApps, index == 0, index == list.lastIndex) { onLock(app.packageName, it) }
    }

    BackHandler(query != null) { query = null }
    Column(Modifier.fillMaxSize().background(LocalPalette.current.background).statusBarsPadding().imePadding()) {
        query?.let { text ->
            SearchBar(text, onChange = { query = it }, onClose = { query = null })
            val found = remember(apps, text) { apps.orEmpty().filter { it.label.contains(text.trim(), ignoreCase = true) } }
            AppList {
                if (found.isEmpty() && apps != null) {
                    item { Lead(stringResource(R.string.no_results), Modifier.fillMaxWidth().padding(top = 64.dp)) }
                }
                itemsIndexed(found, { _, app -> app.packageName }) { index, _ -> row(found, index) }
            }
            return@Column
        }
        AppList {
            stickyHeader(key = "tools") { Tools(onSearch = { query = "" }, onSettings) }
            item(key = "status") { if (apps != null) Status(lockedCount, settings, inHours, onEnabled) }
            if (newAttempts > 0) {
                item(key = "attempts") {
                    Notice(R.drawable.ic_history, TileColor.Red, pluralStringResource(R.plurals.new_attempts, newAttempts, newAttempts), stringResource(R.string.new_attempts_text), onAttempts)
                }
            }
            if (!canKeepRunning) {
                item(key = "battery") {
                    Notice(R.drawable.ic_battery, TileColor.Orange, stringResource(R.string.keep_running), stringResource(R.string.keep_running_text), onKeepRunning)
                }
            }
            if (locked.isNotEmpty()) {
                item(key = "locked") { SectionLabel(stringResource(R.string.locked)) }
                itemsIndexed(locked, { _, app -> app.packageName }) { index, _ -> row(locked, index) }
            }
            if (others.isNotEmpty()) {
                item(key = "others") { SectionLabel(stringResource(R.string.other_apps)) }
                itemsIndexed(others, { _, app -> app.packageName }) { index, _ -> row(others, index) }
            }
        }
    }
}

@Composable
private fun AppList(content: LazyListScope.() -> Unit) = Box(Modifier.fillMaxSize()) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 12.dp,
            end = 12.dp,
            bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
        ),
        content = content,
    )
    // Keeps the three navigation buttons readable over the list. Has no height with gesture navigation.
    Spacer(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth()
            .windowInsetsBottomHeight(WindowInsets.tappableElement)
            .background(LocalPalette.current.background.copy(alpha = 0.92f)),
    )
}

/** What the lock is doing right now, with the main switch. */
@Composable
private fun Status(count: Int, settings: LockSettings, inHours: Boolean, onEnabled: (Boolean) -> Unit) {
    val palette = LocalPalette.current
    val active = settings.enabled && inHours && count > 0
    val fill by animateColorAsState(if (active) palette.hero else palette.card, label = "status")
    val text by animateColorAsState(if (active) palette.onAccent else palette.text, label = "statusText")
    val hours = hoursText(settings.schedule)
    val counted = pluralStringResource(R.plurals.locked_count, count, count)
    Row(
        Modifier.padding(top = 6.dp).fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(fill)
            .toggleable(settings.enabled, role = Role.Switch, onValueChange = onEnabled)
            .padding(horizontal = 18.dp, vertical = 20.dp),
        Arrangement.spacedBy(14.dp),
        Alignment.CenterVertically,
    ) {
        Icon(R.drawable.ic_seal, null, if (active) palette.onAccent else if (settings.enabled) palette.accent else palette.track, 46.dp)
        Column(Modifier.weight(1f)) {
            Label(
                stringResource(
                    when {
                        !settings.enabled -> R.string.protection_off
                        count > 0 && !inHours -> R.string.out_of_hours
                        else -> R.string.protection_on
                    },
                ),
                size = 20.sp,
                weight = FontWeight.Bold,
                color = text,
            )
            Label(
                when {
                    !settings.enabled -> stringResource(R.string.protection_off_text)
                    count == 0 -> stringResource(R.string.none_locked)
                    !inHours -> stringResource(R.string.locks_between, hours)
                    settings.schedule.on -> "$counted\n$hours"
                    else -> counted
                },
                Modifier.padding(top = 2.dp),
                14.sp,
                FontWeight.Normal,
                if (active) palette.onAccent else palette.muted,
            )
        }
        SwitchMark(settings.enabled, trackOn = if (active) palette.onAccent else palette.accent, thumbOn = if (active) palette.hero else palette.onAccent)
    }
}

@Composable
private fun Notice(icon: Int, color: Color, title: String, text: String, onClick: () -> Unit) = CardRow(
    title,
    Modifier.padding(top = 10.dp),
    subtitle = text,
    action = Modifier.clickable(role = Role.Button, onClick = onClick),
    leading = { Tile(icon, color) },
    trailing = { ValueAndArrow() },
)

@Composable
private fun Tools(onSearch: () -> Unit, onSettings: () -> Unit) = Row(
    Modifier.fillMaxWidth().background(LocalPalette.current.background).padding(start = 12.dp, top = 14.dp, bottom = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    PageTitle(stringResource(R.string.app_name), Modifier.weight(1f))
    IconButton(R.drawable.ic_search, stringResource(R.string.search), onSearch)
    IconButton(R.drawable.ic_settings, stringResource(R.string.settings), onSettings)
}

@Composable
private fun SearchBar(text: String, onChange: (String) -> Unit, onClose: () -> Unit) {
    val palette = LocalPalette.current
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Row(
        Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 12.dp)
            .background(palette.card, RoundedCornerShape(26.dp)).padding(start = 18.dp, end = 4.dp),
        Arrangement.spacedBy(12.dp),
        Alignment.CenterVertically,
    ) {
        Icon(R.drawable.ic_search, null, palette.muted, 20.dp)
        BasicTextField(
            text,
            onChange,
            Modifier.weight(1f).focusRequester(focus),
            textStyle = TextStyle(palette.text, 17.sp),
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Text, imeAction = ImeAction.Search),
            singleLine = true,
            cursorBrush = SolidColor(palette.accent),
            decorationBox = { field ->
                Box(Modifier.padding(vertical = 14.dp)) {
                    if (text.isEmpty()) Label(stringResource(R.string.search_apps), size = 17.sp, weight = FontWeight.Normal, color = palette.muted)
                    field()
                }
            },
        )
        IconButton(R.drawable.ic_close, stringResource(R.string.close), onClose)
    }
}

@Composable
private fun AppRow(app: InstalledApp, locked: Boolean, first: Boolean, last: Boolean, onChange: (Boolean) -> Unit) = CardRow(
    app.label,
    subtitle = if (app.packageName == SystemApps.SETTINGS) stringResource(R.string.settings_hint) else null,
    first = first,
    last = last,
    action = Modifier.toggleable(locked, role = Role.Switch, onValueChange = onChange),
    leading = { AppIcon(app.packageName, 44.dp) },
    trailing = { SwitchMark(locked) },
)
