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
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.danhaywood.timesheetapp.ui.theme.TimesheetAppTheme

internal class TimelineViewModel(application: Application) : AndroidViewModel(application) {
    private val database = TimesheetDatabase.builder(application, "timesheet-identity.db").addCallback(starterCallback).build()
    private val connection = BackendConnection(
        viewModelScope,
        ConnectionFile(application.noBackupFilesDir.resolve("backend-connection")),
        database.identities()::ownerIds
    )
    val screen = WorkingTimeline(RoomDayStore(database), viewModelScope, connection)

    override fun onCleared() {
        database.close()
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
    private val dateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = model.screen.refreshToday()
    }

    override fun onStart() {
        super.onStart()
        if (sample) return
        registerReceiver(dateReceiver, IntentFilter().apply {
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }, RECEIVER_NOT_EXPORTED)
        model.screen.start()
    }

    override fun onResume() {
        super.onResume()
        if (!sample) model.screen.refreshToday()
    }

    override fun onStop() {
        if (!sample) {
            unregisterReceiver(dateReceiver)
            model.screen.stop()
        }
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TimesheetAppTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val modifier = Modifier.padding(innerPadding)
                    if (sample) {
                        DailyTimeline(modifier, sampleModel.day)
                    } else WorkingDay(modifier, model.screen)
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
