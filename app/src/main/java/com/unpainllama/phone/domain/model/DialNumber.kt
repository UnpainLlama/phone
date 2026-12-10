package com.unpainllama.phone.domain.model

/**
 * A normalized dial string. Formatting is stripped, while service characters are retained.
 * A plus sign is allowed at the start of an international number or immediately after an
 * MMI field separator (*), e.g. **21*+27123456789#.
 */
data class DialNumber private constructor(val value: String) {
    companion object {
        fun parse(raw: String): DialNumber? {
            val normalized = StringBuilder(raw.length)

            for (character in raw) {
                when {
                    character in '0'..'9' -> normalized.append(character)
                    character == '*' || character == '#' -> normalized.append(character)
                    character == '+' -> {
                        val atStart = normalized.isEmpty()
                        val afterMmiSeparator = normalized.isNotEmpty() && normalized.last() == '*'
                        val currentFieldHasPlus = normalized.toString().substringAfterLast('*').contains('+')
                        if ((!atStart && !afterMmiSeparator) || currentFieldHasPlus) return null
                        normalized.append(character)
                    }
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
