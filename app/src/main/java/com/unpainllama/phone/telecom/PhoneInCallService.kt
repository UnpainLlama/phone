package com.unpainllama.phone.telecom

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Person
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.CallEndpoint
import android.telecom.InCallService
import com.unpainllama.phone.R
import com.unpainllama.phone.presentation.screens.InCallActivity
import java.util.IdentityHashMap

class PhoneInCallService : InCallService() {
    private val callNotificationIds = IdentityHashMap<Call, Int>()
    private val notificationCallbacks = IdentityHashMap<Call, Call.Callback>()

    override fun onCreate() {
        super.onCreate()
        TelecomCallStore.attach(this)
        createIncomingChannel()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            runCatching { currentCallEndpoint }.getOrNull()?.let(TelecomCallStore::updateCurrentEndpoint)
        } else {
            @Suppress("DEPRECATION")
            callAudioState?.let(TelecomCallStore::updateLegacyAudioState)
        }
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        val id = TelecomCallStore.add(call)
        callNotificationIds[call] = id

        val callback = object : Call.Callback() {
            override fun onStateChanged(call: Call, state: Int) {
                val latestState = runCatching { call.details?.state ?: state }.getOrDefault(state)
                if (latestState == Call.STATE_RINGING) {
                    postIncomingCall(call, id)
                } else {
                    notificationManager().cancel(id)
                }
            }
        }
        notificationCallbacks[call] = callback
        runCatching { call.registerCallback(callback) }

        if ((runCatching { call.details?.state ?: call.state }.getOrDefault(call.state)) == Call.STATE_RINGING) {
            postIncomingCall(call, id)
        }
    }

    override fun onCallRemoved(call: Call) {
        val notificationId = callNotificationIds.remove(call) ?: TelecomCallStore.idFor(call)
        notificationId?.let(notificationManager()::cancel)
        notificationCallbacks.remove(call)?.let { callback ->
            runCatching { call.unregisterCallback(callback) }
        }
        TelecomCallStore.remove(call)
        super.onCallRemoved(call)
    }

    @Suppress("DEPRECATION")
    override fun onCallAudioStateChanged(audioState: CallAudioState) {
        super.onCallAudioStateChanged(audioState)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            TelecomCallStore.updateLegacyAudioState(audioState)
        }
    }

    override fun onCanAddCallChanged(canAddCall: Boolean) {
        super.onCanAddCallChanged(canAddCall)
        TelecomCallStore.updateCanAddCall(canAddCall)
    }

    override fun onSilenceRinger() {
        super.onSilenceRinger()
        TelecomCallStore.ringingCallIds().forEach(notificationManager()::cancel)
    }

    override fun onBringToForeground(showDialpad: Boolean) {
        super.onBringToForeground(showDialpad)
        val intent = Intent(this, InCallActivity::class.java)
            .putExtra(InCallActivity.EXTRA_SHOW_DIALPAD, showDialpad)
            .addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            )
        runCatching { startActivity(intent) }
    }

    override fun onCallEndpointChanged(callEndpoint: CallEndpoint) {
        super.onCallEndpointChanged(callEndpoint)
        TelecomCallStore.updateCurrentEndpoint(callEndpoint)
    }

    override fun onAvailableCallEndpointsChanged(availableEndpoints: MutableList<CallEndpoint>) {
        super.onAvailableCallEndpointsChanged(availableEndpoints)
        TelecomCallStore.updateAvailableEndpoints(availableEndpoints)
    }

    override fun onMuteStateChanged(isMuted: Boolean) {
        super.onMuteStateChanged(isMuted)
        TelecomCallStore.updateMuteState(isMuted)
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
        val details = runCatching { call.details }.getOrNull()
        val number = details?.handle?.schemeSpecificPart.orEmpty()
        val caller = details?.callerDisplayName?.toString()
            ?.takeIf { it.isNotBlank() }
            ?: number.ifBlank { "Unknown caller" }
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
        builder
            .setSmallIcon(R.drawable.ic_phone_launcher)
            .setContentTitle(caller)
            .setContentText(getString(R.string.incoming_call))
            .setCategory(Notification.CATEGORY_CALL)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setContentIntent(openPending)
            .setFullScreenIntent(openPending, true)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val person = Person.Builder()
                .setName(caller)
                .setImportant(true)
                .build()
            builder.setStyle(
                Notification.CallStyle.forIncomingCall(person, rejectPending, answerPending)
            )
        } else {
            builder.addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_menu_close_clear_cancel,
                    getString(R.string.decline),
                    rejectPending
                ).build()
            )
            builder.addAction(
                Notification.Action.Builder(
                    android.R.drawable.sym_action_call,
                    getString(R.string.answer),
                    answerPending
                ).build()
            )
        }

        val notification = builder.build()

        notificationManager().notify(id, notification)
    }

    private fun notificationManager(): NotificationManager =
        getSystemService(NotificationManager::class.java)

    private companion object {
        const val INCOMING_CHANNEL = "phone_incoming_calls"
    }
}
