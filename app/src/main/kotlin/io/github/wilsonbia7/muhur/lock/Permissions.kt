package io.github.wilsonbia7.muhur.lock

import android.app.AppOpsManager
import android.content.Context
import android.os.PowerManager
import android.os.Process
import android.provider.Settings

/** What the user has to allow before apps can be locked. */
object Permissions {
    fun canSeeOpenedApps(context: Context): Boolean =
        context.getSystemService(AppOpsManager::class.java)
            .unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName) ==
            AppOpsManager.MODE_ALLOWED

    fun canDrawOver(context: Context): Boolean = Settings.canDrawOverlays(context)

    /** Without this, the phone may shut the protection down to save power. Wanted, but not required. */
    fun canKeepRunning(context: Context): Boolean =
        context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)

    fun allGranted(context: Context) = canSeeOpenedApps(context) && canDrawOver(context)
}
