package com.marble098.marbledo.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Turns the daily card to the day that was tapped in its strip.
 *
 * While the app's process is alive the card is redrawn from what it was last made of, so the tap
 * answers at once; after a cold start everything is read again. The card goes back to today by itself,
 * because a card that still shows Thursday an hour later is a card that lies.
 */
class NotificationDayReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_SHOW_DAY || !intent.hasExtra(EXTRA_EPOCH_DAY)) return
        val date = runCatching { LocalDate.ofEpochDay(intent.getLongExtra(EXTRA_EPOCH_DAY, 0L)) }.getOrNull() ?: return
        val application = context.applicationContext
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                if (!PersistentCalendarNotification.show(application, date)) {
                    PersistentCalendarNotificationWorker.redraw(application, date)
                }
                if (date == LocalDate.now()) PersistentCalendarNotificationWorker.cancelReturn(application)
                else PersistentCalendarNotificationWorker.scheduleReturn(application)
            } catch (_: Exception) {
                // The card simply stays on the day it shows; the next refresh corrects it.
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_SHOW_DAY = "com.marble098.marbledo.action.SHOW_DAY"
        const val EXTRA_EPOCH_DAY = "com.marble098.marbledo.extra.EPOCH_DAY"
    }
}
