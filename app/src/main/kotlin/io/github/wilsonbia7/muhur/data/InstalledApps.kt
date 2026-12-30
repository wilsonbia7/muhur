package io.github.wilsonbia7.muhur.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import io.github.wilsonbia7.muhur.core.SystemApps
import java.text.Collator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InstalledApp(val packageName: String, val label: String)

object InstalledApps {
    /** Every app with an icon in the launcher, in alphabetical order of the phone's language. */
    suspend fun load(context: Context): List<InstalledApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val byLabel = Collator.getInstance(context.resources.configuration.locales[0])
        pm.queryIntentActivities(launcher, 0)
            .map { it.activityInfo.packageName }
            .distinct()
            .filter { it != context.packageName && SystemApps.lockKey(it) == it }
            .map { InstalledApp(it, label(context, it)) }
            .sortedWith { a, b -> byLabel.compare(a.label, b.label) }
    }

    fun label(context: Context, packageName: String): String = try {
        val pm = context.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
    } catch (_: PackageManager.NameNotFoundException) {
        packageName
    }

    suspend fun icon(context: Context, packageName: String, sizePx: Int): ImageBitmap? = withContext(Dispatchers.IO) {
        try {
            context.packageManager.getApplicationIcon(packageName).toBitmap(sizePx, sizePx).asImageBitmap()
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }
}
