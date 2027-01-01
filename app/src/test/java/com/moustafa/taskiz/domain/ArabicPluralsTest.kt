package com.moustafa.taskiz.domain

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The app applies the Arabic plural rule itself, because Android would pick the
 * form from the phone's locale and say "4 يوم" on an English phone.
 */
class ArabicPluralsTest {

    @Test
    fun `zero is its own category`() {
        assertEquals(ArabicPlural.ZERO, ArabicPlurals.of(0))
    }

    @Test
    fun `one and two are singular and dual`() {
        assertEquals(ArabicPlural.ONE, ArabicPlurals.of(1))
        assertEquals(ArabicPlural.TWO, ArabicPlurals.of(2))
    }

    @Test
    fun `three to ten take the plural`() {
        assertEquals(ArabicPlural.FEW, ArabicPlurals.of(3))
        assertEquals(ArabicPlural.FEW, ArabicPlurals.of(4))
        assertEquals(ArabicPlural.FEW, ArabicPlurals.of(8))
        assertEquals(ArabicPlural.FEW, ArabicPlurals.of(10))
    }

    @Test
    fun `eleven to ninety nine go back to the singular`() {
        assertEquals(ArabicPlural.MANY, ArabicPlurals.of(11))
        assertEquals(ArabicPlural.MANY, ArabicPlurals.of(22))
        assertEquals(ArabicPlural.MANY, ArabicPlurals.of(30))
        assertEquals(ArabicPlural.MANY, ArabicPlurals.of(99))
    }

    @Test
    fun `a hundred and above is the other category`() {
        assertEquals(ArabicPlural.OTHER, ArabicPlurals.of(100))
        assertEquals(ArabicPlural.OTHER, ArabicPlurals.of(365))
    }
}
