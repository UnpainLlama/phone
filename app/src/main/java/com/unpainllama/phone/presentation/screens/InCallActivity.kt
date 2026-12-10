package com.unpainllama.phone.presentation.screens

import android.content.Intent
import android.os.Bundle
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.CallEndpoint
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unpainllama.phone.MainActivity
import com.unpainllama.phone.presentation.theme.PhoneGreen
import com.unpainllama.phone.presentation.theme.PhoneTheme
import com.unpainllama.phone.telecom.CallUiItem
import com.unpainllama.phone.telecom.TelecomCallStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class InCallActivity : ComponentActivity() {
    private var selectedCallId by mutableIntStateOf(-1)
    private var openDialpad by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        selectedCallId = intent.getIntExtra(EXTRA_CALL_ID, -1)
        openDialpad = intent.getBooleanExtra(EXTRA_SHOW_DIALPAD, false)

        if (consumeAction(intent)) {
            finish()
            return
        }

        setContent {
            PhoneTheme {
                val calls by TelecomCallStore.calls.collectAsState()
                val audio by TelecomCallStore.audio.collectAsState()
                var hasSeenCall by remember { mutableStateOf(calls.isNotEmpty()) }

                LaunchedEffect(calls, selectedCallId) {
                    if (calls.isNotEmpty()) {
                        hasSeenCall = true
                        if (calls.none { it.id == selectedCallId }) {
                            selectedCallId = calls.firstOrNull { it.state == Call.STATE_ACTIVE }?.id
                                ?: calls.first().id
                        }
                    } else if (hasSeenCall) {
                        finish()
                    }
                }

                val currentCall = calls.firstOrNull { it.id == selectedCallId }
                    ?: calls.firstOrNull { it.state != Call.STATE_DISCONNECTED }
                val otherCalls = calls.filter { it.id != currentCall?.id }
                val phoneAccounts = TelecomCallStore.availablePhoneAccountOptions()

                Surface(color = MaterialTheme.colorScheme.background) {
                    InCallScreen(
                        call = currentCall,
                        otherCalls = otherCalls,
                        audioMuted = audio.muted,
                        legacyAudioRoute = audio.legacyRoute,
                        endpointType = audio.endpointType,
                        canAddCall = audio.canAddCall,
                        phoneAccounts = phoneAccounts,
                        onSelectPhoneAccount = { accountId ->
                            currentCall?.let { TelecomCallStore.selectPhoneAccount(it.id, accountId) }
                        },
                        onAnswer = { currentCall?.let { TelecomCallStore.answer(it.id) } },
                        onDecline = { currentCall?.let { TelecomCallStore.reject(it.id) } },
                        onEnd = { currentCall?.let { TelecomCallStore.disconnect(it.id) } },
                        onMute = { TelecomCallStore.setMuted(!audio.muted) },
                        onAudio = TelecomCallStore::cycleAudioRoute,
                        onHold = { currentCall?.let { TelecomCallStore.toggleHold(it.id) } },
                        onDigit = { digit, pressed ->
                            currentCall?.let { TelecomCallStore.playDtmf(it.id, digit, pressed) }
                        },
                        onAddCall = {
                            startActivity(
                                Intent(this, MainActivity::class.java)
                                    .putExtra(MainActivity.EXTRA_OPEN_KEYPAD, true)
                                    .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                            )
                        },
                        onOpenContacts = {
                            startActivity(
                                Intent(this, MainActivity::class.java)
                                    .putExtra(MainActivity.EXTRA_OPEN_CONTACTS, true)
                                    .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                            )
                        },
                        onSelectCall = { id ->
                            selectedCallId = id
                            TelecomCallStore.selectCall(id)
                        },
                        onRejectOtherCall = TelecomCallStore::reject,
                        onMerge = TelecomCallStore::mergeCalls,
                        initialShowDialpad = openDialpad
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getIntExtra(EXTRA_CALL_ID, -1).takeIf { it >= 0 }?.let { selectedCallId = it }
        openDialpad = intent.getBooleanExtra(EXTRA_SHOW_DIALPAD, openDialpad)
        if (consumeAction(intent)) finish()
    }

    private fun consumeAction(intent: Intent?): Boolean {
        val callId = intent?.getIntExtra(EXTRA_CALL_ID, -1) ?: -1
        return when (intent?.action) {
            ACTION_ANSWER -> {
                TelecomCallStore.answer(callId)
                false
            }
            ACTION_REJECT -> {
                TelecomCallStore.reject(callId)
                true
            }
            else -> false
        }
    }

    companion object {
        const val EXTRA_CALL_ID = "call_id"
        const val EXTRA_SHOW_DIALPAD = "show_dialpad"
        const val ACTION_ANSWER = "com.unpainllama.phone.ANSWER"
        const val ACTION_REJECT = "com.unpainllama.phone.REJECT"
    }
}

@Composable
private fun InCallScreen(
    call: CallUiItem?,
    otherCalls: List<CallUiItem>,
    audioMuted: Boolean,
    legacyAudioRoute: Int,
    endpointType: Int?,
    canAddCall: Boolean,
    phoneAccounts: List<com.unpainllama.phone.telecom.PhoneAccountOption>,
    onSelectPhoneAccount: (String) -> Unit,
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    onEnd: () -> Unit,
    onMute: () -> Unit,
    onAudio: () -> Unit,
    onHold: () -> Unit,
    onDigit: (Char, Boolean) -> Unit,
    onAddCall: () -> Unit,
    onOpenContacts: () -> Unit,
    onSelectCall: (Int) -> Unit,
    onRejectOtherCall: (Int) -> Unit,
    onMerge: () -> Unit,
    initialShowDialpad: Boolean
) {
    var showKeypad by remember(initialShowDialpad) { mutableStateOf(initialShowDialpad) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(call?.id, call?.state) {
        while (call?.state == Call.STATE_ACTIVE || call?.state == Call.STATE_HOLDING) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }

    val stateText = callStateLabel(call?.state)
    val isRinging = call?.state == Call.STATE_RINGING
    val audioIsSpeaker = if (endpointType != null) {
        endpointType == CallEndpoint.TYPE_SPEAKER
    } else {
        legacyAudioRoute == CallAudioState.ROUTE_SPEAKER
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Phone", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.weight(1f))

        val name = call?.displayName ?: "Connecting call"
        Box(
            modifier = Modifier.size(112.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text(
                name.firstOrNull()?.uppercase() ?: "•",
                fontSize = 44.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Light
            )
        }

        Spacer(Modifier.height(24.dp))
        Text(name, fontSize = 27.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        if (!call?.number.isNullOrBlank() && call?.number != name) {
            Spacer(Modifier.height(6.dp))
            Text(call?.number.orEmpty(), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(10.dp))

        Text(
            if (call?.isVideoCall == true) "Video call · $stateText" else stateText,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 15.sp
        )

        if (otherCalls.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            otherCalls.forEach { other ->
                if (other.state == Call.STATE_RINGING) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Incoming call", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                            Text(other.displayName, fontWeight = FontWeight.Medium)
                        }
                        TextButton(onClick = { onRejectOtherCall(other.id) }) {
                            Text("Decline", color = Color(0xFFE5484D))
                        }
                        TextButton(onClick = { onSelectCall(other.id) }) {
                            Text("Answer", color = PhoneGreen)
                        }
                    }
                } else {
                    TextButton(onClick = { onSelectCall(other.id) }) {
                        Text("Other call: " + other.displayName + " · " + callStateLabel(other.state))
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))

        when (call?.state) {
            null -> Text("Waiting for Android Telecom…", color = MaterialTheme.colorScheme.onSurfaceVariant)

            Call.STATE_SELECT_PHONE_ACCOUNT -> {
                Text("Choose a SIM or calling account to place this call.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = {},
                    title = { Text("Choose calling account") },
                    text = {
                        if (phoneAccounts.isEmpty()) {
                            Text("No call-capable accounts are currently available.")
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                phoneAccounts.forEach { account ->
                                    TextButton(onClick = { onSelectPhoneAccount(account.id) }) {
                                        Column(horizontalAlignment = Alignment.Start) {
                                            Text(account.label)
                                            account.description?.let {
                                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = onEnd) {
                            Text("Cancel call", color = Color(0xFFE5484D))
                        }
                    }
                )
            }

            Call.STATE_RINGING -> {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CallActionButton("Decline", "×", Color(0xFFE5484D), onDecline)
                    CallActionButton("Answer", "☎", PhoneGreen, onAnswer)
                }
            }

            Call.STATE_ACTIVE, Call.STATE_HOLDING -> {
                if (showKeypad) {
                    InCallDialPad(onDigit = onDigit)
                    Spacer(Modifier.height(12.dp))
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            SmallCallControl("Mute", audioMuted, onMute)
                            SmallCallControl("Keypad", false, { showKeypad = true })
                            SmallCallControl(audioRouteLabel(legacyAudioRoute, endpointType), audioIsSpeaker, onAudio)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            SmallCallControl("Add call", false, onAddCall, enabled = canAddCall)
                            SmallCallControl(
                                if (call.state == Call.STATE_HOLDING) "Resume" else "Hold",
                                call.state == Call.STATE_HOLDING,
                                onHold,
                                enabled = call.canHold
                            )
                            SmallCallControl("Contacts", false, onOpenContacts)
                        }
                        if (call.canMergeWithOtherCall) {
                            TextButton(onClick = onMerge) { Text("Merge calls", color = PhoneGreen) }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }

                if (showKeypad) {
                    TextButton(onClick = { showKeypad = false }) { Text("Hide keypad") }
                    Spacer(Modifier.height(8.dp))
                }
                CallActionButton("End call", "×", Color(0xFFE5484D), onEnd)
            }

            Call.STATE_NEW, Call.STATE_CONNECTING, Call.STATE_DIALING, Call.STATE_PULLING_CALL -> {
                Text(stateText, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
                CallActionButton("Cancel call", "×", Color(0xFFE5484D), onEnd)
            }

            Call.STATE_AUDIO_PROCESSING, Call.STATE_SIMULATED_RINGING -> {
                Text(stateText, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
                CallActionButton("End call", "×", Color(0xFFE5484D), onEnd)
            }

            Call.STATE_DISCONNECTING -> Text(stateText, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Call.STATE_DISCONNECTED -> Text(stateText, color = MaterialTheme.colorScheme.onSurfaceVariant)
            else -> Text("Call status unavailable", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun CallActionButton(label: String, glyph: String, color: Color, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Button(
            onClick = onClick,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = color),
            modifier = Modifier.size(76.dp)
        ) {
            Text(glyph, fontSize = 27.sp)
        }
        Text(label, modifier = Modifier.padding(top = 6.dp), style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun SmallCallControl(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Button(
            onClick = onClick,
            enabled = enabled,
            shape = CircleShape,
            modifier = Modifier.size(68.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (selected) PhoneGreen else MaterialTheme.colorScheme.surfaceVariant,
                contentColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
            )
        ) {
            Text(label.take(1), fontSize = 23.sp, fontWeight = FontWeight.Medium)
        }
        Text(label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
private fun InCallDialPad(onDigit: (Char, Boolean) -> Unit) {
    val scope = rememberCoroutineScope()
    val dtmfMutex = remember { Mutex() }
    val rows = listOf("123", "456", "789", "*0#")
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                row.forEach { digit ->
                    Button(
                        onClick = {
                            scope.launch {
                                dtmfMutex.withLock {
                                    onDigit(digit, true)
                                    try {
                                        delay(120)
                                    } finally {
                                        onDigit(digit, false)
                                    }
                                }
                            }
                        },
                        modifier = Modifier.size(54.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) { Text(digit.toString(), fontSize = 20.sp) }
                }
            }
        }
    }
}

private fun callStateLabel(state: Int?): String = when (state) {
    Call.STATE_NEW -> "Preparing call…"
    Call.STATE_CONNECTING -> "Connecting…"
    Call.STATE_DIALING -> "Calling…"
    Call.STATE_SELECT_PHONE_ACCOUNT -> "Choose SIM / calling account"
    Call.STATE_RINGING -> "Incoming call"
    Call.STATE_ACTIVE -> "Connected"
    Call.STATE_HOLDING -> "On hold"
    Call.STATE_DISCONNECTING -> "Ending call…"
    Call.STATE_DISCONNECTED -> "Call ended"
    Call.STATE_PULLING_CALL -> "Moving call to this device…"
    Call.STATE_AUDIO_PROCESSING -> "Call audio is being processed"
    Call.STATE_SIMULATED_RINGING -> "Call notification"
    else -> if (state == null) "Waiting for call…" else "Call status unavailable"
}

private fun audioRouteLabel(legacyRoute: Int, endpointType: Int?): String {
    if (endpointType != null) {
        return when (endpointType) {
            CallEndpoint.TYPE_BLUETOOTH -> "Bluetooth"
            CallEndpoint.TYPE_WIRED_HEADSET -> "Wired"
            CallEndpoint.TYPE_SPEAKER -> "Speaker"
            CallEndpoint.TYPE_STREAMING -> "External"
            CallEndpoint.TYPE_EARPIECE -> "Phone"
            else -> "Audio"
        }
    }
    return when (legacyRoute) {
        CallAudioState.ROUTE_BLUETOOTH -> "Bluetooth"
        CallAudioState.ROUTE_WIRED_HEADSET -> "Wired"
        CallAudioState.ROUTE_SPEAKER -> "Speaker"
        else -> "Phone"
    }
}

private fun formatElapsed(durationMillis: Long): String {
    val seconds = (durationMillis / 1000L).coerceAtLeast(0)
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
