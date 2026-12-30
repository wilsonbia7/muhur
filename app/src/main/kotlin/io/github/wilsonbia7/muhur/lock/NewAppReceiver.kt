package io.github.wilsonbia7.muhur.lock

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.wilsonbia7.muhur.R
import io.github.wilsonbia7.muhur.data.InstalledApps
import io.github.wilsonbia7.muhur.data.LockStore

/** Offers to lock an app that was just installed, and locks it when the offer is accepted. */
class NewAppReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = intent.getStringExtra(EXTRA_APP) ?: return
        LockStore.get(context).setLocked(app, true)
        context.getSystemService(NotificationManager::class.java).cancel(app, 0)
    }

    companion object {
        private const val CHANNEL = "new_apps"
        private const val EXTRA_APP = "app"

        fun ask(context: Context, app: String) {
            if (context.packageManager.getLaunchIntentForPackage(app) == null) return
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL, context.getString(R.string.new_apps), NotificationManager.IMPORTANCE_DEFAULT),
            )
            val accept = PendingIntent.getBroadcast(
                context,
                app.hashCode(),
                Intent(context, NewAppReceiver::class.java).setAction(app).putExtra(EXTRA_APP, app),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            manager.notify(
                app,
                0,
                Notification.Builder(context, CHANNEL)
                    .setSmallIcon(R.drawable.ic_seal)
                    .setColor(context.getColor(R.color.brand))
                    .setContentTitle(context.getString(R.string.new_app_title, InstalledApps.label(context, app)))
                    .setContentText(context.getString(R.string.new_app_text))
                    .setAutoCancel(true)
                    .addAction(Notification.Action.Builder(null, context.getString(R.string.lock), accept).build())
                    .build(),
            )
        }
    }
}
