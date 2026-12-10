package com.unpainllama.phone.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.unpainllama.phone.domain.model.DialNumber
import com.unpainllama.phone.presentation.navigation.PhoneTab
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PhoneUiState(
    val selectedTab: PhoneTab = PhoneTab.Keypad,
    val number: String = "",
    val errorMessage: String? = null
) {
    val canDial: Boolean
        get() = DialNumber.parse(number) != null
}

class PhoneViewModel(
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        PhoneUiState(
            selectedTab = savedStateHandle.get<String>(KEY_TAB)
                ?.let { savedTab -> PhoneTab.entries.firstOrNull { it.name == savedTab } }
                ?: PhoneTab.Keypad,
            number = savedStateHandle.get<String>(KEY_NUMBER).orEmpty()
        )
    )

    val uiState = _uiState.asStateFlow()

    fun selectTab(tab: PhoneTab) {
        publish(_uiState.value.copy(selectedTab = tab, errorMessage = null))
    }

    fun appendKey(key: String) {
        if (key.length != 1 || key !in ALLOWED_KEYPAD_CHARACTERS) return

        val current = _uiState.value
        if (current.number.length >= MAX_NUMBER_LENGTH) return
        if (key == "+" && current.number.isNotEmpty()) return

        publish(current.copy(number = current.number + key, errorMessage = null))
    }

    fun deleteLastCharacter() {
        val current = _uiState.value
        if (current.number.isEmpty()) return

        publish(current.copy(number = current.number.dropLast(1), errorMessage = null))
    }

    fun clearNumber() {
        publish(_uiState.value.copy(number = "", errorMessage = null))
    }

    fun onContactPicked(rawNumber: String) {
        val parsed = DialNumber.parse(rawNumber)
        if (parsed == null) {
            publish(_uiState.value.copy(errorMessage = INVALID_NUMBER_MESSAGE))
            return
        }

        publish(
            _uiState.value.copy(
                selectedTab = PhoneTab.Keypad,
                number = parsed.value,
                errorMessage = null
            )
        )
    }

    fun onContactPickFailed() {
        publish(
            _uiState.value.copy(
                errorMessage = "The selected contact did not contain a usable phone number."
            )
        )
    }

    fun requestDial(): String? {
        val parsed = DialNumber.parse(_uiState.value.number)
        if (parsed == null) {
            publish(_uiState.value.copy(errorMessage = INVALID_NUMBER_MESSAGE))
            return null
        }

        publish(_uiState.value.copy(errorMessage = null))
        return parsed.value
    }

    fun onDiallerUnavailable() {
        publish(
            _uiState.value.copy(
                errorMessage = "No system dialler is available on this device."
            )
        )
    }

    private fun publish(next: PhoneUiState) {
        _uiState.value = next
        savedStateHandle[KEY_TAB] = next.selectedTab.name
        savedStateHandle[KEY_NUMBER] = next.number
    }

    private companion object {
        const val KEY_TAB = "selected_tab"
        const val KEY_NUMBER = "dial_number"
        const val MAX_NUMBER_LENGTH = 32
        const val ALLOWED_KEYPAD_CHARACTERS = "0123456789*#+"
        const val INVALID_NUMBER_MESSAGE = "Enter a valid phone number."
    }
}
