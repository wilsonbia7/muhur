package io.github.wilsonbia7.muhur.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.wilsonbia7.muhur.R

@Composable
fun SetupScreen(
    hasScreenLock: Boolean,
    canSeeApps: Boolean,
    canDrawOver: Boolean,
    /** Shown once the user came back from a permission page without turning it on. */
    showHelp: Boolean,
    onScreenLock: () -> Unit,
    onUsageAccess: () -> Unit,
    onDrawOver: () -> Unit,
    onAppInfo: () -> Unit,
) {
    val palette = LocalPalette.current
    val steps = listOf(hasScreenLock, canSeeApps, canDrawOver)
    val current = steps.indexOf(false)
    Column(
        Modifier.fillMaxSize().background(palette.background).safeDrawingPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(48.dp))
            Icon(R.drawable.ic_seal, null, palette.accent, 84.dp)
            Title(stringResource(R.string.setup_title), Modifier.padding(top = 20.dp))
            Lead(stringResource(R.string.setup_text), Modifier.padding(top = 6.dp, bottom = 34.dp))
            StepTexts.forEachIndexed { index, (title, text) ->
                CardRow(
                    stringResource(title),
                    subtitle = stringResource(text),
                    first = index == 0,
                    last = index == StepTexts.lastIndex,
                    leading = { StepMark(index + 1, done = steps[index], active = index == current) },
                )
            }
            if (showHelp) {
                Spacer(Modifier.height(14.dp))
                CardRow(stringResource(R.string.blocked_title), subtitle = stringResource(R.string.blocked_text), last = false)
                CardRow(
                    stringResource(R.string.app_info),
                    first = false,
                    action = Modifier.clickable(role = Role.Button, onClick = onAppInfo),
                )
            }
            Row(Modifier.fillMaxWidth().padding(18.dp), Arrangement.spacedBy(12.dp)) {
                Icon(R.drawable.ic_wifi_off, null, palette.muted, 19.dp)
                Label(stringResource(R.string.no_internet), size = 13.5.sp, weight = FontWeight.Normal, color = palette.muted)
            }
        }
        PrimaryButton(
            stringResource(if (hasScreenLock) R.string.allow else R.string.set_screen_lock),
            Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 24.dp).widthIn(max = 420.dp).fillMaxWidth(),
            when (current) {
                0 -> onScreenLock
                1 -> onUsageAccess
                else -> onDrawOver
            },
        )
    }
}

private val StepTexts = listOf(
    R.string.step_screen_lock to R.string.step_screen_lock_text,
    R.string.step_usage to R.string.step_usage_text,
    R.string.step_draw to R.string.step_draw_text,
)

@Composable
private fun StepMark(number: Int, done: Boolean, active: Boolean) {
    val palette = LocalPalette.current
    val fill = if (done) palette.success else if (active) palette.accent else palette.line
    Box(Modifier.size(32.dp).background(fill, CircleShape), Alignment.Center) {
        if (done) {
            Icon(R.drawable.ic_check, null, palette.onAccent, 18.dp)
        } else {
            Label("$number", size = 15.sp, weight = FontWeight.SemiBold, color = if (active) palette.onAccent else palette.muted)
        }
    }
}
