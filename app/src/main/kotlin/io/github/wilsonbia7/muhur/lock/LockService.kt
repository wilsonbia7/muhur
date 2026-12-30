package io.github.wilsonbia7.muhur.lock

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.view.View
import android.view.WindowManager
import androidx.core.content.ContextCompat
import io.github.wilsonbia7.muhur.R
import io.github.wilsonbia7.muhur.core.AttemptTracker
import io.github.wilsonbia7.muhur.core.LockPolicy
import io.github.wilsonbia7.muhur.core.Opened
import io.github.wilsonbia7.muhur.core.SystemApps
import io.github.wilsonbia7.muhur.data.AttemptStore
import io.github.wilsonbia7.muhur.data.LockStore
import io.github.wilsonbia7.muhur.ui.MainActivity
import java.time.LocalDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Asks Android which app came to the front and puts the lock screen before it if needed.
 * It rests while the screen is off or no app is locked.
 */
class LockService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val screenOn = MutableStateFlow(true)
    private lateinit var store: LockStore
    private lateinit var policy: LockPolicy
    private lateinit var openedApps: OpenedApps
    private lateinit var tracker: AttemptTracker
    private var inHours = true
    private var cover: View? = null

    /** When to stop waiting for the lock screen; null while none is awaited. */
    private var waitUntil: Long? = null
    private var sentHome = false

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    screenOn.value = false
                    policy.onScreenOff(now())
                    hideCover()
                    tracker.onLeft(System.currentTimeMillis())
                }
                Intent.ACTION_USER_PRESENT -> onScreenBack()
                Intent.ACTION_SCREEN_ON -> {
                    screenOn.value = true
                    if (!getSystemService(KeyguardManager::class.java).isKeyguardLocked) onScreenBack()
                }
            }
        }
    }

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val name = intent.data?.schemeSpecificPart ?: return
            if (intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)) return
            when (intent.action) {
                Intent.ACTION_PACKAGE_ADDED -> if (store.settings.value.askForNewApps) NewAppReceiver.ask(context, name)
                Intent.ACTION_PACKAGE_REMOVED -> store.setLocked(name, false)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        store = LockStore.get(this)
        openedApps = OpenedApps(this)
        tracker = AttemptTracker(AttemptStore.get(this)::add)
        policy = LockPolicy(
            isLocked = { store.settings.value.run { enabled && it in lockedApps && schedule.isActive(LocalDateTime.now()) } && Authenticator.hasScreenLock(this) },
            delay = { store.settings.value.relockDelay },
        )
        screenOn.value = getSystemService(PowerManager::class.java).isInteractive
        ContextCompat.registerReceiver(this, screenReceiver, IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }, ContextCompat.RECEIVER_NOT_EXPORTED)
        ContextCompat.registerReceiver(this, packageReceiver, IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addDataScheme("package")
        }, ContextCompat.RECEIVER_NOT_EXPORTED)
        instance = this
        if (!showNotification()) stopSelf()
        scope.launch {
            combine(store.settings, screenOn) { settings, on -> on && settings.enabled && settings.lockedApps.isNotEmpty() }
                .distinctUntilChanged()
                .collectLatest { active ->
                    if (!active) hideCover()
                    while (active) {
                        withContext(Dispatchers.IO) { openedApps.read() }.let(::onOpened)
                        checkHours()
                        checkWait()
                        delay(CHECK_MILLIS)
                    }
                }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        if (instance === this) instance = null
        scope.cancel()
        unregisterReceiver(screenReceiver)
        unregisterReceiver(packageReceiver)
        hideCover()
        super.onDestroy()
    }

    /** [opened] is what came to the front since the last look, oldest first. */
    private fun onOpened(opened: List<Opened>) {
        if (opened.isEmpty()) return
        val toLock = opened.map { SystemApps.lockKey(it.packageName) }.filter { app ->
            tracker.onForeground(app, System.currentTimeMillis())
            policy.onForeground(app, now())
        }
        // An app that was opened and left again within one look needs no lock, and nothing is left to cover.
        if (toLock.isEmpty() || opened.last().packageName == homePackage()) hideCover() else lock(toLock.last())
    }

    private fun homePackage() = packageManager.resolveActivity(homeIntent(), PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName

    private fun onScreenBack() {
        policy.onScreenBack(now())?.let(::lock)
    }

    /** An app that is already open is locked when the chosen hours begin. */
    private fun checkHours() {
        val before = inHours
        inHours = store.settings.value.schedule.isActive(LocalDateTime.now())
        if (inHours && !before) onScreenBack()
    }

    /**
     * The lock screen did not appear: never leave the locked app open or the phone covered.
     * Runs right after a look at what is in front, so that no one is sent home from another app.
     */
    private fun checkWait() {
        val until = waitUntil ?: return
        if (now() < until) return
        if (sentHome) return hideCover()
        sentHome = true
        waitUntil = now() + COVER_HOME_MILLIS
        startActivity(homeIntent())
    }

    private fun lock(app: String) {
        showCover()
        startActivity(LockActivity.intent(this, app))
    }

    /** An empty page over the app, so that nothing of it is seen until the lock screen is drawn. */
    private fun showCover() {
        waitUntil = now() + COVER_LIMIT_MILLIS
        sentHome = false
        if (cover != null || !Permissions.canDrawOver(this)) return
        val view = View(this).apply { setBackgroundColor(getColor(R.color.background)) }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.OPAQUE,
        ).apply {
            // Reaches under the status and navigation bars, or a strip of the app stays in view.
            fitInsetsTypes = 0
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
        try {
            getSystemService(WindowManager::class.java).addView(view, params)
            cover = view
        } catch (_: WindowManager.BadTokenException) {
            // The permission was just taken away; the lock screen itself is still asked for.
        }
    }

    private fun hideCover() {
        waitUntil = null
        cover?.let { getSystemService(WindowManager::class.java).removeViewImmediate(it) }
        cover = null
    }

    /**
     * Android requires a notification for work that goes on in the background; it is kept as quiet as possible.
     * Returns false if Android does not let the work begin now; the watchdog tries again later.
     */
    private fun showNotification(): Boolean {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.protection), NotificationManager.IMPORTANCE_MIN)
                .apply { setShowBadge(false) },
        )
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val notification = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_seal)
            .setColor(getColor(R.color.brand))
            .setContentTitle(getString(R.string.protection_on))
            .setContentIntent(open)
            .setOngoing(true)
            .build()
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(NOTIFICATION, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(NOTIFICATION, notification)
            }
            true
        } catch (_: IllegalStateException) {
            // ForegroundServiceStartNotAllowedException, which older versions do not have.
            false
        }
    }

    private fun now() = SystemClock.elapsedRealtime()

    companion object {
        private const val CHANNEL = "protection"
        private const val NOTIFICATION = 1
        private const val CHECK_MILLIS = 150L
        private const val COVER_LIMIT_MILLIS = 8_000L
        private const val SLOW_START_MILLIS = 15_000L
        private const val COVER_HOME_MILLIS = 500L

        // Lives in the app's own process, for as long as the service runs.
        private var instance: LockService? = null

        /** Starts the protection if everything it needs is allowed. Does nothing if it already runs. */
        fun start(context: Context) {
            if (!Permissions.allGranted(context)) return
            Watchdog.schedule(context)
            if (instance != null) return
            try {
                context.startForegroundService(Intent(context, LockService::class.java))
            } catch (_: IllegalStateException) {
                // Not allowed from the background at this moment; the watchdog tries again.
            }
        }

        fun homeIntent(): Intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        /** The lock screen is on its way: a slow phone gets more time to draw it, still behind the cover. */
        fun onLockScreenStarting() {
            instance?.run {
                if (waitUntil != null) waitUntil = now() + SLOW_START_MILLIS
            }
        }

        /** The lock screen is drawn, or the user turned away from it. Either way the cover has done its work. */
        fun onLockScreenSettled() {
            instance?.hideCover()
        }

        /** True if the user went back to the home screen before the lock screen appeared. */
        fun isHomeInFront(): Boolean = instance?.run { policy.foreground == homePackage() } ?: false

        fun onUnlocked(app: String) {
            instance?.run {
                policy.onUnlocked(app, now())
                tracker.onOpened(System.currentTimeMillis())
            }
        }

        fun onAsked(app: String) {
            instance?.tracker?.onAsked(app, System.currentTimeMillis())
        }

        fun onMiss() {
            instance?.tracker?.onMiss()
        }
    }
}
