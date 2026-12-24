package com.danhaywood.timesheetapp

import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Test

class InstallationTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val name = "setup-${UUID.randomUUID()}.db"

    @After fun cleanup() { context.deleteDatabase(name) }

    private suspend fun open(block: suspend (TimesheetDatabase) -> Unit) {
        val db = TimesheetDatabase.open(context, name)
        try { block(db) } finally { db.close() }
    }

    @Test fun installOnceAndKeepOfflineChanges() = runBlocking {
        val snapshot = setupCatalogue()
        open { db ->
            assertEquals(SetupState.Pending, db.installation().read().state)
            assertFalse(db.installation().populated())
            db.install(snapshot)
            assertNull(db.pending().head())
            assertTrue(db.timesheet().entries("2026-12-20").isEmpty())
            val day = RoomDayStore(db).observe(setupMonday).first()
            val project = day.projects.single { it.code == "TDA1" }
            RoomDayStore(db).saveProject(project, project.copy(description = "Offline"))
        }
        open { db ->
            db.install(setupCatalogue())
            assertEquals(Installation(state = SetupState.Installed, owner = snapshot.owner.id), db.installation().read())
            assertEquals(snapshot.owner, db.identities().owners().single())
            assertEquals(snapshot.references.toSet(), db.identities().references(snapshot.owner.id).toSet())
            val records = db.installation().baseline()
            assertEquals(snapshot.agreedValues(), records.associate { it.record to it.payload })
            assertEquals(snapshot.references.associate { it.record to it.revision },
                records.associate { it.record to it.revision })
            assertEquals(snapshot.clients.toSet(), db.projects().clients().toSet())
            assertEquals(snapshot.aliases, db.projects().aliases())
            assertEquals(snapshot.tickets.toSet(), db.tickets().all().toSet())
            assertEquals("Offline", db.projects().projects().single { it.code == "TDA1" }.description)
            assertNotNull(db.pending().head())
        }
    }

    @Test fun failedMarkerRollsBackAndAllowsRetry() = runBlocking {
        val snapshot = setupCatalogue(mobileFixture().replace("\"active\":true,\"aliases\"", "\"active\":false,\"aliases\"")
            .replace("\"active\":true}", "\"active\":false}"))
        assertTrue(snapshot.projects.none { it.active })
        open { db ->
            val sql = db.openHelper.writableDatabase
            sql.execSQL("""CREATE TRIGGER fail_marker BEFORE UPDATE ON installation
                BEGIN SELECT RAISE(ABORT, 'installation failure'); END""")
            assertTrue(runCatching { db.install(snapshot) }.isFailure)
            sql.execSQL("DROP TRIGGER fail_marker")
        }
        open { db ->
            assertFalse(db.installation().populated())
            assertEquals(SetupState.Pending, db.installation().read().state)
            db.install(snapshot)
            assertEquals(snapshot.projects.toSet(), db.projects().projects().toSet())
            assertTrue(RoomDayStore(db).observe(setupMonday).first().projects.none { it.active })
        }
    }

    @Test fun rejectUnexpectedRows() = runBlocking {
        val snapshot = setupCatalogue()
        open { db ->
            db.projects().insert(snapshot.clients.first())
            assertTrue(runCatching { db.install(snapshot) }.isFailure)
            assertEquals(listOf(snapshot.clients.first()), db.projects().clients())
            assertEquals(SetupState.Pending, db.installation().read().state)
        }
    }
}
