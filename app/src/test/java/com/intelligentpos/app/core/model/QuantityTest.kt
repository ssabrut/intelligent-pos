package com.intelligentpos.app.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuantityTest {
    @Test
    fun parsesWholeAndDecimalWithDotOrComma() {
        assertEquals(Quantity(250_000), Quantity.parse("250"))
        assertEquals(Quantity(500), Quantity.parse("0.5"))
        assertEquals(Quantity(1_500), Quantity.parse("1,5"))
        assertEquals(Quantity(125), Quantity.parse(" 0.125 "))
        assertEquals(Quantity(1_000), Quantity.parse("1,000"))
    }

    @Test
    fun rejectsDotThatLooksLikeThousandsSeparator() {
        assertNull(Quantity.parse("1.000"))
        assertNull(Quantity.parse("12.500"))
        assertNull(Quantity.parse("1.000.000"))
    }

    @Test
    fun rejectsBlankNegativeAndGarbage() {
        listOf("", "  ", "-1", "abc", "1,2,3", ",5", "5,", "1,2345", "1234567890").forEach {
            assertNull("should reject '$it'", Quantity.parse(it))
        }
    }

    @Test
    fun formatsWithIndonesianDecimalComma() {
        assertEquals("250", Quantity(250_000).format())
        assertEquals("1,5", Quantity(1_500).format())
        assertEquals("0,125", Quantity(125).format())
        assertEquals("-2,5", Quantity(-2_500).format())
        assertEquals("1000", Quantity(1_000_000).format())
    }

    @Test
    fun formatThenParseRoundTrips() {
        listOf(1L, 500, 1_000, 12_345, 999_999_999).forEach {
            assertEquals(Quantity(it), Quantity.parse(Quantity(it).format()))
        }
    }
}
