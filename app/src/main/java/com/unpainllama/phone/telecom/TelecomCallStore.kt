package com.unpainllama.phone.telecom

import android.os.Build
import android.os.OutcomeReceiver
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.CallEndpoint
import android.telecom.CallEndpointException
import android.telecom.InCallService
import java.util.IdentityHashMap
import java.util.concurrent.atomic.AtomicInteger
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
    val isVideoCall: Boolean,
    val canMergeWithOtherCall: Boolean
)

data class PhoneAccountOption(
    val id: String,
    val label: String,
    val description: String?
)

data class CallAudioUiState(
    val muted: Boolean = false,
    val legacyRoute: Int = CallAudioState.ROUTE_EARPIECE,
    val endpointType: Int? = null,
    val endpointName: String? = null,
    val canAddCall: Boolean = true
)

object TelecomCallStore {
    private val callsById = LinkedHashMap<Int, Call>()
    private val idsByCall = IdentityHashMap<Call, Int>()
    private val callbacksById = LinkedHashMap<Int, Call.Callback>()
    private val nextCallId = AtomicInteger(1)

    private val mutableCalls = MutableStateFlow<List<CallUiItem>>(emptyList())
    val calls = mutableCalls.asStateFlow()

    private val mutableAudio = MutableStateFlow(CallAudioUiState())
    val audio = mutableAudio.asStateFlow()

    @Volatile
    private var inCallService: InCallService? = null

    private var availableEndpoints: List<CallEndpoint> = emptyList()

    @Synchronized
    fun attach(service: InCallService) {
        inCallService = service
        service.calls.forEach(::add)
        mutableAudio.value = mutableAudio.value.copy(canAddCall = service.canAddCall())

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            runCatching { service.currentCallEndpoint }.getOrNull()?.let(::updateCurrentEndpoint)
        } else {
            @Suppress("DEPRECATION")
            service.callAudioState?.let(::updateLegacyAudioState)
        }
    }

    @Synchronized
    fun detach(service: InCallService) {
        if (inCallService === service) inCallService = null
    }

    @Synchronized
    fun add(call: Call): Int {
        idsByCall[call]?.let { return it }

        val id = nextCallId.getAndIncrement()
        idsByCall[call] = id
        callsById[id] = call

        val callback = object : Call.Callback() {
            override fun onStateChanged(call: Call, state: Int) = publish()
            override fun onDetailsChanged(call: Call, details: Call.Details) = publish()
            override fun onConferenceableCallsChanged(
                call: Call,
                conferenceableCalls: MutableList<Call>
            ) = publish()
            override fun onChildrenChanged(call: Call, children: MutableList<Call>) = publish()
            override fun onParentChanged(call: Call, parent: Call?) = publish()
            override fun onCallDestroyed(call: Call) = remove(call)
        }

        callbacksById[id] = callback
        runCatching { call.registerCallback(callback) }
        publish()
        return id
    }

    @Synchronized
    fun remove(call: Call) {
        val id = idsByCall.remove(call) ?: return
        callsById.remove(id)
        callbacksById.remove(id)?.let { callback ->
            runCatching { call.unregisterCallback(callback) }
        }
        publish()
    }

    @Synchronized
    fun idFor(call: Call): Int? = idsByCall[call]

    fun availablePhoneAccountOptions(): List<PhoneAccountOption> {
        val service = inCallService ?: return emptyList()
        return runCatching {
            val manager = service.getSystemService(android.telecom.TelecomManager::class.java)
            manager.callCapablePhoneAccounts.mapNotNull { handle ->
                val account = manager.getPhoneAccount(handle) ?: return@mapNotNull null
                PhoneAccountOption(
                    id = "${handle.componentName.flattenToString()}|${handle.id}",
                    label = account.label?.toString()?.takeIf { it.isNotBlank() } ?: "SIM / calling account",
                    description = account.shortDescription?.toString()?.takeIf { it.isNotBlank() }
                )
            }
        }.getOrDefault(emptyList())
    }

    fun selectPhoneAccount(callId: Int, accountKey: String) {
        val call = find(callId)?.takeIf { stateOf(it) == Call.STATE_SELECT_PHONE_ACCOUNT } ?: return
        val service = inCallService ?: return
        runCatching {
            val manager = service.getSystemService(android.telecom.TelecomManager::class.java)
            val handle = manager.callCapablePhoneAccounts.firstOrNull {
                "${it.componentName.flattenToString()}|${it.id}" == accountKey
            } ?: return
            call.phoneAccountSelected(handle, false)
        }
    }

    @Synchronized
    fun ringingCallIds(): List<Int> =
        callsById.mapNotNull { (id, call) ->
            id.takeIf { stateOf(call) == Call.STATE_RINGING }
        }

    @Synchronized
    fun updateCanAddCall(canAddCall: Boolean) {
        mutableAudio.value = mutableAudio.value.copy(canAddCall = canAddCall)
    }

    fun updateLegacyAudioState(state: CallAudioState?) {
        if (state == null) return
        mutableAudio.value = mutableAudio.value.copy(
            muted = state.isMuted,
            legacyRoute = state.route,
            endpointType = null,
            endpointName = null
        )
    }

    fun updateMuteState(muted: Boolean) {
        mutableAudio.value = mutableAudio.value.copy(muted = muted)
    }

    @Synchronized
    fun updateAvailableEndpoints(endpoints: List<CallEndpoint>) {
        availableEndpoints = endpoints.toList()
    }

    fun updateCurrentEndpoint(endpoint: CallEndpoint) {
        mutableAudio.value = mutableAudio.value.copy(
            endpointType = endpoint.endpointType,
            endpointName = endpoint.endpointName.toString()
        )
    }

    @Synchronized
    private fun publish() {
        val activeCall = callsById.values.firstOrNull { stateOf(it) == Call.STATE_ACTIVE }
        val holdingCall = callsById.values.firstOrNull { stateOf(it) == Call.STATE_HOLDING }
        val canMerge = activeCall != null &&
            holdingCall != null &&
            runCatching { activeCall.conferenceableCalls.any { it === holdingCall } }.getOrDefault(false)

        mutableCalls.value = callsById.map { (id, call) ->
            val details = runCatching { call.details }.getOrNull()
            val handle = details?.handle?.schemeSpecificPart.orEmpty()
            val callerName = details?.callerDisplayName?.toString()
                ?.takeIf { it.isNotBlank() }

            CallUiItem(
                id = id,
                number = handle,
                displayName = callerName ?: handle.ifBlank { "Unknown caller" },
                // Call.Details.state was added after our minimum API; stateOf() falls back
                // to the legacy Call.state getter on older Android releases.
                state = stateOf(call),
                connectTimeMillis = details?.connectTimeMillis ?: 0L,
                canHold = details != null &&
                    details.callCapabilities and Call.Details.CAPABILITY_HOLD != 0,
                isConference = runCatching { call.children.isNotEmpty() }.getOrDefault(false),
                isVideoCall = (details?.videoState ?: 0) != 0,
                canMergeWithOtherCall = canMerge
            )
        }
    }

    private fun find(id: Int): Call? = synchronized(this) { callsById[id] }

    fun answer(id: Int) {
        find(id)?.takeIf { stateOf(it) == Call.STATE_RINGING }
            ?.let { call -> runCatching { call.answer(call.details?.videoState ?: 0) } }
    }

    fun reject(id: Int) {
        find(id)?.takeIf { stateOf(it) == Call.STATE_RINGING }
            ?.let { call -> runCatching { call.reject(false, null) } }
    }

    fun disconnect(id: Int) {
        find(id)?.takeIf {
            stateOf(it) != Call.STATE_DISCONNECTED && stateOf(it) != Call.STATE_DISCONNECTING
        }?.let { call -> runCatching { call.disconnect() } }
    }

    fun toggleHold(id: Int) {
        find(id)?.let { call ->
            if (!callHasHoldCapability(call)) return
            runCatching {
                if (stateOf(call) == Call.STATE_HOLDING) call.unhold()
                else if (stateOf(call) == Call.STATE_ACTIVE) call.hold()
            }
        }
    }

    fun selectCall(id: Int) {
        find(id)?.let { call ->
            when (stateOf(call)) {
                Call.STATE_RINGING -> answer(id)
                Call.STATE_HOLDING -> runCatching { call.unhold() }
            }
        }
    }

    fun playDtmf(id: Int, digit: Char, pressed: Boolean) {
        if (digit !in "0123456789*#") return
        find(id)?.let { call ->
            runCatching {
                if (pressed) {
                    if (stateOf(call) == Call.STATE_ACTIVE) call.playDtmfTone(digit)
                } else {
                    // Always stop an outstanding tone, even if Telecom has already moved
                    // the call from ACTIVE into DISCONNECTING/HOLDING.
                    call.stopDtmfTone()
                }
            }
        }
    }

    @Synchronized
    fun mergeCalls() {
        val active = callsById.values.firstOrNull { stateOf(it) == Call.STATE_ACTIVE } ?: return
        val held = callsById.values.firstOrNull { stateOf(it) == Call.STATE_HOLDING } ?: return
        if (active.conferenceableCalls.any { it === held }) {
            runCatching { active.conference(held) }
        }
    }

    fun setMuted(muted: Boolean) {
        inCallService?.let { service -> runCatching { service.setMuted(muted) } }
    }

    fun cycleAudioRoute() {
        val service = inCallService ?: return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val endpoints = synchronized(this) { availableEndpoints.toList() }
            if (endpoints.size < 2) return

            val currentType = mutableAudio.value.endpointType
            val currentIndex = endpoints.indexOfFirst { it.endpointType == currentType }
            val next = endpoints[(currentIndex + 1).mod(endpoints.size)]

            runCatching {
                service.requestCallEndpointChange(
                    next,
                    service.mainExecutor,
                    object : OutcomeReceiver<Void?, CallEndpointException> {
                        override fun onResult(result: Void?) = Unit
                        override fun onError(error: CallEndpointException) = Unit
                    }
                )
            }
            return
        }

        @Suppress("DEPRECATION")
        val state = service.callAudioState ?: return
        val routes = listOf(
            CallAudioState.ROUTE_BLUETOOTH,
            CallAudioState.ROUTE_WIRED_HEADSET,
            CallAudioState.ROUTE_SPEAKER,
            CallAudioState.ROUTE_EARPIECE
        ).filter { route -> state.supportedRouteMask and route != 0 }

        if (routes.size < 2) return
        val currentIndex = routes.indexOf(state.route)
        val nextRoute = routes[(currentIndex + 1).mod(routes.size)]
        @Suppress("DEPRECATION")
        runCatching { service.setAudioRoute(nextRoute) }
    }

    private fun stateOf(call: Call): Int =
        runCatching { call.details?.state ?: call.state }.getOrDefault(Call.STATE_DISCONNECTED)

    private fun callHasHoldCapability(call: Call): Boolean {
        val details = runCatching { call.details }.getOrNull() ?: return false
        return details.callCapabilities and Call.Details.CAPABILITY_HOLD != 0
    }
}
