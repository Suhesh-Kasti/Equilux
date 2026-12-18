package com.equilux.core.domain.account

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AccountModelsTest {
    @Test
    fun normalizeServerUrlAcceptsHttpsAndLocalhostHttp() {
        assertEquals("https://sync.equilux.example", normalizeServerUrl(" https://sync.equilux.example/ "))
        assertEquals("http://localhost:8090", normalizeServerUrl("http://localhost:8090/"))
        assertEquals("http://127.0.0.1:8090", normalizeServerUrl("http://127.0.0.1:8090"))
    }

    @Test
    fun normalizeServerUrlRejectsUnsafeShapes() {
        assertNull(normalizeServerUrl(""))
        assertNull(normalizeServerUrl("http://example.com"))
        assertNull(normalizeServerUrl("ftp://example.com"))
        assertNull(normalizeServerUrl("https://user:pass@example.com"))
        assertNull(normalizeServerUrl("https://example.com?x=1"))
    }
}
