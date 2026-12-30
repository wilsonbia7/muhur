package io.github.wilsonbia7.muhur.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.wilsonbia7.muhur.R
import io.github.wilsonbia7.muhur.data.InstalledApps

private val Corner = 26.dp

@Composable
fun Label(
    text: String,
    modifier: Modifier = Modifier,
    size: TextUnit = 16.5.sp,
    weight: FontWeight = FontWeight.Medium,
    color: Color = LocalPalette.current.text,
    align: TextAlign = TextAlign.Start,
) = BasicText(text, modifier, TextStyle(color, size, weight, textAlign = align, lineHeight = 1.32.em))

@Composable
fun Title(text: String, modifier: Modifier = Modifier) =
    Label(text, modifier.semantics { heading() }, 26.sp, FontWeight.Bold, align = TextAlign.Center)

/** The large heading at the top left of a page. */
@Composable
fun PageTitle(text: String, modifier: Modifier = Modifier) = Label(text, modifier.semantics { heading() }, 31.sp, FontWeight.Bold)

/** A page below the first one: a way back, its name and its content. */
@Composable
fun SubPage(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxSize().background(LocalPalette.current.background).statusBarsPadding()) {
        Box(Modifier.padding(start = 6.dp, top = 6.dp)) { IconButton(R.drawable.ic_back, stringResource(R.string.back), onBack) }
        PageTitle(title, Modifier.padding(start = 24.dp, end = 24.dp, top = 6.dp, bottom = 12.dp))
        content()
    }

/** The scrolling part of a page whose content is short. */
@Composable
fun ColumnScope.PageBody(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp).navigationBarsPadding().padding(bottom = 24.dp),
    content = content,
)

/** A short explanation under a card. */
@Composable
fun Note(text: String) = Label(
    text,
    Modifier.padding(start = 18.dp, end = 18.dp, top = 10.dp),
    13.5.sp,
    FontWeight.Normal,
    LocalPalette.current.muted,
)

/** A white symbol on a coloured tile, to find a setting at a glance. */
@Composable
fun Tile(id: Int, color: Color) = Box(Modifier.size(34.dp).background(color, RoundedCornerShape(11.dp)), Alignment.Center) {
    Icon(id, null, Color.White, 19.dp)
}

object TileColor {
    val Blue = Color(0xFF2F74F5)
    val Indigo = Color(0xFF5B5BD6)
    val Orange = Color(0xFFC9590B)
    val Red = Color(0xFFD13B3B)
    val Green = Color(0xFF1B8553)
    val Gray = Color(0xFF6B6D76)
}

/** The current value of a setting that opens its own page. */
@Composable
fun ValueAndArrow(value: String = "", color: Color = LocalPalette.current.muted) {
    if (value.isNotEmpty()) Label(value, Modifier.widthIn(max = 150.dp), 15.sp, FontWeight.Normal, color, TextAlign.End)
    Icon(R.drawable.ic_chevron, null, LocalPalette.current.track, 18.dp)
}

@Composable
fun Lead(text: String, modifier: Modifier = Modifier) =
    Label(text, modifier, 15.sp, FontWeight.Normal, LocalPalette.current.muted, TextAlign.Center)

@Composable
fun SectionLabel(text: String) = Label(
    text,
    Modifier.padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 8.dp).semantics { heading() },
    13.5.sp,
    FontWeight.SemiBold,
    LocalPalette.current.muted,
)

@Composable
fun Icon(id: Int, description: String?, tint: Color = LocalPalette.current.text, size: Dp = 23.dp) =
    Image(painterResource(id), description, Modifier.size(size), colorFilter = ColorFilter.tint(tint))

@Composable
fun IconButton(id: Int, description: String, onClick: () -> Unit) = Box(
    Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick),
    Alignment.Center,
) { Icon(id, description) }

@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) = Box(
    modifier
        .clip(CircleShape)
        .background(LocalPalette.current.accent)
        .clickable(role = Role.Button, onClick = onClick)
        .heightIn(min = 54.dp)
        .padding(horizontal = 32.dp, vertical = 12.dp),
    Alignment.Center,
) { Label(text, size = 17.sp, weight = FontWeight.SemiBold, color = LocalPalette.current.onAccent, align = TextAlign.Center) }

/** One line of a rounded card. A card is a run of rows whose first and last ones carry the corners. */
@Composable
fun CardRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    first: Boolean = true,
    last: Boolean = true,
    /** Makes the whole row react to touch; applied inside the rounded shape. */
    action: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val palette = LocalPalette.current
    val top = if (first) Corner else 0.dp
    val bottom = if (last) Corner else 0.dp
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(top, top, bottom, bottom))
            .background(palette.card)
            .drawBehind {
                if (!first) {
                    val inset = 18.dp.toPx()
                    drawLine(palette.line, Offset(inset, 0f), Offset(size.width - inset, 0f), 1.dp.toPx())
                }
            }
            .then(action)
            .heightIn(min = 60.dp)
            .padding(start = 18.dp, end = 18.dp, top = if (first) 12.dp else 9.dp, bottom = if (last) 12.dp else 9.dp),
        Arrangement.spacedBy(14.dp),
        Alignment.CenterVertically,
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f)) {
            Label(title)
            if (subtitle != null) Label(subtitle, Modifier.padding(top = 1.dp), 13.sp, FontWeight.Normal, palette.muted)
        }
        trailing?.invoke(this)
    }
}

/** The picture of a switch. The row around it is what is toggled, so screen readers read one element. */
@Composable
fun SwitchMark(on: Boolean, trackOn: Color = LocalPalette.current.accent, thumbOn: Color = Color.White) {
    val palette = LocalPalette.current
    val track by animateColorAsState(if (on) trackOn else palette.track, label = "track")
    val thumb by animateDpAsState(if (on) 23.dp else 3.dp, label = "thumb")
    val thumbColor by animateColorAsState(if (on) thumbOn else Color.White, label = "thumbColor")
    Box(Modifier.size(48.dp, 28.dp).background(track, CircleShape), Alignment.CenterStart) {
        Box(Modifier.offset { IntOffset(thumb.roundToPx(), 0) }.size(22.dp).background(thumbColor, CircleShape))
    }
}

@Composable
fun RadioMark(on: Boolean) {
    val palette = LocalPalette.current
    Box(Modifier.size(22.dp).border(if (on) 7.dp else 2.dp, if (on) palette.accent else palette.track, CircleShape))
}

@Composable
fun AppIcon(packageName: String, size: Dp) {
    val context = LocalContext.current
    val pixels = with(LocalDensity.current) { size.roundToPx() }
    val icon by produceState<ImageBitmap?>(null, packageName, pixels) {
        value = InstalledApps.icon(context, packageName, pixels)
    }
    Box(Modifier.size(size)) { icon?.let { Image(it, null, Modifier.size(size)) } }
}
