package io.github.wilsonbia7.muhur.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.wilsonbia7.muhur.R
import io.github.wilsonbia7.muhur.core.SystemApps
import io.github.wilsonbia7.muhur.data.AttemptStore
import io.github.wilsonbia7.muhur.data.InstalledApp
import io.github.wilsonbia7.muhur.data.InstalledApps
import io.github.wilsonbia7.muhur.data.LockStore
import io.github.wilsonbia7.muhur.lock.Authenticator
import io.github.wilsonbia7.muhur.lock.LockService
import io.github.wilsonbia7.muhur.lock.Permissions
import java.time.LocalDateTime
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val authenticator = Authenticator(this)
    private val store by lazy { LockStore.get(this) }
    private val attemptStore by lazy { AttemptStore.get(this) }
    private var confirmed by mutableStateOf(false)
    private var hasScreenLock by mutableStateOf(false)
    private var canSeeApps by mutableStateOf(false)
    private var canDrawOver by mutableStateOf(false)
    private var canKeepRunning by mutableStateOf(true)
    private var askedPermission by mutableStateOf(false)
    private var visits by mutableIntStateOf(0)
    private var askOnFocus = true
    private var timeDialog: TimePickerDialog? = null

    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        store.update { it.copy(askForNewApps = granted) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.isNavigationBarContrastEnforced = false
        askedPermission = savedInstanceState?.getBoolean(ASKED) ?: false
        refresh()
        setContent { MuhurTheme { Content() } }
    }

    override fun onStart() {
        super.onStart()
        visits++
        askOnFocus = true
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    override fun onStop() {
        super.onStop()
        // A dialog lies above the page, and so above the lock that covers it on return.
        timeDialog?.dismiss()
        if (!isChangingConfigurations) confirmed = false
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(ASKED, askedPermission)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus || !askOnFocus) return
        askOnFocus = false
        if (mustConfirm()) confirm()
    }

    @Composable
    private fun Content() {
        val settings by store.settings.collectAsStateWithLifecycle()
        // Read while the lock is still shown, so that the list is ready once it opens.
        var apps by remember { mutableStateOf<List<InstalledApp>?>(null) }
        val resources = LocalResources.current
        LaunchedEffect(visits, resources.configuration.locales) { apps = InstalledApps.load(this@MainActivity) }
        if (!confirmed && hasScreenLock && settings.lockedApps.isNotEmpty()) {
            LockScreen(packageName, getString(R.string.app_name), ::confirm)
            return
        }
        if (!hasScreenLock || !canSeeApps || !canDrawOver) {
            SetupScreen(
                hasScreenLock,
                canSeeApps,
                canDrawOver,
                showHelp = askedPermission && hasScreenLock && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
                onScreenLock = { open(Intent(Settings.ACTION_SECURITY_SETTINGS)) },
                onUsageAccess = { askFor(Settings.ACTION_USAGE_ACCESS_SETTINGS) },
                onDrawOver = { askFor(Settings.ACTION_MANAGE_OVERLAY_PERMISSION) },
                onAppInfo = ::openAppInfo,
            )
            return
        }
        val attempts by attemptStore.attempts.collectAsStateWithLifecycle()
        val inHours by produceState(true, settings.schedule, visits) {
            while (true) {
                value = settings.schedule.isActive(LocalDateTime.now())
                delay(CHECK_HOURS_MILLIS)
            }
        }
        var page by rememberSaveable { mutableStateOf(Page.HOME) }
        BackHandler(page != Page.HOME) { page = page.parent }
        AnimatedContent(
            page,
            Modifier.fillMaxSize().background(LocalPalette.current.background)
                // Held sideways, the phone has its buttons or camera at the side.
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            transitionSpec = {
                val forward = if (targetState.depth > initialState.depth) 1 else -1
                (slideInHorizontally(tween(PAGE_MILLIS)) { forward * it / 5 } + fadeIn(tween(PAGE_MILLIS))) togetherWith
                    (slideOutHorizontally(tween(PAGE_MILLIS)) { -forward * it / 5 } + fadeOut(tween(PAGE_MILLIS / 2)))
            },
            label = "page",
        ) { shown ->
            val back = { page = shown.parent }
            when (shown) {
                Page.HOME -> HomeScreen(
                    apps,
                    settings,
                    inHours,
                    attempts.unseen,
                    canKeepRunning,
                    onEnabled = { on -> store.update { it.copy(enabled = on) } },
                    onAttempts = { page = Page.ATTEMPTS },
                    onKeepRunning = ::askToKeepRunning,
                    ::setLocked,
                    onSettings = { page = Page.SETTINGS },
                )
                Page.SETTINGS -> SettingsScreen(
                    settings,
                    attempts.unseen,
                    canKeepRunning,
                    version = packageManager.getPackageInfo(packageName, 0).versionName.orEmpty(),
                    onRelock = { page = Page.RELOCK },
                    onSchedule = { page = Page.SCHEDULE },
                    onAttempts = { page = Page.ATTEMPTS },
                    onAskForNewApps = ::setAskForNewApps,
                    onBattery = { if (canKeepRunning) openAppInfo() else askToKeepRunning() },
                    onSource = { open(Intent(Intent.ACTION_VIEW, SOURCE_URL.toUri())) },
                    onBack = back,
                )
                Page.RELOCK -> RelockScreen(settings.relockDelay, { delay -> store.update { it.copy(relockDelay = delay) } }, back)
                Page.SCHEDULE -> ScheduleScreen(settings.schedule, { new -> store.update { it.copy(schedule = new) } }, ::pickTime, back)
                Page.ATTEMPTS -> {
                    LaunchedEffect(Unit) { attemptStore.markSeen() }
                    AttemptsScreen(attempts.list, attemptStore::clear, back)
                }
            }
        }
    }

    private enum class Page(val depth: Int) {
        HOME(0), SETTINGS(1), RELOCK(2), SCHEDULE(2), ATTEMPTS(2);

        val parent get() = if (depth == 2) SETTINGS else HOME
    }

    private fun pickTime(minutes: Int, onPicked: (Int) -> Unit) {
        timeDialog?.dismiss()
        timeDialog = TimePickerDialog(
            this,
            { _, hour, minute -> onPicked(hour * 60 + minute) },
            minutes / 60,
            minutes % 60,
            DateFormat.is24HourFormat(this),
        ).also { it.show() }
    }

    /** Android's own question whether the app may keep running; falls back to the app's page. */
    @SuppressLint("BatteryLife")
    private fun askToKeepRunning() {
        val ask = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, "package:$packageName".toUri())
        if (ask.resolveActivity(packageManager) != null) openSettingsPage(ask) else openAppInfo()
    }

    /** The lock guards itself: with at least one locked app, its own pages open only to the user. */
    private fun mustConfirm() = !confirmed && hasScreenLock && store.settings.value.lockedApps.isNotEmpty()

    private fun confirm() {
        LockService.onAsked(packageName)
        authenticator.ask(getString(R.string.open_app, getString(R.string.app_name)), LockService::onMiss) {
            confirmed = true
            LockService.onUnlocked(packageName)
        }
    }

    private fun refresh() {
        hasScreenLock = Authenticator.hasScreenLock(this)
        val couldSeeApps = canSeeApps
        canSeeApps = Permissions.canSeeOpenedApps(this)
        canDrawOver = Permissions.canDrawOver(this)
        canKeepRunning = Permissions.canKeepRunning(this)
        // The help belongs to the step that failed, not to the next one.
        if (canSeeApps && !couldSeeApps) askedPermission = false
        LockService.start(this)
    }

    private fun askFor(page: String) {
        askedPermission = true
        val own = Intent(page, "package:$packageName".toUri())
        // Some phones only have the page that lists every app.
        openSettingsPage(if (own.resolveActivity(packageManager) != null) own else Intent(page))
    }

    private fun openAppInfo() =
        openSettingsPage(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri()))

    /** The user has just been confirmed here, so a locked Settings does not ask again on the way there. */
    private fun openSettingsPage(intent: Intent) {
        LockService.onUnlocked(SystemApps.SETTINGS)
        open(intent)
    }

    private fun setLocked(app: String, locked: Boolean) {
        // The user is already inside: choosing the first app must not shut the page in front of them.
        confirmed = true
        store.setLocked(app, locked)
    }

    private fun setAskForNewApps(on: Boolean) {
        if (on && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            store.update { it.copy(askForNewApps = on) }
        }
    }

    private fun open(intent: Intent) {
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            // Nothing on this phone can show the page; staying here is the best answer.
        }
    }

    private companion object {
        const val PAGE_MILLIS = 260
        const val CHECK_HOURS_MILLIS = 5_000L
        const val ASKED = "asked_permission"
        const val SOURCE_URL = "https://github.com/wilsonbia7/muhur"
    }
}
