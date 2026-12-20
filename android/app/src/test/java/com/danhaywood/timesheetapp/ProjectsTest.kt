package com.danhaywood.timesheetapp

import org.junit.Assert.*
import org.junit.Test

class ProjectsTest {
    private val atlas = Project.Alpha.copy(name = "Atlas", aliases = listOf("North", "Northern"))
    private val star = Project.Beta.copy(name = "North Star", active = false, aliases = listOf("North"))
    private val projects = listOf(atlas, star)

    @Test fun clientNamesUseExistingSpellingEvenForInactiveProjects() {
        val existing = star.copy(client = "North Star")
        val draft = atlas.copy(client = " north   STAR ")
        assertEquals("North Star", draft.normalised(listOf(existing)).client)
        assertEquals(listOf("North Star"), listOf(existing, draft, atlas).clientNames())
        assertNull(atlas.copy(client = "   ").normalised().client)
    }

    @Test fun sharedAliasesAndPartialNamesReturnEachMatchOnce() {
        assertEquals(projects, projects.matching(" nOrTH "))
        assertEquals(listOf(star), projects.matching("TH   sta"))
        assertEquals(listOf(atlas), projects.matching("LAS"))
        assertEquals(projects, projects.matching(" "))
        assertNull(star.problem(projects))
        assertNull(atlas.copy(aliases = listOf(star.name)).problem(projects))
    }

    @Test fun normaliseSpacingAndValidateInactiveNamesAndLocalAliases() {
        assertEquals(star, star.copy(name = " North\t Star ", aliases = listOf(" North ")).normalised())
        for (name in listOf("  ", " NORTH  star ")) assertNotNull(atlas.copy(name = name).problem(projects))
        for (aliases in listOf(listOf(" "), listOf(" ATLAS "), listOf("X", " x"))) {
            assertNotNull(atlas.copy(aliases = aliases).problem(projects))
        }
    }
}
