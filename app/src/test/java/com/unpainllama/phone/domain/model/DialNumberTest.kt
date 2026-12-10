package com.unpainllama.phone.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DialNumberTest {

    @Test
    fun parseRemovesPhoneFormatting() {
        val result = DialNumber.parse("+1 (555) 123-4567")
        assertEquals("+15551234567", result?.value)
    }

    @Test
    fun parseAcceptsServiceCodes() {
        val result = DialNumber.parse("*123#")
        assertEquals("*123#", result?.value)
    }

    @Test
    fun parseRejectsEmptyInput() {
        assertNull(DialNumber.parse("   "))
    }

    @Test
    fun parseRejectsLettersAndUnsupportedCharacters() {
        assertNull(DialNumber.parse("555-CALL-NOW"))
    }

    @Test
    fun parseAllowsPlusInMmiForwardingNumberField() {
        val result = DialNumber.parse("**21*+27 12 345 6789#")
        assertEquals("**21*+27123456789#", result?.value)
    }

    @Test
    fun parseRejectsPlusSignInsideAnMmiField() {
        assertNull(DialNumber.parse("*12+3#"))
    }

    @Test
    fun parseRejectsPlusSignAfterFirstCharacter() {
        assertNull(DialNumber.parse("12+34"))
    }
}
