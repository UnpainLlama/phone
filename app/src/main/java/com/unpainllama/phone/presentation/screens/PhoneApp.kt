package com.unpainllama.phone.presentation.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.unpainllama.phone.presentation.navigation.PhoneTab
import com.unpainllama.phone.presentation.theme.PhoneGreen
import com.unpainllama.phone.presentation.viewmodel.PhoneUiState
import com.unpainllama.phone.presentation.viewmodel.PhoneViewModel

@Composable
fun PhoneApp(
    viewModel: PhoneViewModel,
    onDial: (String) -> Unit,
    onPickContact: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            PhoneBottomBar(
                selectedTab = state.selectedTab,
                onSelectTab = viewModel::selectTab
            )
        }
    ) { contentPadding ->
        when (state.selectedTab) {
            PhoneTab.Recents -> RecentsScreen(
                modifier = Modifier.padding(contentPadding),
                onOpenKeypad = { viewModel.selectTab(PhoneTab.Keypad) }
            )
            PhoneTab.Contacts -> ContactsScreen(
                modifier = Modifier.padding(contentPadding),
                onPickContact = onPickContact
            )
            PhoneTab.Keypad -> KeypadScreen(
                state = state,
                modifier = Modifier.padding(contentPadding),
                onKeyPress = viewModel::appendKey,
                onDelete = viewModel::deleteLastCharacter,
                onClear = viewModel::clearNumber,
                onCall = { viewModel.requestDial()?.let(onDial) }
            )
        }
    }
}

@Composable
private fun PhoneBottomBar(
    selectedTab: PhoneTab,
    onSelectTab: (PhoneTab) -> Unit
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp
    ) {
        PhoneTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = selectedTab == tab,
                onClick = { onSelectTab(tab) },
                icon = {
                    Text(
                        text = tab.symbol,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium
                    )
                },
                label = {
                    Text(text = tab.title, fontSize = 11.sp)
                },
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
private fun RecentsScreen(
    modifier: Modifier = Modifier,
    onOpenKeypad: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Recents",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Call history is not connected in this version.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(20.dp))
        TextButton(onClick = onOpenKeypad) {
            Text("Open keypad")
        }
    }
}

@Composable
private fun ContactsScreen(
    modifier: Modifier = Modifier,
    onPickContact: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Contacts",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Choose a phone number from your device contacts.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(22.dp))
        Button(
            onClick = onPickContact,
            colors = ButtonDefaults.buttonColors(
                containerColor = PhoneGreen,
                contentColor = Color.White
            )
        ) {
            Text("Choose contact")
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Only the contact you select is shared with Phone.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun KeypadScreen(
    state: PhoneUiState,
    modifier: Modifier = Modifier,
    onKeyPress: (String) -> Unit,
    onDelete: () -> Unit,
    onClear: () -> Unit,
    onCall: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Keypad",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = state.number.ifEmpty { "Enter number" },
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Normal,
                    color = if (state.number.isEmpty()) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onClear,
                        enabled = state.number.isNotEmpty()
                    ) {
                        Text("Clear")
                    }
                    TextButton(
                        onClick = onDelete,
                        enabled = state.number.isNotEmpty()
                    ) {
                        Text("Delete")
                    }
                }
                if (state.errorMessage != null) {
                    Text(
                        text = state.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            KEYPAD_ROWS.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(
                        14.dp,
                        Alignment.CenterHorizontally
                    )
                ) {
                    row.forEach { key ->
                        KeypadKey(
                            number = key.number,
                            letters = key.letters,
                            onClick = { onKeyPress(key.number) },
                            onLongClick = if (key.number == "0") {
                                { onKeyPress("+") }
                            } else {
                                null
                            }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Button(
            onClick = onCall,
            enabled = state.canDial,
            modifier = Modifier
                .size(64.dp)
                .semantics(mergeDescendants = true) {
                    contentDescription = "Call"
                },
            shape = CircleShape,
            contentPadding = PaddingValues(0.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PhoneGreen,
                contentColor = Color.White,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        ) {
            Text(text = "☎", fontSize = 27.sp)
        }
        Spacer(Modifier.height(8.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KeypadKey(
    number: String,
    letters: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?
) {
    Box(
        modifier = Modifier
            .size(68.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .combinedClickable(
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .semantics {
                contentDescription = number
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = number,
                fontSize = 27.sp,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (letters.isNotEmpty()) {
                Text(
                    text = letters,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else if (number == "0") {
                Text(
                    text = "+",
                    fontSize = 8.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private data class KeypadKeySpec(
    val number: String,
    val letters: String
)

private val KEYPAD_ROWS = listOf(
    listOf(KeypadKeySpec("1", ""), KeypadKeySpec("2", "ABC"), KeypadKeySpec("3", "DEF")),
    listOf(KeypadKeySpec("4", "GHI"), KeypadKeySpec("5", "JKL"), KeypadKeySpec("6", "MNO")),
    listOf(KeypadKeySpec("7", "PQRS"), KeypadKeySpec("8", "TUV"), KeypadKeySpec("9", "WXYZ")),
    listOf(KeypadKeySpec("*", ""), KeypadKeySpec("0", "+"), KeypadKeySpec("#", ""))
)
