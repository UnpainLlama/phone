package com.unpainllama.phone.telecom

import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CallUiItem(
    val id: Int,
    val number: String,
    val displayName: String,
    val state: Int,
    val connectTimeMillis: Long,
    val canHold: Boolean,
    val isConference: Boolean,
    val isVideoCall: Boolean
)

data class CallAudioUiState(
    val muted: Boolean = false,
    val route: Int = CallAudioState.ROUTE_EARPIECE,
    val supportedRouteMask: Int = CallAudioState.ROUTE_EARPIECE
)

object TelecomCallStore {
    private val callsById = LinkedHashMap<Int, Call>()
    private val callbacksById = LinkedHashMap<Int, Call.Callback>()
    private val mutableCalls = MutableStateFlow<List<CallUiItem>>(emptyList())
    val calls = mutableCalls.asStateFlow()

    private val mutableAudio = MutableStateFlow(CallAudioUiState())
    val audio = mutableAudio.asStateFlow()

    @Volatile
    private var inCallService: InCallService? = null

    fun attach(service: InCallService) {
        inCallService = service
        runCatching {
            service.calls.forEach { call ->
                if (callsById.values.none { it === call }) add(call)
            }
        }
        service.callAudioState?.let(::updateAudioState)
    }

    fun detach(service: InCallService) {
        if (inCallService === service) inCallService = null
    }

    @Synchronized
    fun add(call: Call): Int {
        val id = System.identityHashCode(call)
        if (callsById[id] === call) return id
        callsById[id] = call
        val callback = object : Call.Callback() {
            override fun onStateChanged(call: Call, state: Int) = publish()
            override fun onDetailsChanged(call: Call, details: Call.Details) = publish()
            override fun onConferenceableCallsChanged(call: Call, conferenceableCalls: MutableList<Call>) = publish()
            override fun onCallDestroyed(call: Call) = remove(call)
        }
        callbacksById[id] = callback
        call.registerCallback(callback)
        publish()
        return id
    }

    @Synchronized
    fun remove(call: Call) {
        val id = System.identityHashCode(call)
        callsById.remove(id)
        callbacksById.remove(id)?.let { callback ->
            runCatching { call.unregisterCallback(callback) }
        }
        publish()
    }

    fun updateAudioState(state: CallAudioState?) {
        if (state == null) return
        mutableAudio.value = CallAudioUiState(
            muted = state.isMuted,
            route = state.route,
            supportedRouteMask = state.supportedRouteMask
        )
    }

    @Synchronized
    private fun publish() {
        mutableCalls.value = callsById.values.map { call ->
            val details = call.details
            val handle = details.handle?.schemeSpecificPart.orEmpty()
            val display = details.callerDisplayName
                ?.takeIf { it.isNotBlank() }
                ?: handle.ifBlank { "Unknown caller" }
            CallUiItem(
                id = System.identityHashCode(call),
                number = handle,
                displayName = display,
                state = call.state,
                connectTimeMillis = details.connectTimeMillis,
                canHold = details.callCapabilities and Call.Details.CAPABILITY_HOLD != 0,
                isConference = call.children.isNotEmpty(),
                isVideoCall = details.videoState != 0
            )
        }
    }

    private fun find(id: Int): Call? = synchronized(this) { callsById[id] }

    fun answer(id: Int) {
        find(id)?.let { call -> call.answer(call.details.videoState) }
    }

    fun reject(id: Int) {
        find(id)?.reject(false, null)
    }

    fun disconnect(id: Int) {
        find(id)?.disconnect()
    }

    fun toggleHold(id: Int) {
        find(id)?.let { call ->
            if (call.state == Call.STATE_HOLDING) call.unhold() else call.hold()
        }
    }

    fun selectCall(id: Int) {
        find(id)?.let { call ->
            when (call.state) {
                Call.STATE_RINGING -> call.answer(call.details.videoState)
                Call.STATE_HOLDING -> call.unhold()
            }
        }
    }

    fun playDtmf(id: Int, digit: Char, pressed: Boolean) {
        find(id)?.let { call ->
            if (pressed) call.playDtmfTone(digit) else call.stopDtmfTone()
        }
    }

    fun mergeCalls() {
        val current = synchronized(this) { callsById.values.toList() }
        val first = current.firstOrNull { it.state == Call.STATE_ACTIVE }
        val second = current.firstOrNull { it !== first && it.state == Call.STATE_HOLDING }
        if (first != null && second != null) runCatching { first.conference(second) }
    }

    fun setMuted(muted: Boolean) {
        inCallService?.setMuted(muted)
    }

    fun cycleAudioRoute() {
        val service = inCallService ?: return
        val state = service.callAudioState ?: return
        val candidates = listOf(
            CallAudioState.ROUTE_BLUETOOTH,
            CallAudioState.ROUTE_WIRED_HEADSET,
            CallAudioState.ROUTE_SPEAKER,
            CallAudioState.ROUTE_EARPIECE
        ).filter { route -> state.supportedRouteMask and route != 0 }
        if (candidates.isEmpty()) return
        val currentIndex = candidates.indexOf(state.route)
        val next = candidates[(currentIndex + 1).mod(candidates.size)]
        service.setAudioRoute(next)
    }
}
