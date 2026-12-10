package com.unpainllama.phone.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class PhoneContactIdentityTest {
    @Test
    fun phoneRowsForOneContactShareFavoriteIdentityButHaveUniqueRowKeys() {
        val first = PhoneContact(
            id = 42L,
            lookupKey = "opaque-contact-lookup",
            name = "Ada",
            number = "+27123456789",
            photoUri = null,
            dataId = 100L
        )
        val second = first.copy(number = "+27987654321", dataId = 101L)

        assertEquals(first.favoriteKey, second.favoriteKey)
        assertNotEquals(first.rowKey, second.rowKey)
    }

    @Test
    fun contactsWithoutLookupKeyUseContactIdForFavoriteIdentity() {
        val first = PhoneContact(7L, "", "Grace", "123", null, 21L)
        val second = first.copy(number = "456", dataId = 22L)

        assertEquals(first.favoriteKey, second.favoriteKey)
        assertEquals("contact:7", first.favoriteKey)
        assertNotEquals(first.rowKey, second.rowKey)
    }
}
