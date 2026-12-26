package com.danhaywood.timesheetapp

import java.io.IOException
import java.net.URI
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import timesheet.shared.MyWeekRequest

internal fun serveOrigin(input: String): String? {
    val uri = runCatching { URI(input.trim()) }.getOrNull() ?: return null
    val host = uri.host?.lowercase() ?: return null
    if (!uri.scheme.equals("https", true) || !host.endsWith(".ts.net") ||
        host.count { it == '.' } != 3 || uri.rawAuthority.lowercase() !in listOf(host, "$host:443") ||
        uri.rawPath !in listOf("", "/") || uri.rawQuery != null || uri.rawFragment != null) return null
    return "https://$host"
}

internal data class VerifiedOwner(val id: String, val name: String)
internal data class MobileReply(val status: Int, val bytes: ByteArray = byteArrayOf())

internal enum class CheckFailure(val message: String) {
    Identity("Check your Tailscale sign-in on this device."),
    Denied("Access denied. Check that your Tailscale login is assigned to an active owner in Wicket."),
    Network("Cannot reach the service. Check Tailscale and the HTTPS address, then retry."),
    WrongOwner("Catalogue owner changed. Reconnect with the original account and review the connection."),
    History("Catalogue history is inconsistent. Check the server restore and retry. Local work is safe."),
    CatalogueDenied("Catalogue access denied. Check the owner binding and that the server supports MyCatalogue."),
    Invalid("Could not verify the owner or week. Check the configured server and owner."),
    Storage("Could not read or save connection settings. Check device storage and retry.")
}

internal class CheckException(val reason: CheckFailure) : Exception()

internal fun interface MobileTransport {
    suspend fun post(request: Request): MobileReply
}

internal object ServeTransport : MobileTransport {
    private val client = OkHttpClient.Builder()
        .followRedirects(false)
        .followSslRedirects(false)
        .retryOnConnectionFailure(false)
        .callTimeout(20, TimeUnit.SECONDS)
        .build()

    override suspend fun post(request: Request): MobileReply = suspendCancellableCoroutine { result ->
        val call = client.newCall(request)
        result.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) = result.resumeWithException(e)

            override fun onResponse(call: Call, response: Response) {
                try {
                    val reply = response.use {
                        if (it.code != 200) return@use MobileReply(it.code)
                        val source = it.body!!.source()
                        // Bound the decompressed response before decoding it in memory.
                        if (source.request(8L * 1024 * 1024 + 1)) throw IOException()
                        MobileReply(it.code, source.readByteArray())
                    }
                    result.resume(reply)
                } catch (e: IOException) {
                    result.resumeWithException(e)
                }
            }
        })
    }
}

internal suspend fun checkWeek(
    origin: String, owners: Set<String>, today: LocalDate, transport: MobileTransport
): VerifiedOwner = readMobileWeek(origin, owners, today, transport) {
    VerifiedOwner(it.owner.id, it.owner.name)
}

internal suspend fun <T> readMobileWeek(
    origin: String, owners: Set<String>, today: LocalDate, transport: MobileTransport,
    convert: (timesheet.shared.graphql.TypedWeekQuery.TypedWeek) -> T
): T = withContext(Dispatchers.IO) {
    require(serveOrigin(origin) == origin)
    if (owners.size > 1) throw CheckException(CheckFailure.Invalid)
    val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    try {
        val week = MyWeekRequest(monday.toString(), owners.singleOrNull())
        val decoded = week.decode(transport.read(origin, week.body()))
        require(decoded.owner.incrementSeconds == 900L)
        convert(decoded)
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: CheckException) {
        throw e
    } catch (_: Exception) {
        throw CheckException(CheckFailure.Invalid)
    }
}

internal suspend fun MobileTransport.read(origin: String, body: String): ByteArray {
    require(serveOrigin(origin) == origin)
    val request = Request.Builder().url("$origin/graphql")
        .header("X-Timesheet-Mobile", "1")
        .post(body.toRequestBody("application/json".toMediaType()))
        .build()
    val reply = try {
        post(request)
    } catch (_: IOException) {
        throw CheckException(CheckFailure.Network)
    }
    when (reply.status) {
        200 -> return reply.bytes
        401 -> throw CheckException(CheckFailure.Identity)
        403 -> throw CheckException(CheckFailure.Denied)
        else -> throw CheckException(CheckFailure.Network)
    }
}
