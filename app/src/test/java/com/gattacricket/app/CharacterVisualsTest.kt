package com.gattacricket.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CharacterVisualsTest {
    @Test fun allSixNamesMapToTheirOwnCharacterIndex() {
        val names = listOf("Kanvraj", "Hitesh", "Ramesh", "Junja", "Jeetu", "Manish")
        names.forEachIndexed { index, name -> assertEquals(index, characterIndex(name)) }
    }

    @Test fun nameLookupIgnoresLetterCaseAndWhitespace() {
        assertEquals(0, characterIndex("  kAnVrAj "))
        assertEquals(5, characterIndex("MANISH"))
    }

    @Test fun allSixCharactersHaveDifferentJerseyColors() {
        assertTrue(hasSixDistinctJerseys())
    }

    @Test fun paletteIndexIsSafelyClamped() {
        assertEquals(characterPalette(0), characterPalette(-10))
        assertEquals(characterPalette(5), characterPalette(100))
    }

    @Test fun unknownNameUsesFirstPaletteAsFallback() {
        assertEquals(0, characterIndex("Unknown Player"))
    }
}
