package com.danhaywood.timesheetapp

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

internal class TestBinding(var saved: Binding?) : ConnectionSettings {
    override suspend fun read() = saved
    override suspend fun write(binding: Binding?) { saved = binding }
}

internal fun CatalogueDownload.binding() = Binding(identity.origin,owner.id)

internal fun CatalogueDownload.replies(before: suspend (String) -> MobileReply? = { null }) =
    MobileTransport { request ->
        val body = okio.Buffer().also { request.body!!.writeTo(it) }.readUtf8()
        before(body) ?: when {
            "MyCatalogue" in body -> MobileReply(200,catalogueFixture(mobileFixture().replace("BA-CM","DP-CP-UPGDT")))
            "MyWeek" in body -> MobileReply(200,mobileFixture().toByteArray())
            "MyActivitySnapshot" in body -> page().reply()
            else -> error(body)
        }
    }

class SyncCoordinatorTest {
    @Test fun overlappingManualAndAutomaticPass() = activityTest { c ->
        val gate = CompletableDeferred<Unit>()
        val started = CompletableDeferred<Unit>()
        var calls = 0
        val coordinator = SyncCoordinator(this,TestBinding(c.binding()),c.replies {
            calls++
            started.complete(Unit)
            gate.await()
            null
        }) { 100L }
        coroutineScope {
            val worker = async { coordinator.request(setupMonday) }
            started.await()
            val manual = async(start = CoroutineStart.UNDISPATCHED) { coordinator.request(setupMonday,true) }
            gate.complete(Unit)
            assertSame(worker.await(),manual.await())
        }
        assertEquals(3,calls)
        assertEquals(100L,syncState().completeAt)
        assertEquals(false,syncState().activityWrites)
        assertFalse(coordinator.running.value)
    }

    @Test fun disconnectAndReconnectToIdenticalAddress() = activityTest { c ->
        lateinit var coordinator: SyncCoordinator
        coordinator = SyncCoordinator(this,TestBinding(c.binding()),c.replies {
            coordinator.bind(null)
            coordinator.bind(c.binding())
            null
        })
        assertTrue(runCatching { coordinator.request(setupMonday) }.exceptionOrNull() is SyncDeferred)
        assertNull(syncState().completeAt)
        assertEquals(2L,syncState().generation)
        assertNull(activities().feed(c.identity.scopeKey()))
    }

    @Test fun partialPassAndLateDraft() = activityTest { c ->
        var editing = false
        val coordinator = SyncCoordinator(this,TestBinding(c.binding()),c.replies {
            if ("MyActivitySnapshot" in it) MobileReply(503) else null
        }) { 1234L }
        coordinator.safe = { !editing }
        assertTrue(coordinator.request(setupMonday) is RefreshStatus.Failed)
        val progress = syncState()
        assertEquals(1234L,progress.catalogueAt)
        assertNull(progress.completeAt)
        assertEquals(61234L,progress.retryAt)
        editing = true
        assertTrue(runCatching { coordinator.request(setupMonday) }.exceptionOrNull() is SyncDeferred)
        assertEquals(progress,syncState())
    }

    @Test fun committedChangesScheduleButInboundAndFailedEditsDoNot() = activityTest { c ->
        val store = RoomDayStore(this)
        val first = store.observe(setupMonday).first()
        val project = first.projects.single { it.code == "TDA1" }
        val rows = listOf(Allocation(project,540,600))
        store.save(first,rows)
        assertEquals(1L,syncState().sequence)
        val deadline = syncState().due!!
        assertTrue(runCatching { store.save(first,listOf(Allocation(project,600,660))) }.isFailure)
        assertEquals(deadline,syncState().due)
        store.restore(store.observe(setupMonday).first(),emptyList())
        store.restore(store.observe(setupMonday).first(),rows)
        assertEquals(3L,syncState().sequence)
        receiveActivities(c,null,c.page())
        assertEquals(3L,syncState().sequence)
    }

    @Test fun staleTimersOfflineAndRestart() = activityTest { c ->
        var connected = false
        var now = 22000L
        var calls = 0
        val scheduler = object : Wakeups {
            override fun connected() = connected
            override fun periodic() = Unit
            override fun schedule(at: Long,delay: Long) { assertEquals(52000L,at) }
        }
        val binding = TestBinding(c.binding())
        fun runtime() = SyncRuntime(SyncCoordinator(this,binding,c.replies { calls++; null }) { now },scheduler)
        status().save(syncState().edited(now))
        assertTrue(runtime().wake(false,setupMonday))
        now = 52000
        assertFalse(runtime().wake(false,setupMonday))
        assertEquals(0,calls)
        connected = true
        assertTrue(runtime().wake(false,setupMonday))
        assertEquals(3,calls)
        assertNull(syncState().wakeAt)
        assertTrue(runtime().wake(false,setupMonday))
        assertEquals(3,calls)
        binding.write(null)
        assertTrue(runtime().wake(true))
        assertEquals(3,calls)
    }

    @Test fun cancelledManualReadKeepsExistingIntent() = activityTest { c ->
        for (due in listOf(null,90000L)) {
            val start = syncState().copy(due = due)
            status().save(start)
            val gate = CompletableDeferred<Unit>()
            val coordinator = SyncCoordinator(this,TestBinding(c.binding()),c.replies {
                gate.complete(Unit)
                awaitCancellation()
            })
            coroutineScope {
                val request = launch { coordinator.request(setupMonday,true) }
                gate.await()
                request.cancelAndJoin()
            }
            assertEquals(start,syncState())
        }
    }

    @Test fun invalidBookingWaitsForChangedInput() = activityTest { c ->
        val store = RoomDayStore(this)
        val state = store.observe(setupMonday).first()
        val project = state.projects.single { it.code == "TDA1" }
        val booking = Allocation(project,540,600)
        store.save(state,listOf(booking))
        receiveActivities(c,null,c.page())
        val rejected = freezeBooking(c,true,emptyMap(),SyncReport())!!
        finishBooking(rejected,rejected.accepted().copy(status = "invalid"))
        repeat(2) { assertNull(freezeBooking(c,true,emptyMap(),SyncReport())) }
        val key = "entry/" + booking.id
        val reason = org.json.JSONObject().put(key,"Invalid").toString()
        status().save(syncState().copy(reasons = reason))
        assertEquals(1,dashboard().blocked)
        store.save(store.observe(setupMonday).first(),listOf(booking.copy(description = "corrected")))
        assertEquals(0,dashboard().blocked)
        assertTrue(dashboard().discrepancies.isEmpty())
        assertEquals(1,pending().all().size)
        assertNotNull(status().latestBooking(c.identity.scopeKey(),booking.id.toString())!!.outcome)
        val replacement = freezeBooking(c,true,emptyMap(),SyncReport())!!
        assertNotEquals(rejected.operation,replacement.operation)
    }

    @Test fun missingProjectOnlyBlocksItsDependants() = activityTest { c ->
        val store = RoomDayStore(this)
        val day = store.observe(setupMonday).first()
        val good = day.projects.single { it.code == "TDA1" }
        val missing = day.projects.single { it.code == "DP-CP-UPGDT" }
        val key = "project/" + missing.code
        val evidence = Evidence(key,null,"Missing project")
        association().save(listOf(evidence))
        receiveActivities(c,null,c.page())
        assertEquals("Missing project",dashboard().discrepancies[key])
        assertEquals(0,dashboard().blocked)
        val first = Allocation(missing,540,600)
        store.save(day,listOf(first))
        val second = Allocation(good,630,690)
        store.save(store.observe(setupMonday).first(),listOf(first,second))
        val report = SyncReport()
        val independent = freezeBooking(c,true,emptyMap(),report)!!
        assertEquals(second.id.toString(),independent.command().activityId)
        status().save(syncState().copy(reasons = org.json.JSONObject(report.held.toMap()).toString()))
        assertEquals(1,dashboard().blocked)
        store.save(store.observe(setupMonday).first(),listOf(first.copy(project = good),second))
        assertEquals(2,pending().all().size)
        assertEquals(independent,activities().uncertain().single())
        assertEquals(evidence,association().evidence().single { it.record == key })
        val receipt = c.booking(2,630,origin = "ANDROID").copy(id = second.id.toString())
        finishBooking(independent,independent.accepted(receipt))
        assertEquals(first.id.toString(),freezeBooking(c,true,emptyMap(),SyncReport())!!.command().activityId)
    }

    @Test fun acceptedTicketIsNotRequeuedWithCorrectedBooking() = activityTest { c ->
        val store = RoomDayStore(this)
        val day = store.observe(setupMonday).first()
        val project = day.projects.single { it.code == "TDA1" }
        val ticket = day.book.tickets.values.single { it.number == "WI#001" }.copy(title = "Amended")
        val booking = Allocation(project,540,600,links = setOf(TicketLink(ticket.id)))
        store.saveWithTickets(day,listOf(booking),listOf(ticket))
        val row = pending().all().single()
        val ticketKey = "ticket/" + ticket.number
        assertTrue(ticketKey in row.edit().targets)
        sync().resolve(ticketKey,setOf(row.operation),"accepted",listOf(row))
        receiveActivities(c,null,c.page())
        val rejected = freezeBooking(c,true,emptyMap(),SyncReport())!!
        finishBooking(rejected,rejected.accepted().copy(status = "invalid"))
        store.save(store.observe(setupMonday).first(),listOf(booking.copy(description = "changed")))
        val amended = dashboard().saves.single()
        assertEquals(row.operation,amended.row.operation)
        assertEquals(setOf("entry/" + booking.id),amended.parts.keys)
        assertEquals(ticketKey,sync().resolved().single().record)
        assertNotEquals(rejected.operation,freezeBooking(c,true,emptyMap(),SyncReport())!!.operation)
    }
}
