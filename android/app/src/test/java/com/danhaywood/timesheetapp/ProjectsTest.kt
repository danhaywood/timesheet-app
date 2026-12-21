package com.danhaywood.timesheetapp

import org.junit.Assert.*
import org.junit.Test

class ProjectsTest {
    private val atlas = Project.Alpha.copy(name = "Atlas", aliases = listOf("North", "Northern"))
    private val star = Project.Beta.copy(name = "North Star", active = false, aliases = listOf("North"))
    private val projects = listOf(atlas, star)

    @Test fun sharedAliasesAndPartialNamesReturnEachMatchOnce() {
        assertEquals(projects, projects.matching(" nOrTH "))
        assertEquals(listOf(star), projects.matching("TH   sta"))
        assertEquals(listOf(atlas), projects.matching("LAS"))
        assertEquals(projects, projects.matching(" "))
        assertNull(star.problem(projects))
        assertNull(atlas.copy(aliases = listOf(star.name)).problem(projects))
    }

    @Test fun normaliseSpacingAndValidateInactiveNamesAndLocalAliases() {
        assertEquals(star.copy(name = "NORTH STAR"), star.copy(name = " North\t Star ", aliases = listOf(" North ")).normalised())
        for (name in listOf("  ", " NORTH  star ")) assertNotNull(atlas.copy(name = name).problem(projects))
        for (aliases in listOf(listOf(" "), listOf(" ATLAS "), listOf("X", " x"))) {
            assertNotNull(atlas.copy(aliases = aliases).problem(projects))
        }
    }

    @Test fun committedOwnershipIsPermanentEvenWhenInactive() {
        val dsp = Client(name = "DSP")
        val existing = star.normalised().copy(client = dsp)
        assertNull(existing.copy(active = true).problem(listOf(existing)))
        assertNotNull(existing.copy(client = null).problem(listOf(existing)))
        assertNotNull(existing.copy(client = dsp.copy(id = java.util.UUID.randomUUID())).problem(listOf(existing)))
        assertNull(existing.problem(listOf(star)))
    }

    @Test fun preserveLegacyAliasesWhenRenamingWithoutIntroducingAConflict() {
        val old = atlas.copy(aliases = listOf("x".repeat(101), "North"))
        assertNull(old.copy(name = "ATLAS 2").problem(listOf(old)))
        assertNotNull(old.copy(name = "NORTH").problem(listOf(old)))
    }

    @Test fun uppercaseAndValidateBeforeCheckingLengths() {
        val old = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.forLanguageTag("tr-TR"))
            assertEquals("INVOICE SS", atlas.copy(name = " invoice   ß ").normalised().name)
            assertEquals("WI#001", " wi#001 ".ticketNumber())
        } finally {
            java.util.Locale.setDefault(old)
        }
        assertNull(atlas.copy(name = "a".repeat(98) + "ß").problem(projects))
        assertNotNull(atlas.copy(name = "a".repeat(99) + "ß").problem(projects))
        assertNull(Client(name = "a".repeat(100)).problem(emptyList()))
        assertNotNull(Client(name = "a".repeat(101)).problem(emptyList()))
        val aliases = (0..9).map { it.toString().padEnd(98, 'x') }
        assertNull(atlas.copy(aliases = aliases.dropLast(1) + "y".repeat(100)).problem(projects))
        assertNotNull(atlas.copy(aliases = aliases + "q").problem(projects))
        assertNotNull(atlas.copy(aliases = listOf("X,Y")).problem(projects))
        assertNotNull(atlas.copy(aliases = listOf("x".repeat(101))).problem(projects))
        assertNotNull(atlas.copy(name = "Straße").problem(listOf(star.copy(name = "STRASSE"))))
    }
}
