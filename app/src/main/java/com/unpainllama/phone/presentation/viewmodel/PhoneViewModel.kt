package com.unpainllama.phone.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.unpainllama.phone.domain.model.DialNumber
import com.unpainllama.phone.presentation.navigation.PhoneTab
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PhoneUiState(
    val selectedTab: PhoneTab = PhoneTab.Recents,
    val number: String = "",
    val errorMessage: String? = null
) {
    val canDial: Boolean
        get() = DialNumber.parse(number) != null
}

data class UssdUiState(
    val code: String = "",
    val isLoading: Boolean = false,
    val response: String? = null,
    val error: String? = null
)

class PhoneViewModel(
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _ussdUiState = MutableStateFlow(UssdUiState())
    val ussdUiState = _ussdUiState.asStateFlow()

    fun onUssdStarted(code: String) {
        _ussdUiState.value = UssdUiState(code = code, isLoading = true)
    }

    fun onUssdResponse(code: String, response: String) {
        val current = _ussdUiState.value
        if (current.code == code && current.isLoading) {
            _ussdUiState.value = UssdUiState(code = code, response = response)
        }
    }

    fun onUssdError(code: String, error: String) {
        val current = _ussdUiState.value
        if (current.code == code && current.isLoading) {
            _ussdUiState.value = UssdUiState(code = code, error = error)
        }
    }

    fun dismissUssd() {
        _ussdUiState.value = UssdUiState()
    }

    private val _uiState = MutableStateFlow(
        PhoneUiState(
            selectedTab = savedStateHandle.get<String>(KEY_TAB)
                ?.let { savedTab -> PhoneTab.entries.firstOrNull { it.name == savedTab } }
                ?: PhoneTab.Recents,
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
        if (key == "+" && current.number.isNotEmpty() &&
            (current.number.last() != '*' || current.number.substringAfterLast('*').contains('+'))
        ) return
        publish(current.copy(number = current.number + key, errorMessage = null))
    }

    fun replaceNumber(raw: String) {
        val parsed = DialNumber.parse(raw)
        if (parsed == null) {
            publish(_uiState.value.copy(errorMessage = INVALID_NUMBER_MESSAGE))
        } else {
            publish(_uiState.value.copy(number = parsed.value, selectedTab = PhoneTab.Keypad, errorMessage = null))
        }
    }

    fun deleteLastCharacter() {
        val current = _uiState.value
        if (current.number.isEmpty()) return
        publish(current.copy(number = current.number.dropLast(1), errorMessage = null))
    }

    fun clearNumber() {
        publish(_uiState.value.copy(number = "", errorMessage = null))
    }

    fun onContactPicked(rawNumber: String) = replaceNumber(rawNumber)

    fun requestDial(): String? {
        val parsed = DialNumber.parse(_uiState.value.number)
        if (parsed == null) {
            publish(_uiState.value.copy(errorMessage = INVALID_NUMBER_MESSAGE))
            return null
        }
        publish(_uiState.value.copy(errorMessage = null))
        return parsed.value
    }

    fun showError(message: String) {
        publish(_uiState.value.copy(errorMessage = message))
    }

    private fun publish(next: PhoneUiState) {
        _uiState.value = next
        savedStateHandle[KEY_TAB] = next.selectedTab.name
        savedStateHandle[KEY_NUMBER] = next.number
    }

    private companion object {
        const val KEY_TAB = "selected_tab"
        const val KEY_NUMBER = "dial_number"
        const val MAX_NUMBER_LENGTH = 40
        const val ALLOWED_KEYPAD_CHARACTERS = "0123456789*#+"
        const val INVALID_NUMBER_MESSAGE = "Enter a valid phone number."
    }
}
