package io.github.wilsonbia7.muhur

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import io.github.wilsonbia7.muhur.core.RelockDelay
import io.github.wilsonbia7.muhur.core.SystemApps
import io.github.wilsonbia7.muhur.data.InstalledApp
import io.github.wilsonbia7.muhur.data.LockSettings
import io.github.wilsonbia7.muhur.ui.HomeScreen
import io.github.wilsonbia7.muhur.ui.LockScreen
import io.github.wilsonbia7.muhur.ui.MuhurTheme
import io.github.wilsonbia7.muhur.ui.SettingsScreen
import io.github.wilsonbia7.muhur.ui.SetupScreen
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.onNodeWithContentDescription
import io.github.wilsonbia7.muhur.core.Attempt
import io.github.wilsonbia7.muhur.core.Schedule
import io.github.wilsonbia7.muhur.data.AttemptStore
import io.github.wilsonbia7.muhur.ui.AttemptsScreen
import io.github.wilsonbia7.muhur.ui.RelockScreen
import io.github.wilsonbia7.muhur.ui.ScheduleScreen
import java.time.DayOfWeek
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.Shadows.shadowOf

/** Draws every page in both themes, languages and with very large text; pictures go to build/screens. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "tr-w360dp-h780dp-480dpi")
class ScreensTest {
    @get:Rule val rule = createComposeRule()

    private val apps = listOf("Banka", "E-posta", "Galeri", "Mesajlar", "Notlar", "Takvim", "Çok uzun adı olan bir uygulama örneği")
        .map { InstalledApp("app.$it", it) } + InstalledApp(SystemApps.SETTINGS, "Ayarlar")
    private val settings = LockSettings(lockedApps = setOf("app.Banka", "app.Galeri", SystemApps.SETTINGS))

    private fun draw(name: String, content: @Composable () -> Unit) {
        apps.forEachIndexed { i, app ->
            shadowOf(ApplicationProvider.getApplicationContext<android.content.Context>().packageManager)
                .setApplicationIcon(app.packageName, android.graphics.drawable.ColorDrawable(Color.HSVToColor(floatArrayOf(i * 45f, .6f, .8f))))
        }
        rule.setContent { MuhurTheme(content) }
        rule.waitForIdle()
        val file = File("build/screens/$name.png").apply { parentFile!!.mkdirs() }
        file.outputStream().use { rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Composable private fun Home(onLock: (String, Boolean) -> Unit = { _, _ -> }) =
        HomeScreen(apps, settings, true, 0, true, {}, {}, {}, onLock) {}
    @Composable private fun HomeWith(settings: LockSettings, inHours: Boolean = true, attempts: Int = 0, running: Boolean = true, onEnabled: (Boolean) -> Unit = {}) =
        HomeScreen(apps, settings, inHours, attempts, running, onEnabled, {}, {}, { _, _ -> }) {}
    private val night = Schedule(on = true)
    @Composable private fun Settings() = SettingsScreen(settings.copy(schedule = night), 2, false, "1.2.0", {}, {}, {}, {}, {}, {}, {})
    private val attempts = System.currentTimeMillis().let { now ->
        listOf(
            Attempt("app.Banka", now - 60_000, 3, false),
            Attempt("app.Galeri", now - 120_000, 0, false),
            Attempt("app.Mesajlar", now - 86_400_000, 1, true),
            Attempt("app.Galeri", now - 5 * 86_400_000, 0, false),
        )
    }
    @Composable private fun Setup(help: Boolean) = SetupScreen(true, false, false, help, {}, {}, {}, {})

    @Test fun home() = draw("home") { Home() }
    @Test @Config(qualifiers = "+night") fun homeDark() = draw("home-dark") { Home() }
    @Test @Config(qualifiers = "en") fun homeEnglish() = draw("home-en") { Home() }
    @Test fun setup() = draw("setup") { Setup(false) }
    @Test @Config(qualifiers = "+night") fun setupHelpDark() = draw("setup-help-dark") { Setup(true) }
    @Test fun settings() = draw("settings") { Settings() }
    @Test @Config(qualifiers = "+night") fun lockDark() = draw("lock-dark") { LockScreen("app.Galeri", "Galeri") {} }
    @Test @Config(qualifiers = "+land") fun lockLandscape() = draw("lock-land") { LockScreen("app.Galeri", "Galeri") {} }

    @Test fun homeLargeText() { RuntimeEnvironment.setFontScale(2f); draw("home-large") { Home() } }
    @Test fun settingsLargeText() { RuntimeEnvironment.setFontScale(2f); draw("settings-large") { Settings() } }

    @Test fun homeNotices() = draw("home-notices") { HomeWith(settings.copy(schedule = night), attempts = 2, running = false) }
    @Test fun homeOutOfHours() = draw("home-out-of-hours") { HomeWith(settings.copy(schedule = night), inHours = false) }
    @Test @Config(qualifiers = "+night") fun homeOffDark() = draw("home-off-dark") { HomeWith(settings.copy(enabled = false)) }
    @Test fun homeEmpty() = draw("home-empty") { HomeWith(LockSettings()) }
    @Test @Config(qualifiers = "+night") fun settingsDark() = draw("settings-dark") { Settings() }
    @Test fun lock() = draw("lock") { LockScreen("app.Galeri", "Galeri") {} }
    @Test fun relock() = draw("relock") { RelockScreen(RelockDelay.IMMEDIATE, {}) {} }
    @Test fun schedule() = draw("schedule") { ScheduleScreen(night.copy(days = DayOfWeek.entries.take(5).toSet()), {}, { _, _ -> }) {} }
    @Test @Config(qualifiers = "+night") fun scheduleDark() = draw("schedule-dark") { ScheduleScreen(night, {}, { _, _ -> }) {} }
    @Test @Config(qualifiers = "en") fun scheduleEnglish() = draw("schedule-en") { ScheduleScreen(night, {}, { _, _ -> }) {} }
    @Test fun scheduleOff() = draw("schedule-off") { ScheduleScreen(Schedule(), {}, { _, _ -> }) {} }
    @Test fun scheduleLargeText() { RuntimeEnvironment.setFontScale(2f); draw("schedule-large") { ScheduleScreen(night, {}, { _, _ -> }) {} } }
    @Test fun attempts() = draw("attempts") { AttemptsScreen(attempts, {}) {} }
    @Test @Config(qualifiers = "+night") fun attemptsDark() = draw("attempts-dark") { AttemptsScreen(attempts, {}) {} }
    @Test fun attemptsEmpty() = draw("attempts-empty") { AttemptsScreen(emptyList(), {}) {} }

    @Test fun `the card on the first page switches the protection`() {
        var enabled: Boolean? = null
        rule.setContent { MuhurTheme { HomeWith(settings) { enabled = it } } }
        rule.onNodeWithText("Koruma açık").performClick()
        assertEquals(false, enabled)
    }

    @Test fun `the last day cannot be removed`() {
        var schedule by mutableStateOf(night.copy(days = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY)))
        rule.setContent { MuhurTheme { ScheduleScreen(schedule, { schedule = it }, { _, _ -> }) {} } }
        rule.onNodeWithContentDescription("Pazartesi").performClick()
        rule.onNodeWithContentDescription("Salı").performClick()
        assertEquals(setOf(DayOfWeek.TUESDAY), schedule.days)
    }

    @Test fun `attempts survive a restart of the app`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        AttemptStore.get(context).add(attempts[0])
        val saved = context.getSharedPreferences("attempts", 0).getString("list", null)
        assertEquals("${attempts[0].time} 3 false app.Banka", saved!!.lines().first())
        assertEquals(attempts[0], AttemptStore.get(context).attempts.value.list.first())
    }

    @Test fun `tapping a row changes the lock of that app`() {
        var change: Pair<String, Boolean>? = null
        rule.setContent { MuhurTheme { Home { app, on -> change = app to on } } }
        rule.onNodeWithText("Galeri").assertIsOn().performClick()
        assertEquals("app.Galeri" to false, change)
    }

    @Test fun `delay can be chosen`() {
        var chosen: RelockDelay? = null
        rule.setContent { MuhurTheme { RelockScreen(RelockDelay.IMMEDIATE, { chosen = it }) {} } }
        rule.onNodeWithText("5 dakika sonra").performScrollTo().performClick()
        assertEquals(RelockDelay.MINUTES_5, chosen)
    }

    @Test fun `app has neither internet nor accessibility access`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val permissions = context.packageManager
            .getPackageInfo(context.packageName, android.content.pm.PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty()
        assertFalse("android.permission.INTERNET" in permissions)
        val services = context.packageManager
            .getPackageInfo(context.packageName, android.content.pm.PackageManager.GET_SERVICES).services.orEmpty()
        assertFalse(services.any { it.permission == "android.permission.BIND_ACCESSIBILITY_SERVICE" })
    }
}
