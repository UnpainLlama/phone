package com.unpainllama.phone.telecom

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import com.unpainllama.phone.R
import com.unpainllama.phone.presentation.screens.InCallActivity

class PhoneInCallService : InCallService() {

    override fun onCreate() {
        super.onCreate()
        TelecomCallStore.attach(this)
        createIncomingChannel()
        callAudioState?.let(TelecomCallStore::updateAudioState)
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        val id = TelecomCallStore.add(call)
        if (call.state == Call.STATE_RINGING) postIncomingCall(call, id)
    }

    override fun onCallRemoved(call: Call) {
        notificationManager().cancel(System.identityHashCode(call))
        TelecomCallStore.remove(call)
        super.onCallRemoved(call)
    }

    override fun onCallAudioStateChanged(audioState: CallAudioState) {
        super.onCallAudioStateChanged(audioState)
        TelecomCallStore.updateAudioState(audioState)
    }

    override fun onDestroy() {
        TelecomCallStore.detach(this)
        super.onDestroy()
    }

    private fun createIncomingChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val ringtone = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        val channel = NotificationChannel(
            INCOMING_CHANNEL,
            getString(R.string.incoming_calls_channel),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = getString(R.string.incoming_calls_channel_description)
            setSound(
                ringtone,
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        notificationManager().createNotificationChannel(channel)
    }

    private fun postIncomingCall(call: Call, id: Int) {
        val details = call.details
        val number = details.handle?.schemeSpecificPart.orEmpty()
        val caller = details.callerDisplayName?.takeIf { it.isNotBlank() } ?: number.ifBlank { "Unknown caller" }
        val openIntent = Intent(this, InCallActivity::class.java)
            .putExtra(InCallActivity.EXTRA_CALL_ID, id)
        val answerIntent = Intent(this, InCallActivity::class.java)
            .setAction(InCallActivity.ACTION_ANSWER)
            .putExtra(InCallActivity.EXTRA_CALL_ID, id)
        val rejectIntent = Intent(this, InCallActivity::class.java)
            .setAction(InCallActivity.ACTION_REJECT)
            .putExtra(InCallActivity.EXTRA_CALL_ID, id)

        val openPending = PendingIntent.getActivity(
            this, id, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val answerPending = PendingIntent.getActivity(
            this, id + 1, answerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val rejectPending = PendingIntent.getActivity(
            this, id + 2, rejectIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, INCOMING_CHANNEL)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this).setPriority(Notification.PRIORITY_MAX)
        }
        val notification = builder
            .setSmallIcon(R.drawable.ic_phone_launcher)
            .setContentTitle(caller)
            .setContentText(getString(R.string.incoming_call))
            .setCategory(Notification.CATEGORY_CALL)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setContentIntent(openPending)
            .setFullScreenIntent(openPending, true)
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_menu_close_clear_cancel,
                    getString(R.string.decline),
                    rejectPending
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.sym_action_call,
                    getString(R.string.answer),
                    answerPending
                ).build()
            )
            .build()

        notificationManager().notify(id, notification)
    }

    private fun notificationManager(): NotificationManager =
        getSystemService(NotificationManager::class.java)

    private companion object {
        const val INCOMING_CHANNEL = "phone_incoming_calls"
    }
}
