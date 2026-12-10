package com.unpainllama.phone.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UssdCodeTest {
    @Test
    fun parsesBasicBalanceCode() {
        assertEquals("*123#", UssdCode.parse("*123#")?.value)
    }

    @Test
    fun parsesMultiPartNetworkCode() {
        assertEquals("*123*1#", UssdCode.parse("*123*1#")?.value)
    }

    @Test
    fun rejectsDeviceLocalImeiMmiCode() {
        assertNull(UssdCode.parse("*#06#"))
    }

    @Test
    fun leavesCallForwardingMmiForTelecom() {
        assertNull(UssdCode.parse("**21*+27123456789#"))
        assertNull(UssdCode.parse("*21*+27123456789#"))
    }

    @Test
    fun leavesCallLineIdentificationMmiForTelecom() {
        assertNull(UssdCode.parse("*31#"))
        assertNull(UssdCode.parse("#31#"))
    }

    @Test
    fun rejectsOrdinaryPhoneNumber() {
        assertNull(UssdCode.parse("+27123456789"))
    }

    @Test
    fun rejectsIncompleteCode() {
        assertNull(UssdCode.parse("*123"))
    }
}
