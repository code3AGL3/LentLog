package com.lentlog.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ContactNameHelperTest {

    @Test
    fun sanitizePickedNameHandlesNormalWhitespaceNewlinesTabsAndBlanks() {
        assertEquals("Aarav Sharma", ContactNameHelper.sanitizePickedName("Aarav Sharma"))
        assertEquals("Mari", ContactNameHelper.sanitizePickedName("   Mari  "))
        assertEquals("Rohan Kulkarni", ContactNameHelper.sanitizePickedName("Rohan\n\t  Kulkarni\r\n"))
        assertEquals("A B C", ContactNameHelper.sanitizePickedName("  A   B\t\tC  "))
        assertNull(ContactNameHelper.sanitizePickedName(null))
        assertNull(ContactNameHelper.sanitizePickedName(""))
        assertNull(ContactNameHelper.sanitizePickedName("   \n\t  "))
    }
}
