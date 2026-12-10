package com.unpainllama.phone.presentation.navigation

enum class PhoneTab(
    val title: String,
    val symbol: String
) {
    Favorites("Favorites", "★"),
    Recents("Recents", "◷"),
    Contacts("Contacts", "●"),
    Keypad("Keypad", "▦"),
    Voicemail("Voicemail", "▣")
}
