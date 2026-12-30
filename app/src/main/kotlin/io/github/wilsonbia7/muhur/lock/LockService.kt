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
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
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
    private val main = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val screenOn = MutableStateFlow(true)
    private lateinit var store: LockStore
    private lateinit var policy: LockPolicy
    private lateinit var openedApps: OpenedApps
    private lateinit var tracker: AttemptTracker
    private var inHours = true
    private var cover: View? = null

    private val giveUp = Runnable {
        // The lock screen did not appear: never leave the locked app open or the phone covered.
        startActivity(homeIntent())
        main.postDelayed(::hideCover, COVER_HOME_MILLIS)
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    screenOn.value = false
                    policy.onScreenOff(now())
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
                    while (active) {
                        withContext(Dispatchers.IO) { openedApps.read() }.forEach(::onOpened)
                        checkHours()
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

    private fun onOpened(opened: Opened) {
        val app = SystemApps.lockKey(opened.packageName)
        tracker.onForeground(app, System.currentTimeMillis())
        if (policy.onForeground(app, now())) lock(app)
    }

    private fun onScreenBack() {
        policy.onScreenBack(now())?.let(::lock)
    }

    /** An app that is already open is locked when the chosen hours begin. */
    private fun checkHours() {
        val before = inHours
        inHours = store.settings.value.schedule.isActive(LocalDateTime.now())
        if (inHours && !before) onScreenBack()
    }

    private fun lock(app: String) {
        showCover()
        startActivity(LockActivity.intent(this, app))
    }

    /** An empty page over the app, so that nothing of it is seen until the lock screen is drawn. */
    private fun showCover() {
        main.removeCallbacksAndMessages(null)
        main.postDelayed(giveUp, COVER_LIMIT_MILLIS)
        if (cover != null || !Permissions.canDrawOver(this)) return
        val view = View(this).apply { setBackgroundColor(getColor(R.color.background)) }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.OPAQUE,
        ).apply {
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
        main.removeCallbacksAndMessages(null)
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
                if (cover == null) return
                main.removeCallbacks(giveUp)
                main.postDelayed(giveUp, SLOW_START_MILLIS)
            }
        }

        fun onLockScreenShown() {
            instance?.hideCover()
        }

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
