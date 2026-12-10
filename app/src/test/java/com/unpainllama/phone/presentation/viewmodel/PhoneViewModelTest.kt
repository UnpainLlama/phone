package com.unpainllama.phone.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.unpainllama.phone.presentation.navigation.PhoneTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneViewModelTest {

    @Test
    fun keypadInputUpdatesObservableStateAndSavedState() {
        val savedState = SavedStateHandle()
        val viewModel = PhoneViewModel(savedState)

        viewModel.appendKey("1")
        viewModel.appendKey("2")
        viewModel.appendKey("3")

        assertEquals("123", viewModel.uiState.value.number)
        assertEquals("123", savedState.get<String>("dial_number"))
        assertTrue(viewModel.uiState.value.canDial)
    }

    @Test
    fun requestDialReturnsNormalizedNumber() {
        val viewModel = PhoneViewModel(SavedStateHandle())
        viewModel.onContactPicked("+1 (555) 123-4567")

        assertEquals("+15551234567", viewModel.requestDial())
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun invalidNumberDoesNotProduceDialRequest() {
        val viewModel = PhoneViewModel(SavedStateHandle())

        assertNull(viewModel.requestDial())
        assertFalse(viewModel.uiState.value.canDial)
        assertEquals("Enter a valid phone number.", viewModel.uiState.value.errorMessage)
    }

    @Test
    fun processRecreationRestoresNumberAndSelectedTab() {
        val savedState = SavedStateHandle()
        val firstViewModel = PhoneViewModel(savedState)
        firstViewModel.appendKey("9")
        firstViewModel.selectTab(PhoneTab.Contacts)

        val recreatedViewModel = PhoneViewModel(savedState)

        assertEquals("9", recreatedViewModel.uiState.value.number)
        assertEquals(PhoneTab.Contacts, recreatedViewModel.uiState.value.selectedTab)
    }

    @Test
    fun selectedContactReturnsUserToKeypad() {
        val viewModel = PhoneViewModel(SavedStateHandle())
        viewModel.selectTab(PhoneTab.Contacts)

        viewModel.onContactPicked("021 555 0199")

        assertEquals(PhoneTab.Keypad, viewModel.uiState.value.selectedTab)
        assertEquals("0215550199", viewModel.uiState.value.number)
    }

    @Test
    fun invalidContactDoesNotReplacePreviousNumber() {
        val viewModel = PhoneViewModel(SavedStateHandle())
        viewModel.appendKey("4")

        viewModel.onContactPicked("not a number")

        assertEquals("4", viewModel.uiState.value.number)
        assertTrue(viewModel.uiState.value.errorMessage != null)
    }

    @Test
    fun ussdRequestDisplaysNetworkResponseAndCanBeDismissed() {
        val viewModel = PhoneViewModel(SavedStateHandle())
        viewModel.onUssdStarted("*123#")
        assertTrue(viewModel.ussdUiState.value.isLoading)

        viewModel.onUssdResponse("*123#", "Your balance is 50")

        assertEquals("Your balance is 50", viewModel.ussdUiState.value.response)
        assertFalse(viewModel.ussdUiState.value.isLoading)

        viewModel.dismissUssd()
        assertEquals("", viewModel.ussdUiState.value.code)
    }

    @Test
    fun lateUssdResponseDoesNotReopenDismissedDialog() {
        val viewModel = PhoneViewModel(SavedStateHandle())
        viewModel.onUssdStarted("*123#")
        viewModel.dismissUssd()

        viewModel.onUssdResponse("*123#", "Late response")

        assertEquals("", viewModel.ussdUiState.value.code)
        assertNull(viewModel.ussdUiState.value.response)
    }

    @Test
    fun deleteRemovesOnlyLastCharacter() {
        val viewModel = PhoneViewModel(SavedStateHandle())
        viewModel.appendKey("1")
        viewModel.appendKey("2")
        viewModel.deleteLastCharacter()

        assertEquals("1", viewModel.uiState.value.number)
    }
}
