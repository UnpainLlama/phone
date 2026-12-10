package com.unpainllama.phone.domain.model

/**
 * Recognizes ordinary network USSD strings for the direct TelephonyManager API.
 *
 * Device-local MMI sequences such as *#06# and service-control sequences such as
 * **21*...# are deliberately left to Android Telecom, which understands those
 * supplementary-service forms and their confirmation semantics.
 */
data class UssdCode private constructor(val value: String) {
    companion object {
        fun parse(raw: String): UssdCode? {
            val code = raw.trim()
            if (code.length !in 3..40) return null
            if (code.first() != '*' && code.first() != '#') return null
            if (code.last() != '#') return null
            if (code.startsWith("*#") || code.startsWith("**")) return null
            if (code.count { it == '#' } != 1) return null
            if (code.any { it !in '0'..'9' && it != '*' && it != '#' }) return null
            if (code.drop(1).dropLast(1).none { it in '0'..'9' }) return null
            return UssdCode(code)
        }
    }
}
