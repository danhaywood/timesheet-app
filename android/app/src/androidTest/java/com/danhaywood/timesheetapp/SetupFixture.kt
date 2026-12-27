package com.danhaywood.timesheetapp

import android.app.Activity
import android.app.Application
import android.os.Bundle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.core.app.ApplicationProvider
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.rules.ExternalResource

// Install the real ViewModel with private test storage before MainActivity starts.
// No test address, network bypass or fixture selector is exposed in the app.
internal class SetupFixture(private val established: Boolean = false) : ExternalResource(),
    Application.ActivityLifecycleCallbacks {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val name = "first-launch-${UUID.randomUUID()}"
    private val stars = app.cacheDir.resolve("$name-stars")
    val settings = ConnectionFile(app.cacheDir.resolve(name))
    @Volatile var reply = MobileReply(200, mobileFixture().toByteArray())
    @Volatile var activityReply = MobileReply(403)
    @Volatile var catalogueReply: MobileReply? = null
    @Volatile var beforeReply: suspend () -> Unit = {}
    val calls = java.util.concurrent.atomic.AtomicInteger()
    lateinit var model: TimelineViewModel

    fun database(use: suspend (TimesheetDatabase) -> Unit) = runBlocking {
        val db = TimesheetDatabase.open(app, name)
        try { use(db) } finally { db.close() }
    }

    override fun before() {
        if (established) database { it.installAssociated(downloadFixture()) }
        app.registerActivityLifecycleCallbacks(this)
    }

    override fun after() {
        app.unregisterActivityLifecycleCallbacks(this)
        app.deleteDatabase(name)
        app.cacheDir.resolve(name).delete()
        stars.delete()
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
        if (activity !is MainActivity || activity.intent.getBooleanExtra("sample", false)) return
        model = ViewModelProvider(activity, viewModelFactory {
            initializer {
                TimelineViewModel(app, TimesheetDatabase.open(app, name), settings,
                    MobileTransport { request ->
                        calls.incrementAndGet()
                        beforeReply()
                        val body = okio.Buffer().also { request.body!!.writeTo(it) }.readUtf8()
                        if (body == timesheet.shared.MyCatalogueRequest.body()) {
                            catalogueReply ?: if (reply.status == 200 && reply.bytes.decodeToString().contains("typedWeek"))
                                MobileReply(200, catalogueFixture(reply.bytes.decodeToString())) else reply
                        } else if ("MyActivity" in body) activityReply else {
                            check(body.contains("MyWeek"))
                            reply
                        }
                    }, ProjectFavourites(stars)) { setupMonday }
            }
        })[TimelineViewModel::class.java]
    }

    override fun onActivityStarted(activity: Activity) {}
    override fun onActivityResumed(activity: Activity) {}
    override fun onActivityPaused(activity: Activity) {}
    override fun onActivityStopped(activity: Activity) {}
    override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) {}
    override fun onActivityDestroyed(activity: Activity) {}
}
