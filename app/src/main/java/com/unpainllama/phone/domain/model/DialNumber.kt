package com.unpainllama.phone.domain.model

/**
 * A validated telephone string suitable for Android's system dialler.
 * Formatting separators are removed and unsupported characters are rejected.
 */
data class DialNumber private constructor(val value: String) {
    companion object {
        fun parse(raw: String): DialNumber? {
            val normalized = StringBuilder(raw.length)

            for (character in raw) {
                when {
                    character in '0'..'9' -> normalized.append(character)
                    character == '*' || character == '#' -> normalized.append(character)
                    character == '+' && normalized.isEmpty() -> normalized.append(character)
                    character.isWhitespace() ||
                        character == '-' ||
                        character == '(' ||
                        character == ')' ||
                        character == '.' -> Unit
                    else -> return null
                }
            }

            if (normalized.none { it in '0'..'9' }) return null
            return DialNumber(normalized.toString())
        }
    }
}
