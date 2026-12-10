package com.unpainllama.phone.presentation.screens

import android.provider.CallLog
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.unpainllama.phone.data.PhoneCallLogEntry
import com.unpainllama.phone.data.PhoneContact
import com.unpainllama.phone.data.PhoneDataRepository
import com.unpainllama.phone.presentation.navigation.PhoneTab
import com.unpainllama.phone.presentation.theme.PhoneGreen
import com.unpainllama.phone.presentation.viewmodel.PhoneUiState
import com.unpainllama.phone.presentation.viewmodel.PhoneViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PhoneApp(
    viewModel: PhoneViewModel,
    isDefaultDialer: Boolean,
    canReadContacts: Boolean,
    canReadCallLog: Boolean,
    refreshDataToken: Int,
    onDial: (String) -> Unit,
    onRequestDefaultDialer: () -> Unit,
    onRequestDataAccess: () -> Unit,
    onAddContact: () -> Unit,
    onSendMessage: (String) -> Unit,
    onOpenVoicemail: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val ussdState by viewModel.ussdUiState.collectAsStateWithLifecycle()
    val callLogPermissionGranted = isDefaultDialer && canReadCallLog
    val context = LocalContext.current
    var contacts by remember { mutableStateOf(emptyList<PhoneContact>()) }
    var recentCalls by remember { mutableStateOf(emptyList<PhoneCallLogEntry>()) }
    var favorites by remember { mutableStateOf(emptySet<String>()) }
    var missedOnly by remember { mutableStateOf(false) }
    var selectedCall by remember { mutableStateOf<PhoneCallLogEntry?>(null) }

    LaunchedEffect(canReadContacts, refreshDataToken) {
        contacts = if (canReadContacts) {
            withContext(Dispatchers.IO) {
                runCatching { PhoneDataRepository.loadContacts(context) }.getOrDefault(emptyList())
            }
        } else emptyList()
        favorites = withContext(Dispatchers.IO) { PhoneDataRepository.favoriteKeys(context) }
    }
    LaunchedEffect(callLogPermissionGranted, missedOnly, state.selectedTab, refreshDataToken) {
        if (callLogPermissionGranted &&
            (state.selectedTab == PhoneTab.Recents || state.selectedTab == PhoneTab.Voicemail)
        ) {
            recentCalls = withContext(Dispatchers.IO) {
                runCatching {
                    PhoneDataRepository.loadCallLog(
                        context,
                        missedOnly = state.selectedTab == PhoneTab.Recents && missedOnly
                    )
                }.getOrDefault(emptyList())
            }
        } else if (!callLogPermissionGranted) {
            recentCalls = emptyList()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            PhoneBottomBar(selectedTab = state.selectedTab, onSelectTab = viewModel::selectTab)
        }
    ) { contentPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(contentPadding)) {
            if (!isDefaultDialer) RoleBanner(onClick = onRequestDefaultDialer)
            when (state.selectedTab) {
                PhoneTab.Favorites -> FavoritesScreen(
                    contacts = contacts.filter { it.favoriteKey in favorites }
                        .distinctBy { it.favoriteKey },
                    hasPermission = canReadContacts,
                    onRequestAccess = onRequestDataAccess,
                    onCall = onDial,
                    onMessage = onSendMessage,
                    onToggleFavorite = { favorites = PhoneDataRepository.toggleFavorite(context, it) }
                )
                PhoneTab.Recents -> RecentsScreen(
                    calls = recentCalls,
                    hasPermission = callLogPermissionGranted,
                    isDefaultDialer = isDefaultDialer,
                    missedOnly = missedOnly,
                    onFilterChange = { missedOnly = it },
                    onRequestAccess = onRequestDataAccess,
                    onRequestDefaultDialer = onRequestDefaultDialer,
                    onCall = onDial,
                    onShowDetails = { selectedCall = it }
                )
                PhoneTab.Contacts -> ContactsScreen(
                    contacts = contacts,
                    favorites = favorites,
                    hasPermission = canReadContacts,
                    onRequestAccess = onRequestDataAccess,
                    onAddContact = onAddContact,
                    onCall = onDial,
                    onMessage = onSendMessage,
                    onToggleFavorite = { favorites = PhoneDataRepository.toggleFavorite(context, it) }
                )
                PhoneTab.Keypad -> KeypadScreen(
                    state = state,
                    onKeyPress = viewModel::appendKey,
                    onDelete = viewModel::deleteLastCharacter,
                    onClear = viewModel::clearNumber,
                    onCall = { viewModel.requestDial()?.let(onDial) }
                )
                PhoneTab.Voicemail -> VoicemailScreen(
                    calls = recentCalls.filter { it.type == CallLog.Calls.VOICEMAIL_TYPE },
                    hasPermission = callLogPermissionGranted,
                    isDefaultDialer = isDefaultDialer,
                    onRequestAccess = onRequestDataAccess,
                    onRequestDefaultDialer = onRequestDefaultDialer,
                    onCall = onDial,
                    onPlay = onOpenVoicemail
                )
            }
        }
    }

    selectedCall?.let { entry ->
        CallDetailsDialog(
            entry = entry,
            onDismiss = { selectedCall = null },
            onCall = { selectedCall = null; onDial(entry.number) },
            onMessage = { selectedCall = null; onSendMessage(entry.number) }
        )
    }

    if (ussdState.code.isNotBlank()) {
        AlertDialog(
            onDismissRequest = viewModel::dismissUssd,
            title = { Text("USSD") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(ussdState.code, fontWeight = FontWeight.Medium)
                    when {
                        ussdState.isLoading -> {
                            CircularProgressIndicator()
                            Text("Waiting for your mobile network…")
                        }
                        ussdState.error != null -> Text(
                            ussdState.error.orEmpty(),
                            color = MaterialTheme.colorScheme.error
                        )
                        else -> Text(
                            ussdState.response?.takeIf { it.isNotBlank() }
                                ?: "The network returned an empty response."
                        )
                    }
                    Text(
                        "USSD is sent using Android's default mobile subscription.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::dismissUssd) { Text("Done", color = PhoneGreen) }
            }
        )
    }
}

@Composable
private fun PhoneBottomBar(selectedTab: PhoneTab, onSelectTab: (PhoneTab) -> Unit) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
        PhoneTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = selectedTab == tab,
                onClick = { onSelectTab(tab) },
                icon = { Text(tab.symbol, fontSize = 19.sp, fontWeight = FontWeight.Medium) },
                label = { Text(tab.title, fontSize = 10.sp, maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = PhoneGreen,
                    selectedTextColor = PhoneGreen,
                    indicatorColor = MaterialTheme.colorScheme.surfaceVariant,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

@Composable
private fun RoleBanner(onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            "Set Phone as default to manage incoming and active calls.",
            modifier = Modifier.weight(1f),
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        TextButton(onClick = onClick) { Text("Set default", color = PhoneGreen) }
    }
}

@Composable
private fun ScreenHeader(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 22.dp, end = 16.dp, top = 16.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        if (action != null && onAction != null) TextButton(onClick = onAction) { Text(action, color = PhoneGreen) }
    }
}

@Composable
private fun PermissionMessage(message: String, onRequestAccess: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(14.dp))
        Button(onClick = onRequestAccess, colors = ButtonDefaults.buttonColors(containerColor = PhoneGreen)) {
            Text("Allow access", color = Color.White)
        }
    }
}

@Composable
private fun FavoritesScreen(
    contacts: List<PhoneContact>,
    hasPermission: Boolean,
    onRequestAccess: () -> Unit,
    onCall: (String) -> Unit,
    onMessage: (String) -> Unit,
    onToggleFavorite: (PhoneContact) -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Favorites")
        if (!hasPermission) PermissionMessage("Allow Contacts access to build your favorites.", onRequestAccess)
        else if (contacts.isEmpty()) EmptyState("No favorites yet", "Add people from Contacts using the star control.")
        else LazyColumn(contentPadding = PaddingValues(bottom = 18.dp)) {
            items(contacts, key = { it.rowKey }) { contact ->
                ContactRow(contact, true, { onCall(contact.number) }, { onMessage(contact.number) }) { onToggleFavorite(contact) }
            }
        }
    }
}

@Composable
private fun RecentsScreen(
    calls: List<PhoneCallLogEntry>,
    hasPermission: Boolean,
    isDefaultDialer: Boolean,
    missedOnly: Boolean,
    onFilterChange: (Boolean) -> Unit,
    onRequestAccess: () -> Unit,
    onRequestDefaultDialer: () -> Unit,
    onCall: (String) -> Unit,
    onShowDetails: (PhoneCallLogEntry) -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Recents")
        Row(modifier = Modifier.padding(horizontal = 22.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip("All", !missedOnly) { onFilterChange(false) }
            FilterChip("Missed", missedOnly) { onFilterChange(true) }
        }
        if (!hasPermission) PermissionMessage(
            if (isDefaultDialer) "Allow call history access to display recent calls." else "Set Phone as default to access recent call history.",
            if (isDefaultDialer) onRequestAccess else onRequestDefaultDialer
        )
        else if (calls.isEmpty()) EmptyState("No recent calls", "Calls will appear here after they are placed or received.")
        else LazyColumn(contentPadding = PaddingValues(top = 8.dp, bottom = 18.dp)) {
            items(calls, key = { it.id }) { entry ->
                RecentCallRow(
                    entry,
                    { if (entry.number.isNotBlank()) onCall(entry.number) },
                    { onShowDetails(entry) }
                )
            }
        }
    }
}

@Composable
private fun FilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.background
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RecentCallRow(entry: PhoneCallLogEntry, onCall: () -> Unit, onDetails: () -> Unit) {
    val missed = entry.type == CallLog.Calls.MISSED_TYPE ||
        entry.type == CallLog.Calls.REJECTED_TYPE || entry.type == CallLog.Calls.BLOCKED_TYPE
    Row(
        modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onCall, onLongClick = onDetails).padding(horizontal = 22.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ContactAvatar(entry.displayName)
        Column(modifier = Modifier.weight(1f).padding(start = 14.dp)) {
            Text(
                entry.displayName,
                fontWeight = FontWeight.Medium,
                color = if (missed) Color(0xFFE5484D) else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                callTypeLabel(entry.type) + " · " + entry.relativeDate,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1
            )
        }
        TextButton(onClick = onCall, enabled = entry.number.isNotBlank()) { Text("☎", color = PhoneGreen, fontSize = 20.sp) }
        TextButton(onClick = onDetails) { Text("i", color = PhoneGreen, fontSize = 18.sp) }
    }
    Hairline()
}

@Composable
private fun ContactsScreen(
    contacts: List<PhoneContact>,
    favorites: Set<String>,
    hasPermission: Boolean,
    onRequestAccess: () -> Unit,
    onAddContact: () -> Unit,
    onCall: (String) -> Unit,
    onMessage: (String) -> Unit,
    onToggleFavorite: (PhoneContact) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(contacts, query) {
        if (query.isBlank()) contacts
        else contacts.filter { it.name.contains(query, ignoreCase = true) || it.number.contains(query, ignoreCase = true) }
    }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Contacts", "+ Add", onAddContact)
        if (!hasPermission) PermissionMessage("Allow Contacts access to browse and search your address book.", onRequestAccess)
        else {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                placeholder = { Text("Search") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )
            if (filtered.isEmpty()) EmptyState("No contacts found", "Try another name or number.")
            else LazyColumn(contentPadding = PaddingValues(top = 8.dp, bottom = 20.dp)) {
                items(filtered, key = { it.rowKey }) { contact ->
                    ContactRow(
                        contact,
                        contact.favoriteKey in favorites,
                        { onCall(contact.number) },
                        { onMessage(contact.number) },
                        { onToggleFavorite(contact) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ContactRow(
    contact: PhoneContact,
    favorite: Boolean,
    onCall: () -> Unit,
    onMessage: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ContactAvatar(contact.name)
        Column(modifier = Modifier.weight(1f).padding(start = 13.dp)) {
            Text(contact.name.ifBlank { contact.number }, fontWeight = FontWeight.Medium, maxLines = 1)
            Text(contact.number, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1)
        }
        TextButton(onClick = onToggleFavorite) { Text(if (favorite) "★" else "☆", color = PhoneGreen, fontSize = 22.sp) }
        TextButton(onClick = onMessage) { Text("Message", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp) }
        TextButton(onClick = onCall) { Text("☎", color = PhoneGreen, fontSize = 19.sp) }
    }
    Hairline()
}

@Composable
private fun VoicemailScreen(
    calls: List<PhoneCallLogEntry>,
    hasPermission: Boolean,
    isDefaultDialer: Boolean,
    onRequestAccess: () -> Unit,
    onRequestDefaultDialer: () -> Unit,
    onCall: (String) -> Unit,
    onPlay: (String) -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Voicemail")
        if (!hasPermission) PermissionMessage(
            if (isDefaultDialer) "Allow call history access to check for voicemail entries." else "Set Phone as default to check for voicemail entries.",
            if (isDefaultDialer) onRequestAccess else onRequestDefaultDialer
        )
        else if (calls.isEmpty()) EmptyState(
            "No voicemail messages",
            "Voicemail is provided by your carrier. Messages appear here when the phone system exposes them in the call log."
        )
        else LazyColumn(contentPadding = PaddingValues(bottom = 18.dp)) {
            items(calls, key = { it.id }) { entry ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ContactAvatar(entry.displayName)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(entry.displayName, fontWeight = FontWeight.Medium)
                        Text(entry.relativeDate.toString(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(PhoneDataRepository.formatDuration(entry.durationSeconds), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (!entry.voicemailUri.isNullOrBlank()) TextButton(onClick = { onPlay(entry.voicemailUri) }) { Text("Play", color = PhoneGreen) }
                    TextButton(onClick = { if (entry.number.isNotBlank()) onCall(entry.number) }) { Text("☎", color = PhoneGreen) }
                }
                Hairline()
            }
        }
    }
}

@Composable
private fun KeypadScreen(
    state: PhoneUiState,
    onKeyPress: (String) -> Unit,
    onDelete: () -> Unit,
    onClear: () -> Unit,
    onCall: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        ScreenHeader("Keypad")
        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    state.number.ifEmpty { "Enter number" },
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Normal,
                    color = if (state.number.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextButton(onClick = onClear, enabled = state.number.isNotEmpty()) { Text("Clear") }
                    TextButton(onClick = onDelete, enabled = state.number.isNotEmpty()) { Text("Delete") }
                }
                state.errorMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            KEYPAD_ROWS.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally), modifier = Modifier.fillMaxWidth()) {
                    row.forEach { key ->
                        KeypadKey(
                            key.number,
                            key.letters,
                            { onKeyPress(key.number) },
                            if (key.number == "0") ({ onKeyPress("+") }) else null
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onCall,
            enabled = state.canDial,
            modifier = Modifier.size(66.dp).semantics(mergeDescendants = true) { contentDescription = "Call" },
            shape = CircleShape,
            contentPadding = PaddingValues(0.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PhoneGreen,
                contentColor = Color.White,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        ) { Text("☎", fontSize = 27.sp) }
        Spacer(Modifier.height(6.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KeypadKey(number: String, letters: String, onClick: () -> Unit, onLongClick: (() -> Unit)?) {
    Box(
        modifier = Modifier.size(68.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)
            .combinedClickable(role = Role.Button, onClick = onClick, onLongClick = onLongClick)
            .semantics { contentDescription = number },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(number, fontSize = 27.sp, color = MaterialTheme.colorScheme.onSurface)
            Text(if (number == "0") "+" else letters, fontSize = 8.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ContactAvatar(name: String) {
    Box(modifier = Modifier.size(46.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
        Text(name.firstOrNull()?.uppercase() ?: "?", fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun EmptyState(title: String, message: String) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 34.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(title, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
        Spacer(Modifier.height(8.dp))
        Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Hairline() {
    Spacer(Modifier.fillMaxWidth().padding(start = 76.dp).height(0.5.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)))
}

@Composable
private fun CallDetailsDialog(
    entry: PhoneCallLogEntry,
    onDismiss: () -> Unit,
    onCall: () -> Unit,
    onMessage: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(entry.displayName) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(entry.number)
                Text(callTypeLabel(entry.type) + " · " + entry.relativeDate)
                Text("Duration: " + PhoneDataRepository.formatDuration(entry.durationSeconds))
            }
        },
        confirmButton = { TextButton(onClick = onCall) { Text("Call", color = PhoneGreen) } },
        dismissButton = {
            Row {
                TextButton(onClick = onMessage) { Text("Message") }
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}

private data class KeypadKeySpec(val number: String, val letters: String)

private val KEYPAD_ROWS = listOf(
    listOf(KeypadKeySpec("1", ""), KeypadKeySpec("2", "ABC"), KeypadKeySpec("3", "DEF")),
    listOf(KeypadKeySpec("4", "GHI"), KeypadKeySpec("5", "JKL"), KeypadKeySpec("6", "MNO")),
    listOf(KeypadKeySpec("7", "PQRS"), KeypadKeySpec("8", "TUV"), KeypadKeySpec("9", "WXYZ")),
    listOf(KeypadKeySpec("*", ""), KeypadKeySpec("0", "+"), KeypadKeySpec("#", ""))
)

private fun callTypeLabel(type: Int): String = when (type) {
    CallLog.Calls.OUTGOING_TYPE -> "Outgoing"
    CallLog.Calls.INCOMING_TYPE -> "Incoming"
    CallLog.Calls.MISSED_TYPE -> "Missed"
    CallLog.Calls.REJECTED_TYPE -> "Declined"
    CallLog.Calls.BLOCKED_TYPE -> "Blocked"
    CallLog.Calls.VOICEMAIL_TYPE -> "Voicemail"
    else -> "Call"
}
