package com.danhaywood.timesheetapp

import org.junit.Assert.assertEquals
import org.junit.Test

class BusinessKeysTest {
    private fun rows(name: String) = checkNotNull(javaClass.getResourceAsStream("/$name.tsv"))
        .bufferedReader().use { it.readLines() }.drop(1).map { it.split('\t') }

    @Test fun independentCatalogue() {
        val expected = rows("starters").map { (client, _, project) -> client to project }
        assertEquals(expected, starterProjects.flatMap { (client, projects) ->
            projects.map { client.businessCode() to it }
        })
        assertEquals(expected.size, expected.map { it.second }.distinct().size)
    }

    @Test fun conformance() {
        for ((kind, input, expected) in rows("examples")) {
            val actual = try {
                when (kind) {
                    "code" -> input.businessCode()
                    "entry" -> Client(name = "DSP").enteredNumber(input)
                    "list" -> input.split('|').storedNumbers().also { assertEquals(it, it.readNumbers().storedNumbers()) }
                    "owners" -> {
                        input.split('|').map { it.substringAfter(':') }.storedNumbers()
                        "VALID"
                    }
                    else -> error(kind)
                }
            } catch (_: IllegalArgumentException) { "INVALID" }
            assertEquals(input, expected, actual)
        }
        assertEquals(emptyList<String>(), "".readNumbers())
        check(runCatching { ("a".repeat(254) + "ß").ticketKey() }.isFailure)
    }
}
