package com.danhaywood.timesheetapp

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.viewModels
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.lifecycleScope
import androidx.compose.runtime.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.danhaywood.timesheetapp.ui.theme.TimesheetAppTheme

internal class TimelineViewModel(
    application: Application,
    private val database: TimesheetDatabase,
    private val settings: ConnectionSettings,
    private val transport: MobileTransport = ServeTransport,
    private val favouriteStore: ProjectFavourites = ProjectFavourites(),
    private val checkDate: () -> java.time.LocalDate = { java.time.LocalDate.now() }
) : AndroidViewModel(application) {
    private val runtime = if (transport === ServeTransport && SyncRuntime.get(application).db === database)
        SyncRuntime.get(application) else null
    constructor(app: Application) : this(app, SyncRuntime.get(app).db, SyncRuntime.get(app).sync.settings,
        favouriteStore = ProjectFavourites(app.noBackupFilesDir.resolve("project-favourites")))

    fun visibility(visible: Boolean) = runtime?.visibility(visible)

    var screen by mutableStateOf<WorkingTimeline?>(null)
        private set
    var setup by mutableStateOf<BackendConnection?>(null)
        private set
    var failed by mutableStateOf(false)
        private set

    init { load() }

    fun load() {
        failed = false
        viewModelScope.launch {
            try {
                val state = database.installation().read().state
                val connection = BackendConnection(viewModelScope, settings, database.identities()::ownerIds,
                    transport, state == SetupState.Legacy, runtime?.sync ?: SyncCoordinator(database,settings,transport), checkDate)
                if (state == SetupState.Pending) setup = connection else open(connection)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                failed = true
            }
        }
    }

    fun confirm() {
        val connection = setup ?: return
        connection.confirm(database) { open(connection) }
    }

    private fun open(connection: BackendConnection) {
        connection.runtime = runtime
        val preferences = getApplication<Application>().getSharedPreferences("timeline", 0)
        screen = WorkingTimeline(RoomDayStore(database), viewModelScope, connection, favouriteStore,
            zoomPreferences = preferences).also { runtime?.attach(it) }
        setup = null
    }

    override fun onCleared() {
        if (runtime == null) database.close() else screen?.let(runtime::detach)
    }
}

// Retain the in-memory sample on rotation without ever opening the working database.
internal class SampleTimelineViewModel(state: SavedStateHandle) : ViewModel() {
    val day = if (state.get<Boolean>("clients") == true) SampleDay.clientDay() else TimelineDay()
}

class MainActivity : ComponentActivity() {
    private val sampleModel by viewModels<SampleTimelineViewModel>()
    private val model by viewModels<TimelineViewModel>()
    private val sample by lazy { BuildConfig.DEBUG && intent.getBooleanExtra("sample", false) }
    private var restoring = false
    private var starting: Job? = null
    private var running: WorkingTimeline? = null
    private val dateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) { running?.refreshToday() }
    }

    override fun onStart() {
        super.onStart()
        if (sample) return
        starting = lifecycleScope.launch {
            val timeline = snapshotFlow { model.screen }.filterNotNull().first()
            running = timeline
            registerReceiver(dateReceiver, IntentFilter().apply {
                addAction(Intent.ACTION_DATE_CHANGED)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            }, RECEIVER_NOT_EXPORTED)
            timeline.start()
            if (!restoring) model.visibility(true)
            restoring = false
        }
    }

    override fun onResume() {
        super.onResume()
        if (!sample) running?.refreshToday()
    }

    override fun onStop() {
        starting?.cancel()
        running?.let {
            unregisterReceiver(dateReceiver)
            if (!isChangingConfigurations) model.visibility(false)
            it.stop()
            running = null
        }
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        restoring = savedInstanceState != null && !sample && model.screen != null
        enableEdgeToEdge()
        setContent {
            TimesheetAppTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val modifier = Modifier.padding(innerPadding)
                    if (sample) {
                        DailyTimeline(modifier, sampleModel.day)
                    } else {
                        val timeline = model.screen
                        if (timeline != null) WorkingDay(modifier, timeline)
                        else FirstLaunch(modifier, model)
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TimelinePreview() {
    TimesheetAppTheme {
        DailyTimeline()
    }
}
