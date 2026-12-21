package com.danhaywood.timesheetapp

import org.junit.Assert.*
import org.junit.Test

class ProjectsTest {
    private val atlas = Project.Alpha.copy(name = "Atlas", aliases = listOf("North", "Northern"))
    private val star = Project.Beta.copy(name = "North Star", active = false, aliases = listOf("North"))
    private val projects = listOf(atlas, star)

    @Test fun searchSharedDescriptionsIncludingInactiveProjectsAndIgnoreLegacyAliases() {
        val both = projects.map { it.copy(description = "DSP  Support") }
        assertEquals(both, both.matching(" dsp SUPPORT "))
        assertEquals(listOf(star), projects.matching(" nOrTH "))
        assertTrue(projects.matching("Northern").isEmpty())
        assertNull(atlas.copy(name = "NORTHERN").problem(projects))
        assertEquals(projects, projects.matching(" "))
    }

    @Test fun cleanCodeButKeepDescriptionFormatting() {
        val text = "North, South\nMixed  Case"
        val saved = star.copy(name = " North  Star ", description = text).normalised()
        assertEquals("NORTH STAR", saved.name)
        assertEquals(text, saved.description)
        assertNull(saved.copy(description = "  ").normalised().description)
        for (name in listOf("  ", " NORTH  star ")) assertNotNull(atlas.copy(name = name).problem(projects))
    }

    @Test fun committedOwnershipIsPermanentEvenWhenInactive() {
        val dsp = Client(name = "DSP")
        val existing = star.normalised().copy(client = dsp)
        assertNull(existing.copy(active = true).problem(listOf(existing)))
        assertNotNull(existing.copy(client = null).problem(listOf(existing)))
        assertNotNull(existing.copy(client = dsp.copy(id = java.util.UUID.randomUUID())).problem(listOf(existing)))
        assertNull(existing.problem(listOf(star)))
    }

    @Test fun opaqueRgbRoundTrip() {
        for (colour in listOf(0xff000000.toInt(), -1, 0xff123abc.toInt())) {
            assertEquals(colour, colour.rgbHex().lowercase().rgbValue())
        }
        assertNull("#123".rgbValue())
        assertNull("00ff1234".rgbValue())
        assertNull("#GG0000".rgbValue())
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
        assertNotNull(atlas.copy(name = "Straße").problem(listOf(star.copy(name = "STRASSE"))))
    }
}
