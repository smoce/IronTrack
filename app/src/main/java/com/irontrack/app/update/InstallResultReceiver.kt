package com.irontrack.app.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.util.Log
import androidx.core.content.IntentCompat
import com.irontrack.app.IronTrackApp

/**
 * Receives PackageInstaller results for self-updates. It is not exported, so only the
 * PendingIntent created by [Updater] (filled in by the system installer) can reach it.
 */
class InstallResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val updater = (context.applicationContext as IronTrackApp).updater
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            updater.onUserActionRequested()
            val confirm = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)
                ?: return
            try {
                // System "Do you want to update this app?" dialog.
                context.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (e: RuntimeException) {
                // Blocked if the app went to the background; the banner offers to retry.
                Log.w("IronTrackUpdater", "Could not show install dialog", e)
            }
        } else {
            updater.onInstallResult(status, intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE))
        }
    }
}
