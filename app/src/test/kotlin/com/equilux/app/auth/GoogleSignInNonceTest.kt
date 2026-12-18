package com.equilux.app.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleSignInNonceTest {
    @Test
    fun nonceIsUrlSafeUnpaddedAndUnique() {
        val nonces = List(20) { GoogleSignInClient.createNonce() }
        assertTrue(nonces.all { it.length == 43 && it.all { ch -> ch.isLetterOrDigit() || ch == '-' || ch == '_' } })
        assertEquals(20, nonces.toSet().size)
    }
}
