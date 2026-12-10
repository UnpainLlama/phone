package com.unpainllama.phone.presentation

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import com.unpainllama.phone.presentation.screens.PhoneApp
import com.unpainllama.phone.presentation.navigation.PhoneTab
import com.unpainllama.phone.presentation.theme.PhoneTheme
import com.unpainllama.phone.presentation.viewmodel.PhoneViewModel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PhoneAppWorkflowTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun keypadNumberIsPassedToDiallerAction() {
        val viewModel = PhoneViewModel(SavedStateHandle())
        viewModel.selectTab(PhoneTab.Keypad)
        var requestedNumber: String? = null

        composeRule.setContent {
            PhoneTheme {
                PhoneApp(
                    viewModel = viewModel,
                    isDefaultDialer = false,
                    canReadContacts = false,
                    canReadCallLog = false,
                    refreshDataToken = 0,
                    onDial = { requestedNumber = it },
                    onRequestDefaultDialer = {},
                    onRequestDataAccess = {},
                    onAddContact = {},
                    onSendMessage = {},
                    onOpenVoicemail = {}
                )
            }
        }

        listOf("1", "2", "3").forEach { digit ->
            composeRule.onNodeWithContentDescription(digit).performClick()
        }
        composeRule.onNodeWithContentDescription("Call").performClick()

        composeRule.runOnIdle {
            assertEquals("123", requestedNumber)
        }
    }
}
