package com.intelligentpos.app.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RupiahTest {
    @Test
    fun parsesPlainAndGroupedAmounts() {
        assertEquals(Rupiah(15_000), Rupiah.parse("15000"))
        assertEquals(Rupiah(15_000), Rupiah.parse("15.000"))
        assertEquals(Rupiah(1_250_000), Rupiah.parse("Rp 1.250.000"))
        assertEquals(Rupiah(0), Rupiah.parse("0"))
    }

    @Test
    fun rejectsDecimalsNegativeAndBadGrouping() {
        listOf("", "-1", "15,5", "1.5", "15.00", "abc", "1234567890123").forEach {
            assertNull("should reject '$it'", Rupiah.parse(it))
        }
    }

    @Test
    fun formatsWithThousandsDots() {
        assertEquals("Rp0", Rupiah(0).format())
        assertEquals("Rp15.000", Rupiah(15_000).format())
        assertEquals("Rp1.250.000", Rupiah(1_250_000).format())
    }
}
