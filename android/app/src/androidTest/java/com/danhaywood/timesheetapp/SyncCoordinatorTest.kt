package com.danhaywood.timesheetapp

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
}
