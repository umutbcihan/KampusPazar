package com.kampuspazar.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CampusEmailTest {

    @Test
    fun `ogrenci e-postalari kabul edilir`() {
        assertTrue(CampusEmail.isValid("ali.veli@ogr.ktu.edu.tr"))
        assertTrue(CampusEmail.isValid("ayse@std.yildiz.edu.tr"))
        assertTrue(CampusEmail.isValid("can@metu.edu.tr"))
    }

    @Test
    fun `edu_tr disindaki adresler reddedilir`() {
        assertFalse(CampusEmail.isValid("ali@gmail.com"))
        assertFalse(CampusEmail.isValid("ali@ktu.edu"))
        assertFalse(CampusEmail.isValid("ali@ktu.edu.tr.evil.com"))
        assertFalse(CampusEmail.isValid("ali@edu.tr"))
        assertFalse(CampusEmail.isValid("ali@ktuedu.tr"))
        assertFalse(CampusEmail.isValid("ktu.edu.tr"))
        assertFalse(CampusEmail.isValid(""))
        assertFalse(CampusEmail.isValid(null))
    }

    @Test
    fun `bosluk ve buyuk harf normalize edilir`() {
        assertTrue(CampusEmail.isValid("  ALI@OGR.KTU.EDU.TR "))
        // Türkçe yerel ayarda "I".lowercase() "ı" olurdu; Kotlin'in lowercase()'i dil bağımsızdır.
        assertEquals("ali@ogr.ktu.edu.tr", CampusEmail.normalize("  ALI@OGR.KTU.EDU.TR "))
    }

    @Test
    fun `kampus alan adindan cikarilir`() {
        assertEquals("ktu", CampusEmail.campusOf("ali@ogr.ktu.edu.tr"))
        assertEquals("ktu", CampusEmail.campusOf("hoca@ktu.edu.tr"))
        assertEquals("yildiz", CampusEmail.campusOf("ayse@std.yildiz.edu.tr"))
        assertNull(CampusEmail.campusOf("ali@gmail.com"))
        assertNull(CampusEmail.campusOf("ali@edu.tr"))
    }
}
