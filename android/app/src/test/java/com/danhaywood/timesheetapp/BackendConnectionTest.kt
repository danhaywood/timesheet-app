package com.danhaywood.timesheetapp

import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class BackendConnectionTest {
    @get:Rule val folder = TemporaryFolder()
    private val origin = "https://mini.example.ts.net"
    private val dan = "00000000-0000-0000-0000-000000000001"
    private val other = dan.dropLast(1) + "2"
    private val success = MobileReply(200, javaClass.getResource("/mobile.response.json")!!.readBytes())
    private val monday = LocalDate.parse("2026-12-14")
    private suspend fun BackendConnection.idle() = withTimeout(5000) {
        while (checking || updating) delay(5)
    }

    @Test fun setupReviewIsTransientAndNeverReusedByACheck() = runBlocking {
        val file = ConnectionFile(folder.root.resolve("binding"))
        var calls = 0
        fun open() = BackendConnection(this, file, { emptyList() }, MobileTransport {
            if (++calls == 2) MobileReply(200, javaClass.getResource("/catalogue.response.json")!!.readBytes()) else success
        }) { monday }
        val state = open()
        state.idle()
        state.edit(origin)
        state.checkSetup()
        state.checkSetup()
        state.idle()
        assertEquals(2, calls)
        assertEquals(dan, state.candidate!!.owner.id)
        assertNull(state.preview.cached)
        val restart = open()
        restart.idle()
        assertNull(restart.candidate)
        assertEquals(origin, restart.address)
        assertEquals(2, calls)
        state.disconnect()
        state.idle()
        assertNull(state.candidate)
        assertNull(file.read())
        state.edit(origin)
        state.check()
        state.idle()
        assertNull(state.candidate)
    }

    @Test fun changingTheStoredOriginPreventsTheRequest() = runBlocking {
        val file = ConnectionFile(folder.root.resolve("binding"))
        var calls = 0
        val state = BackendConnection(this, file, { emptyList() }, MobileTransport { calls++; success }) { monday }
        state.idle()
        state.edit(origin)
        file.write(Binding("https://other.example.ts.net", dan))
        state.checkSetup()
        state.idle()
        assertEquals(0, calls)
        assertNull(state.candidate)
        assertEquals(CheckFailure.Storage.message, state.message)
    }

    @Test fun cancelledSetupCannotPublishLateResponse() = runBlocking {
        val file = ConnectionFile(folder.root.resolve("binding"))
        val start = CompletableDeferred<Unit>()
        val finish = CompletableDeferred<Unit>()
        val state = BackendConnection(this, file, { emptyList() }, MobileTransport {
            start.complete(Unit)
            withContext(NonCancellable) { finish.await(); success }
        }) { monday }
        state.idle()
        state.edit(origin)
        state.checkSetup()
        start.await()
        state.disconnect()
        finish.complete(Unit)
        state.idle()
        assertNull(state.candidate)
        assertFalse(state.bound)
        assertNull(file.read())
    }

    @Test fun restartRetryAndReconnect() = runBlocking {
        val file = ConnectionFile(folder.root.resolve("binding"))
        var ids = listOf<String>()
        var calls = 0
        var reply = success
        fun open() = BackendConnection(this, file, { ids }, MobileTransport { calls++; reply }) { monday }
        val first = open()
        first.idle()
        first.edit(origin)
        first.check()
        first.check()
        first.idle()
        assertEquals(Binding(origin, dan), file.read())
        val next = open()
        next.idle()
        assertEquals(1, calls)
        assertEquals(origin, next.address)
        assertEquals("Not checked", next.message)
        next.edit("https://another.example.ts.net")
        assertEquals(origin, next.address)
        ids = listOf(other)
        next.check()
        next.idle()
        assertEquals(1, calls)
        assertEquals(CheckFailure.Invalid.message, next.message)
        ids = listOf(dan)
        reply = MobileReply(401)
        next.check()
        next.idle()
        assertEquals(CheckFailure.Identity.message, next.message)
        assertEquals(Binding(origin, dan), file.read())
        reply = MobileReply(403)
        next.check()
        next.idle()
        assertEquals("Access denied. Check that your Tailscale login is assigned to an active owner in Wicket.", next.message)
        assertEquals(Binding(origin, dan), file.read())
        reply = MobileReply(200, javaClass.getResource("/mobile-empty.response.json")!!.readBytes())
        next.check()
        next.idle()
        assertTrue(next.message.contains("Dan"))
        next.disconnect()
        next.idle()
        assertNull(file.read())
        ids = listOf(other)
        next.edit(origin)
        next.check()
        next.idle()
        assertEquals(CheckFailure.Invalid.message, next.message)
        assertNull(file.read())
    }

    @Test fun disconnectWinsOverPendingWrite() = runBlocking {
        val started = CompletableDeferred<Unit>()
        val finish = CompletableDeferred<Unit>()
        var stored: Binding? = null
        val settings = object : ConnectionSettings {
            override suspend fun read() = stored
            override suspend fun write(binding: Binding?) {
                if (binding != null) withContext(NonCancellable) {
                    started.complete(Unit)
                    finish.await()
                }
                stored = binding
            }
        }
        val state = BackendConnection(this, settings, { emptyList() }, MobileTransport { success }) { monday }
        state.idle()
        state.edit(origin)
        state.check()
        withTimeout(5000) { started.await() }
        state.disconnect()
        finish.complete(Unit)
        state.idle()
        assertNull(stored)
        assertEquals("Disconnected", state.message)
    }

    @Test fun failedSettingsWriteDoesNotClaimSuccess() = runBlocking {
        val settings = object : ConnectionSettings {
            override suspend fun read(): Binding? = null
            override suspend fun write(binding: Binding?) = throw IOException()
        }
        val state = BackendConnection(this, settings, { emptyList() }, MobileTransport { success }) { monday }
        state.idle()
        state.edit(origin)
        state.check()
        state.idle()
        assertFalse(state.bound)
        assertEquals(CheckFailure.Storage.message, state.message)
    }
}
