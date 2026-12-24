package com.kampuspazar.app.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Date

class FormatTest {

    @Test
    fun `fiyat Turkce bicimlenir`() {
        assertEquals("Ücretsiz", formatPrice(0))
        assertEquals("250 ₺", formatPrice(250))
        assertEquals("1.250 ₺", formatPrice(1250))
    }

    @Test
    fun `goreli zaman`() {
        val now = 1_000_000_000_000L
        assertEquals("az önce", formatRelative(Date(now - 20_000), now))
        assertEquals("5 dk önce", formatRelative(Date(now - 5 * 60_000), now))
        assertEquals("3 sa önce", formatRelative(Date(now - 3 * 3_600_000), now))
        assertEquals("2 gün önce", formatRelative(Date(now - 2 * 86_400_000L), now))
    }

    @Test
    fun `arama anahtari Turkce kucuk harf`() {
        assertEquals("ışık", "IŞIK".searchKey())
        assertEquals("ali", "  Ali ".searchKey())
    }

    @Test
    fun `bas harfler`() {
        assertEquals("AY", initialsOf("ayşe yılmaz"))
        assertEquals("?", initialsOf(""))
    }
}
