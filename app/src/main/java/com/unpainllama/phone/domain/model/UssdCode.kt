package com.unpainllama.phone.domain.model

/**
 * Recognizes ordinary network USSD requests for TelephonyManager.sendUssdRequest.
 *
 * MMI/supplementary-service strings (*#06#, *31#, **21*...) are left to Android Telecom
 * so the platform's dialler/telephony implementation can apply its confirmation rules.
 */
data class UssdCode private constructor(val value: String) {
    companion object {
        private val TELECOM_MMI_SERVICE_CODES = setOf(
            "21", "61", "62", "67", "002", "004", "30", "31", "76", "43"
        )

        fun parse(raw: String): UssdCode? {
            val code = raw.trim()
            if (code.length !in 3..40) return null
            if (code.first() != '*' || code.last() != '#') return null
            if (code.startsWith("*#") || code.startsWith("**")) return null
            if (code.count { it == '#' } != 1) return null
            if (code.any { it !in '0'..'9' && it != '*' && it != '#' }) return null

            val serviceCode = code.drop(1).takeWhile { it in '0'..'9' }
            if (serviceCode in TELECOM_MMI_SERVICE_CODES) return null

            if (code.drop(1).dropLast(1).none { it in '0'..'9' }) return null
            return UssdCode(code)
        }
    }
}
