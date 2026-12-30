package io.github.wilsonbia7.muhur.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.wilsonbia7.muhur.R

@Composable
fun LockScreen(packageName: String, label: String, onUnlock: () -> Unit) {
    val palette = LocalPalette.current
    Column(
        Modifier.fillMaxSize().background(palette.background).safeDrawingPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Column(
                Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 96.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box {
                    AppIcon(packageName, 88.dp)
                    if (packageName != LocalContext.current.packageName) {
                        Box(
                            Modifier.align(Alignment.BottomEnd).offset(10.dp, 10.dp).size(38.dp)
                                .background(palette.background, CircleShape).padding(3.dp).background(palette.accent, CircleShape),
                            Alignment.Center,
                        ) { Icon(R.drawable.ic_lock, null, palette.onAccent, 17.dp) }
                    }
                }
                Title(stringResource(R.string.app_locked, label), Modifier.padding(top = 28.dp))
                Lead(stringResource(R.string.confirm), Modifier.padding(top = 6.dp))
            }
        }
        PrimaryButton(
            stringResource(R.string.unlock),
            Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 24.dp).widthIn(max = 420.dp).fillMaxWidth(),
            onUnlock,
        )
    }
}
