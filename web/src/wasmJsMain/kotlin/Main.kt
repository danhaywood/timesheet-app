package timesheet

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.ComposeViewport
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

internal val ink = Color(0xFF17243B)
internal val muted = Color(0xFF56677F)
internal val accent = Color(0xFF315BCE)
internal val rule = Color(0xFFE2E7F0)
internal val mist = Color(0xFFF6F8FC)
private val months = "Jan Feb Mar Apr May Jun Jul Aug Sep Oct Nov Dec".split(" ")
internal val weekdays = "Mon Tue Wed Thu Fri Sat Sun".split(" ")
internal val axisWidth = 64.dp
internal val hour = 66.dp
private const val firstHour = 8
private const val lastHour = 18

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    ComposeViewport {
        MaterialTheme(colorScheme = lightColorScheme(primary = accent, onSurface = ink)) {
            if (connected()) Editor() else WeeklyPreview()
        }
    }
}

internal fun today() = Clock.System.todayIn(TimeZone.currentSystemDefault())

internal fun LocalDate.label() = "$day ${months[month.ordinal]}"

@Composable
private fun WeeklyPreview() {
    var current by remember { mutableStateOf(today()) }
    var monday by remember { mutableStateOf(current.monday()) }
    val calendar = remember { SampleCalendar(current) }
    val days = remember(monday) { calendar.week(monday) }
    val sunday = days.last().date
    val startYear = if (monday.year == sunday.year) "" else " ${monday.year}"

    Surface(Modifier.fillMaxSize(), color = Color.White) {
        Column {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).width(maxOf(maxWidth, 560.dp)).height(76.dp).padding(horizontal = 24.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    if (this@BoxWithConstraints.maxWidth >= 880.dp) {
                        Row(Modifier.size(34.dp).background(accent, RoundedCornerShape(10.dp)),
                            horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically) {
                            for (height in listOf(11, 20, 15)) {
                                Spacer(Modifier.width(4.dp).height(height.dp).background(Color.White, CircleShape))
                            }
                        }
                        Text("Timesheet", Modifier.padding(start = 10.dp), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text("Sample week", Modifier.padding(start = 16.dp).background(mist, CircleShape)
                            .padding(horizontal = 12.dp, vertical = 5.dp), color = muted, fontSize = 13.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { monday = monday.days(-7) }) { Text("Previous") }
                    Text("${monday.label()}$startYear – ${sunday.label()} ${sunday.year}",
                        Modifier.padding(horizontal = 14.dp), fontWeight = FontWeight.SemiBold, fontSize = 19.sp)
                    TextButton(onClick = { monday = monday.days(7) }) { Text("Next") }
                    Button(onClick = {
                        current = today()
                        monday = current.monday()
                    }, modifier = Modifier.padding(start = 12.dp), shape = RoundedCornerShape(10.dp)) { Text("Today") }
                }
            }
            HorizontalDivider(color = rule)
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val width = maxOf(maxWidth, 1080.dp)
                Row(Modifier.horizontalScroll(rememberScrollState()).width(width).fillMaxHeight()) {
                    Palette(days)
                    VerticalDivider(color = rule)
                    Column(Modifier.weight(1f)) {
                        Row(Modifier.height(84.dp)) {
                            Box(Modifier.width(axisWidth).fillMaxHeight(), contentAlignment = Alignment.Center) {
                                Text("Time", fontSize = 12.sp, color = muted)
                            }
                            days.forEachIndexed { index, day ->
                                val selected = current == day.date
                                Column(Modifier.weight(1f).fillMaxHeight(),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(weekdays[index], fontSize = 13.sp, color = if (selected) accent else muted)
                                    Box(Modifier.size(36.dp).background(if (selected) accent else Color.Transparent,
                                        CircleShape), contentAlignment = Alignment.Center) {
                                        Text(day.date.day.toString(), fontSize = 20.sp, fontWeight = FontWeight.Bold,
                                            color = if (selected) Color.White else ink)
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = rule)
                        Row(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                            Column(Modifier.width(axisWidth), horizontalAlignment = Alignment.CenterHorizontally) {
                                for (h in firstHour until lastHour) {
                                    Text(clock(h * 60), Modifier.height(hour).padding(top = 4.dp),
                                        fontSize = 12.sp, color = muted)
                                }
                            }
                            days.forEachIndexed { index, day ->
                                DayColumn(day, index >= 5, Modifier.weight(1f))
                            }
                        }
                        HorizontalDivider(color = rule)
                        Row(Modifier.height(54.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.width(axisWidth), contentAlignment = Alignment.Center) {
                                Text("Total", fontSize = 12.sp, color = muted)
                            }
                            days.forEach { day ->
                                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    Text(duration(day.minutes), fontWeight = FontWeight.SemiBold,
                                        color = if (day.minutes == 0) muted else ink)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Palette(days: List<Day>) {
    val entries = days.flatMap { it.activities }
    val totals = Project.entries.associateWith { project ->
        entries.filter { it.project == project }.sumOf { it.minutes }
    }
    Column(Modifier.width(210.dp).fillMaxHeight().background(mist)
        .verticalScroll(rememberScrollState()).padding(22.dp)) {
        Text("Week total", color = muted, fontSize = 14.sp)
        Text(duration(days.sumOf { it.minutes }), fontWeight = FontWeight.Bold, fontSize = 32.sp,
            lineHeight = 44.sp)
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp).height(8.dp).clip(CircleShape).background(rule)) {
            for ((project, minutes) in totals) {
                if (minutes == 0) continue
                Spacer(Modifier.weight(minutes.toFloat()).fillMaxHeight()
                    .background(Color(project.argb)))
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("Projects", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        for ((project, minutes) in totals) {
            Row(Modifier.fillMaxWidth().height(42.dp), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.size(11.dp).background(Color(project.argb), CircleShape))
                Text(project.name, Modifier.padding(start = 9.dp).weight(1f), fontSize = 14.sp)
                Text(duration(minutes),
                    fontSize = 13.sp, color = muted)
            }
        }
    }
}

@Composable
private fun DayColumn(day: Day, weekend: Boolean, modifier: Modifier) {
    Box(modifier.height(hour * (lastHour - firstHour)).background(if (weekend) mist else Color.White)) {
        VerticalDivider(color = rule)
        Column {
            repeat(lastHour - firstHour) {
                Box(Modifier.height(hour)) {
                    HorizontalDivider(Modifier.align(Alignment.Center), color = rule.copy(alpha = .5f))
                    HorizontalDivider(Modifier.align(Alignment.BottomCenter), color = rule)
                }
            }
        }
        for (activity in day.activities) {
            ActivityBlock(activity, Modifier.offset(y = hour * ((activity.start - firstHour * 60) / 60f))
                .height(hour * (activity.minutes / 60f)).fillMaxWidth())
        }
    }
}

@Composable
private fun ActivityBlock(activity: Activity, modifier: Modifier) {
    val colour = Color(activity.project.argb)
    Row(modifier.padding(horizontal = 4.dp, vertical = 2.dp).clip(RoundedCornerShape(7.dp))
        .background(colour.copy(alpha = .13f))) {
        Spacer(Modifier.width(4.dp).fillMaxHeight().background(colour))
        Column(Modifier.padding(7.dp)) {
            Text(activity.project.name, fontSize = 14.sp, lineHeight = 19.sp,
                fontWeight = FontWeight.Bold, color = ink)
            Text("${clock(activity.start)}–${clock(activity.end)}", fontSize = 12.sp,
                lineHeight = 18.sp, color = ink)
        }
    }
}
