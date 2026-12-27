package com.danhaywood.timesheetapp

import java.io.File
import java.util.UUID
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ProjectFavouritesTest {
    @get:Rule val folder = TemporaryFolder()

    @Test fun groupsAndSortsOnlyTheDisplayList() {
        val codes = listOf("tda2","BA_CM (MNT)","TDA10","BA_CM (ADM)","Alpha")
        val rows = codes.map { Project.Alpha.copy(id = UUID.randomUUID(),code = it) }
        val stars = setOf(rows[0].id,rows[2].id)
        assertEquals(listOf("TDA10","tda2","Alpha","BA_CM (ADM)","BA_CM (MNT)"),
            rows.displayOrder(stars).map { it.code })
        assertEquals(listOf("BA_CM (ADM)","BA_CM (MNT)"),rows.matching("ba_cm").displayOrder(stars).map { it.code })
        assertEquals(codes,rows.map { it.code })
        assertEquals("Alpha",rows.displayOrder(emptySet()).first().code)
        assertEquals("Alpha",rows.map { it.copy(active = false) }.displayOrder(stars).first().code)
    }

    @Test fun concurrentChangesSurviveRestartAndRemoval() = runBlocking {
        val file = File(folder.root,"stars")
        val ids = List(8) { UUID.randomUUID() }
        assertTrue(ProjectFavourites(file).load().isEmpty())
        ids.map { async { ProjectFavourites(file).set(it,true) } }.awaitAll()
        assertEquals(ids.toSet(),ProjectFavourites(file).load())
        ProjectFavourites(file).set(ids.first(),false)
        assertEquals(ids.drop(1).toSet(),ProjectFavourites(file).load())
    }

    @Test fun retryAfterStorageFailure() = runBlocking {
        val parent = File(folder.root,"private")
        val store = ProjectFavourites(File(parent,"stars"))
        val id = UUID.randomUUID()
        assertTrue(runCatching { store.set(id,true) }.isFailure)
        assertTrue(parent.mkdir())
        assertTrue(store.load().isEmpty())
        assertEquals(setOf(id),store.set(id,true))
        assertTrue(store.set(id,false).isEmpty())
    }
}
