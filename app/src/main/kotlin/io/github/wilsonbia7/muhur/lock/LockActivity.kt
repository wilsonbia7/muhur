package io.github.wilsonbia7.muhur.lock

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.wilsonbia7.muhur.R
import io.github.wilsonbia7.muhur.data.InstalledApps
import io.github.wilsonbia7.muhur.ui.LockScreen
import io.github.wilsonbia7.muhur.ui.MuhurTheme

/** The page shown in front of a locked app until the user is confirmed. */
class LockActivity : ComponentActivity() {
    private val authenticator = Authenticator(this)
    private var app by mutableStateOf("")
    private var askOnFocus = true
    private var justAsked = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LockService.onLockScreenStarting()
        enableEdgeToEdge()
        window.isNavigationBarContrastEnforced = false
        app = intent.getStringExtra(EXTRA_APP) ?: return finish()
        setContent {
            BackHandler { leave() }
            MuhurTheme {
                LockScreen(app, InstalledApps.label(this, app), onUnlock = ::ask)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        justAsked = true
        LockService.onLockScreenStarting()
        val next = intent.getStringExtra(EXTRA_APP) ?: return
        if (next != app) {
            authenticator.cancel()
            app = next
            askOnFocus = true
        }
        if (hasWindowFocus()) onWindowFocusChanged(true)
    }

    override fun onStart() {
        super.onStart()
        LockService.onLockScreenStarting()
        askOnFocus = true
    }

    override fun onResume() {
        super.onResume()
        val asked = justAsked
        justAsked = false
        if (asked && LockService.isHomeInFront()) {
            LockService.onLockScreenSettled()
            finishAndRemoveTask()
            return
        }
        // Covers the case where focus does not change because the prompt is already on top.
        window.decorView.post { LockService.onLockScreenSettled() }
    }

    override fun onStop() {
        super.onStop()
        LockService.onLockScreenSettled()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) return
        LockService.onLockScreenSettled()
        if (askOnFocus) {
            askOnFocus = false
            ask()
        }
    }

    private fun ask() {
        val target = app
        LockService.onAsked(target)
        authenticator.ask(getString(R.string.open_app, InstalledApps.label(this, target)), LockService::onMiss) {
            LockService.onUnlocked(target)
            finishAndRemoveTask()
        }
    }

    private fun leave() {
        startActivity(LockService.homeIntent())
        finishAndRemoveTask()
    }

    companion object {
        private const val EXTRA_APP = "app"

        fun intent(context: Context, app: String): Intent = Intent(context, LockActivity::class.java)
            .putExtra(EXTRA_APP, app)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
    }
}
