@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package timesheet

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import timesheet.shared.*
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

@JsFun("() => window.location.pathname.startsWith('/timesheet/')")
external fun connected(): Boolean
@JsFun("() => new URLSearchParams(window.location.search).get('date') || ''")
private external fun initialDate(): String
@JsFun("() => window.crypto.randomUUID()")
private external fun uuid(): String
@JsFun("() => { window.location.replace('/wicket/'); }")
private external fun wicket()
@JsFun("dirty => { window.onbeforeunload = dirty ? e => {e.preventDefault(); e.returnValue='';} : null; }")
private external fun guard(dirty: Boolean)
@JsFun("""(url,body,done) => fetch(url,{method:'POST',credentials:'same-origin',cache:'no-store',
    signal:AbortSignal.timeout(30000),headers:{'Content-Type':'application/json','X-Timesheet':'1'},body})
    .then(async r=>done(r.status,new Uint8Array(await r.arrayBuffer()))).catch(()=>done(0,new Uint8Array()))""")
private external fun post(url: String, body: String, done: (Int, JsAny) -> Unit)
@JsFun("data => data.length")
private external fun sizeOf(data: JsAny): Int
@JsFun("(data,i) => data[i]")
private external fun readByte(data: JsAny, i: Int): Int

private suspend fun send(url: String, body: String): Pair<Int,ByteArray> =
    suspendCoroutine { continuation ->
        post(url, body) { status, data ->
            continuation.resume(status to ByteArray(sizeOf(data)) { readByte(data, it).toByte() })
        }
    }

private fun EntryBase.timing() = start?.let { "${wallTime(it)}–${wallTime(end!!)}" } ?: "${hours(seconds)} h"

private fun ConnectedWeek.activityLabel(day: DayBase, ordinal: Int, row: EntryBase): String {
    val spans = layouts.getValue(day.date).warnings(row.id)
    return "${day.date}, activity ${ordinal + 1}, ${projects.getValue(row.project).name}, " +
        "${row.timing()}, ${origins.getValue(row.id)}, ${row.status}" +
        if (spans.isEmpty()) "" else ", overlap ${spans.joinToString()}"
}

private fun ConnectedWeek.destinationLabel(day: DayBase, row: EntryBase) =
    "Activity ${day.entries.indexOf(row) + 1} · ${projects.getValue(row.project).name} · ${row.timing()} · ${row.notes.orEmpty()}"

private fun DayBase.describe(week: ConnectedWeek) = entries.joinToString(" · ") {
    (week.projects[it.project]?.name ?: it.project) + " " +
            (it.start?.let { start -> wallTime(start) + "–" + wallTime(it.end!!) } ?: "${hours(it.seconds)} h") +
            " " + it.notes.orEmpty() + " " + it.ticketNumbers.joinToString()
}.ifEmpty { "Empty day" }

@Composable
fun Editor() {
    var selection by remember { mutableStateOf(Selection(initialMonday(initialDate(), today()), null)) }
    var week by remember { mutableStateOf<ConnectedWeek?>(null) }
    var problem by remember { mutableStateOf("") }
    var restoreFocus by remember { mutableStateOf<Pair<String, String?>?>(null) }
    var draft by remember { mutableStateOf<Draft?>(null) }
    var pending by remember { mutableStateOf<DaySave?>(null) }
    var conflict by remember { mutableStateOf<DayBase?>(null) }
    var busy by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val gate = remember { LoadGate() }

    fun leave() {
        gate.begin()
        guard(false)
        week = null
        draft = null
        pending = null
        conflict = null
        wicket()
    }
    suspend fun request(body: String): ByteArray {
        val (status, data) = send("/graphql", body)
        if (status == 401 || status == 403) leave()
        check(status == 200)
        return data
    }
    fun load(next: Selection, rebase: Draft? = null) {
        val token = gate.begin()
        selection = next
        if (rebase == null) week = null
        problem = ""
        scope.launch {
            try {
                val choices = Choices.decode(request(OWNERS))
                if (!gate.current(token)) return@launch
                val owner = choices.select(next.owner)
                if (owner == null || rebase != null && owner != next.owner) {
                    week = null
                    draft = null
                    pending = null
                    conflict = null
                    selection = next.copy(owner = null)
                    problem = "No access to this owner. Refresh to load available choices."
                    return@launch
                }
                val query = WeekRequest(owner, next.monday.toString())
                val bytes = request(query.body())
                if (!gate.current(token)) return@launch
                val fresh = ConnectedWeek(query.decode(bytes), choices.names)
                if (rebase != null) {
                    val day = fresh.days.first { it.date == rebase.day.date }
                    val refreshed = rebase.refreshed(fresh, day)
                    if (refreshed == null) {
                        notice = "The activity or link is no longer available. Cancel to return to the current week."
                        return@launch
                    }
                    draft = refreshed
                    conflict = null
                    notice = "Review your draft against the refreshed day before saving."
                }
                week = fresh
                selection = next.copy(owner = fresh.owner.id)
            } catch (e: Exception) {
                if (gate.current(token)) {
                    if (rebase == null) problem = "Could not load this week. Check the connection and retry."
                    else notice = "Refresh failed. Your draft is still here."
                }
            } finally {
                if (gate.current(token)) busy = false
            }
        }
    }
    fun save(command: DaySave) {
        pending = command
        busy = true
        notice = ""
        scope.launch {
            try {
                val result = command.decode(request(command.body).decodeToString(throwOnInvalidSequence = true))
                pending = null
                when (result) {
                    is SaveResult.Accepted -> {
                        restoreFocus = draft?.let { it.day.date to it.row?.id }
                        draft = null
                        load(selection)
                    }
                    is SaveResult.Conflict -> {
                        conflict = result.current
                        notice = result.message
                    }
                    is SaveResult.Invalid -> notice = result.message
                }
            } catch (e: Exception) {
                notice = "Save unconfirmed. Retry this same edit to check its receipt."
            } finally { busy = false }
        }
    }
    LaunchedEffect(Unit) { load(selection) }
    SideEffect { guard(draft != null) }
    Surface(Modifier.fillMaxSize(), color = Color.White) {
        Column {
            val monday = selection.monday
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).height(72.dp).padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Timesheet", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = ink)
                week?.let { view ->
                    Choice(view.owner.name, view.owners) {
                        load(selection.copy(owner = it))
                    }
                }
                TextButton({ load(selection.copy(monday = monday.days(-7))) }) { Text("Previous") }
                Text("${monday.label()} – ${monday.days(6).label()} ${monday.days(6).year}",
                    fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                TextButton({ load(selection.copy(monday = monday.days(7))) }) { Text("Next") }
                Button({ load(selection.copy(monday = today().monday())) }) { Text("Today") }
                TextButton({ load(selection) }) { Text("Refresh") }
                TextButton({ wicket() }) { Text("Wicket") }
                TextButton({ scope.launch {
                    val status = send("/timesheet/logout","{}").first
                    if (status == 204 || status == 401) leave()
                    else { week = null; problem = "Sign out failed. Check your connection." }
                } }) { Text("Sign out") }
            }
            HorizontalDivider(color = rule)
            val view = week
            if (view == null) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (problem.isBlank()) CircularProgressIndicator() else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(problem)
                    Button({ load(selection) }) { Text("Retry") }
                    if (selection.owner != null) TextButton({ load(selection.copy(owner = null)) }) {
                        Text("Load default owner")
                    }
                }
            } else {
                LiveGrid(view, restoreFocus, { restoreFocus = null }) { day, row ->
                    notice = ""
                    draft = Draft.open(view, day, row)
                }
                draft?.let { current ->
                    ActivityForm(view, current, busy, pending != null, conflict, notice,
                        change = { draft = it; notice = "" },
                        cancel = {
                            restoreFocus = current.day.date to current.row?.id
                            draft = null
                            if (conflict != null || pending != null) load(selection)
                            conflict = null
                            pending = null
                        },
                        submit = {
                            if (conflict != null) {
                                busy = true
                                load(selection, current.addNumber(view))
                            } else try { save(pending ?: DaySave(current.command(view, uuid()))) }
                            catch (e: IllegalArgumentException) { notice = e.message.orEmpty() }
                        })
                }
            }
        }
    }
}

@Composable
private fun Choice(label: String, choices: Map<String,String>, select: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton({ open = true }) {
            Text(label)
            Spacer(Modifier.width(8.dp))
            Canvas(Modifier.size(9.dp, 5.dp)) {
                drawPath(androidx.compose.ui.graphics.Path().apply {
                    lineTo(size.width, 0f)
                    lineTo(size.width / 2f, size.height)
                    close()
                }, accent)
            }
        }
        DropdownMenu(open, { open = false }) {
            choices.forEach { (id, name) ->
                DropdownMenuItem(text = { Text(name) }, onClick = { open = false; select(id) })
            }
        }
    }
}

private fun ProjectBase.colour() = Color(0xff000000L or colour.removePrefix("#").toLong(16))

private val warning = Color(0xff923600)
private fun elapsed(seconds: Long) = "${seconds / 60} min" +
    if (seconds % 60 == 0L) "" else " ${seconds % 60} s"

@Composable
private fun LiveGrid(week: ConnectedWeek, restore: Pair<String, String?>?, restored: () -> Unit,
                     edit: (DayBase, EntryBase?) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val lanes = week.layouts.values.maxOf { it.width }
        val sidebar = 250.dp
        val width = maxOf(maxWidth, sidebar + axisWidth + maxOf(122.dp, 52.dp * lanes) * 7)
        val focus = remember { FocusRequester() }
        val target = restore?.second?.takeIf { id -> week.entries.any { it.id == id } }
        LaunchedEffect(week, restore) {
            if (restore != null) {
                withFrameNanos { }
                if (restore.first in week.layouts) focus.requestFocus()
                restored()
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()).width(width).fillMaxHeight()) {
            Column(Modifier.width(sidebar).fillMaxHeight().background(mist).verticalScroll(rememberScrollState())
                .padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { edit(week.days.find { it.date == today().toString() } ?: week.days.first(), null) },
                    enabled = week.owner.active,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("+ Record Activity", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
                Text("Week total", color = muted)
                Text("${hours(week.total)} h", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = ink)
                if (week.entries.isEmpty()) Text("No activities recorded this week.", color = muted)
                week.projects.values.filter { week.projectTotal(it.id) > 0 }.forEach { p ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(Modifier.size(10.dp).background(p.colour(), RoundedCornerShape(3.dp)))
                        Text(p.name, Modifier.weight(1f).padding(start = 6.dp), fontSize = 13.sp)
                        Text(hours(week.projectTotal(p.id)), fontSize = 13.sp)
                    }
                }
                HorizontalDivider()
                Text("Activities", fontWeight = FontWeight.Bold)
                week.days.forEachIndexed { index, day ->
                    val layout = week.layouts.getValue(day.date)
                    if (layout.excess > 0) {
                        Column(Modifier.fillMaxWidth().background(Color(0xffffedd5), RoundedCornerShape(8.dp))
                            .padding(10.dp)) {
                            Text("${weekdays[index]} · Provisional", fontWeight = FontWeight.Bold)
                            Text("Booked ${elapsed(layout.booked)}", fontSize = 13.sp)
                            Text("Distinct ${elapsed(layout.distinct)}", fontSize = 13.sp)
                            Text("Excess ${elapsed(layout.excess)}", fontWeight = FontWeight.Bold, color = warning)
                            Text("Resolve overlaps before finalising affected work.", fontSize = 13.sp)
                        }
                    }
                    day.entries.forEachIndexed { ordinal, row ->
                        key(row.id) {
                            val title = week.projects.getValue(row.project).name
                            val time = row.timing()
                            val origin = week.origins.getValue(row.id)
                            val clashes = layout.warnings(row.id)
                            val label = week.activityLabel(day, ordinal, row)
                            var focused by remember { mutableStateOf(false) }
                            Column(Modifier.fillMaxWidth()
                                .then(if (target == row.id) Modifier.focusRequester(focus) else Modifier)
                                .onFocusChanged { focused = it.isFocused }
                                .background(if (focused) Color(0xffdbeafe) else Color.Transparent)
                                .semantics { contentDescription = label }
                                .clickable { edit(day, row) }.padding(5.dp)) {
                                Text("${weekdays[index]} · ${ordinal + 1}   $time", color = accent, fontSize = 13.sp)
                                Text("$title · $origin", fontSize = 13.sp)
                                if (clashes.isNotEmpty()) Text("Overlap ${clashes.joinToString()}", color = warning, fontSize = 13.sp)
                                TicketLabels(week, row)
                                if (row.status != "Ready") Text(row.status, color = warning, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
            Column(Modifier.weight(1f)) {
                Row(Modifier.height(80.dp), verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.width(axisWidth))
                    week.days.forEachIndexed { index, day ->
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${weekdays[index]}  ${day.date.takeLast(2)}", fontWeight = FontWeight.Bold,
                                color = if (day.date == today().toString()) accent else ink)
                            TextButton({ edit(day, null) }, enabled = week.owner.active,
                                modifier = if (target == null && restore?.first == day.date)
                                    Modifier.focusRequester(focus) else Modifier) { Text("Record") }
                        }
                    }
                }
                val first = week.entries.mapNotNull { it.start }.minOrNull() ?: 32400
                val scroll = rememberScrollState()
                val density = androidx.compose.ui.platform.LocalDensity.current
                LaunchedEffect(week) { scroll.scrollTo(with(density) { (hour * maxOf(0, first / 3600 - 1)).roundToPx() }) }
                Row(Modifier.weight(1f).verticalScroll(scroll)) {
                    Column(Modifier.width(axisWidth), horizontalAlignment = Alignment.CenterHorizontally) {
                        repeat(24) { Text(clock(it * 60), Modifier.height(hour), color = muted, fontSize = 12.sp) }
                    }
                    week.days.forEachIndexed { index, day ->
                        BoxWithConstraints(Modifier.weight(1f).height(hour * 24).background(if (index >= 5) mist else Color.White)) {
                            VerticalDivider(color = rule)
                            Column { repeat(24) { Box(Modifier.height(hour)) { HorizontalDivider(color = rule) } } }
                            day.entries.forEachIndexed { ordinal, row ->
                                row.start?.let { start ->
                                    val project = week.projects.getValue(row.project)
                                    val color = project.colour()
                                    val layout = week.layouts.getValue(day.date)
                                    val lane = layout.lane(row.id)
                                    val laneWidth = maxWidth / lane.count
                                    val height = hour * (row.seconds / 3600f)
                                    val overlaps = layout.warnings(row.id).isNotEmpty()
                                    Row(Modifier.offset(x = laneWidth * lane.index, y = hour * (start / 3600f))
                                        .width(laneWidth).height(height).padding(horizontal = 2.dp).clipToBounds()
                                        .background(if (height < 16.dp) color else color.copy(alpha = .17f), RoundedCornerShape(3.dp))
                                        .semantics { contentDescription = week.activityLabel(day, ordinal, row) }
                                        .clickable { edit(day, row) }) {
                                        Spacer(Modifier.width(4.dp).fillMaxHeight().background(if (overlaps) warning else color))
                                        if (height >= 16.dp) Column(Modifier.padding(horizontal = 3.dp)) {
                                            Text((if (overlaps) "! " else "") + project.name, maxLines = 1, fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold)
                                            Text("${wallTime(start)}–${wallTime(row.end!!)}", fontSize = 11.sp)
                                            TicketLabels(week, row)
                                            Text(row.notes.orEmpty(), fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                HorizontalDivider()
                Row(Modifier.heightIn(max = 140.dp).verticalScroll(rememberScrollState())) {
                    Text("No start", Modifier.width(axisWidth).padding(6.dp), fontSize = 12.sp, color = muted)
                    week.days.forEach { day ->
                        Column(Modifier.weight(1f)) {
                            day.entries.filter { it.start == null }.forEach { row ->
                                TextButton({ edit(day, row) }) {
                                    Text(week.projects.getValue(row.project).name + " · " + hours(row.seconds) + " h")
                                }
                            }
                        }
                    }
                }
                HorizontalDivider()
                Row(Modifier.height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Total", Modifier.width(axisWidth).padding(6.dp), color = muted, fontSize = 13.sp)
                    week.days.forEach { day ->
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Text(hours(day.entries.sumOf { it.seconds }) + " h", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityForm(week: ConnectedWeek, draft: Draft, busy: Boolean, retry: Boolean,
                        conflict: DayBase?, notice: String, change: (Draft) -> Unit,
                        cancel: () -> Unit, submit: () -> Unit) {
    val row = draft.row
    val project = week.projects[draft.project]
    val title = when {
        draft.deleting -> "Delete activity?"
        draft.boundary -> "Adjust boundary"
        row == null -> "Record Activity"
        else -> "Edit Activity"
    }
    AlertDialog(
        properties = DialogProperties(dismissOnClickOutside = false, dismissOnBackPress = !busy && !retry),
        onDismissRequest = { if (!busy && !retry) cancel() },
        modifier = Modifier.onPreviewKeyEvent {
            if (!busy && !retry && it.key == Key.Escape && it.type == KeyEventType.KeyDown) {
                cancel()
                true
            } else false
        },
        title = { Text("$title · " + draft.day.date, fontSize = 20.sp) },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (row != null) {
                    Text("${week.origins.getValue(row.id)} · ${row.id}", fontSize = 12.sp, color = muted)
                    val clashes = week.layouts.getValue(draft.day.date).warnings(row.id)
                    if (clashes.isNotEmpty()) Text("Saved overlap ${clashes.joinToString()}", color = warning)
                }
                if (notice.isNotBlank()) Text(notice, color = MaterialTheme.colorScheme.error)
                if (conflict != null) {
                    Text("Original day · " + draft.day.describe(week))
                    Text("Current day · " + conflict.describe(week))
                    val duration = if (draft.from.isNotBlank()) "${draft.from}–${draft.until}"
                        else draft.amount + if (week.minuteRule) " min" else " h"
                    val numbers = draft.tickets.map { it } +
                        draft.newNumbers + listOfNotNull(draft.number.takeIf { it.isNotBlank() })
                    draft.transfer?.let { Text("Move link ${it.ticketNumber} to ${it.destination}") }
                    Text("Your draft · ${project?.name} $duration ${draft.notes} " + numbers.joinToString())
                } else if (busy) LinearProgressIndicator()
                else if (retry) Text("Retry uses the original operation ID. Check the refreshed day if you cancel.")
                else if (draft.transfer != null) {
                    val destination = draft.day.entries.first { it.id == draft.transfer.destination }
                    Text(draft.transfer.ticketNumber)
                    Text("Move this ticket to " + week.destinationLabel(draft.day, destination) + "?")
                }
                else if (draft.deleting) Text("Remove this activity and its ticket links from " + project?.name + "?")
                else if (draft.boundary) {
                    OutlinedTextField(draft.until, { change(draft.copy(until = it)) }, label = { Text("Shared time") })
                } else {
                    if (row == null) {
                        val dateChoices = week.days.mapIndexed { index, day ->
                            val date = day.date
                            date to "${weekdays[index]} $date"
                        }.toMap()
                        Choice(dateChoices.getValue(draft.day.date), dateChoices) { date ->
                            change(draft.copy(day = week.days.first { it.date == date }))
                        }
                    }
                    val options = week.projects.values.filter {
                        it.active && (row == null || draft.tickets.isEmpty() || it.client == project?.client)
                    }
                    Choice(project?.name ?: "Choose a project", options.associate { it.id to (it.clientName + " / " + it.name) }) {
                        change(draft.selectProject(week, it))
                    }
                    if (row != null && draft.tickets.isNotEmpty()) Text("Remove links before switching clients.", color = muted)
                    if (row != null) Text(row.status, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (week.owner.recordsTimes) {
                            OutlinedTextField(draft.from, { change(draft.copy(from = it)) }, Modifier.weight(1f),
                                label = { Text("Start") }, singleLine = true)
                            OutlinedTextField(draft.until, { change(draft.copy(until = it)) }, Modifier.weight(1f),
                                label = { Text("End") }, singleLine = true)
                        } else {
                            OutlinedTextField(draft.amount, { change(draft.copy(amount = it)) }, Modifier.weight(1f),
                                label = { Text(if (week.minuteRule) "Minutes" else "Hours") }, singleLine = true)
                        }
                    }
                    OutlinedTextField(draft.notes, { change(draft.copy(notes = it)) }, Modifier.fillMaxWidth(),
                        label = { Text("Notes") }, minLines = 3, maxLines = 6)
                    val incompatible = draft.incompatibleTickets(week)
                    if (incompatible.isNotEmpty()) {
                        Text("Resolve links outside this client before saving.", color = MaterialTheme.colorScheme.error)
                        incompatible.forEach { id ->
                            val label = id
                            OutlinedButton({ change(draft.copy(tickets = draft.tickets - id)) }) { Text("Remove $label") }
                        }
                        if (row != null) OutlinedButton({ change(draft.keepSavedMembership()) }) {
                            Text("Restore saved project and tickets")
                        }
                    }
                    Text("Tickets · " + project?.clientName.orEmpty(), fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        week.eligible(draft.project).forEach { ticket ->
                            val selected = ticket.ticketNumber in draft.tickets
                            val label = listOfNotNull(ticket.ticketNumber, ticket.summary).joinToString(" · ")
                            TicketChip(label, selected) {
                                change(draft.copy(tickets = if (selected) draft.tickets - ticket.ticketNumber else draft.tickets + ticket.ticketNumber))
                            }
                        }
                        draft.newNumbers.forEach { number ->
                            TicketChip(number, true) { change(draft.copy(newNumbers = draft.newNumbers - number)) }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val tooLong = draft.enteredNumber(week).length > 255
                        OutlinedTextField(draft.number, { change(draft.copy(number = it.uppercase())) }, Modifier.weight(1f),
                            label = { Text("New ticket number") }, singleLine = true, isError = tooLong,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { change(draft.addNumber(week)) }))
                        OutlinedButton({ change(draft.addNumber(week)) }, enabled = draft.number.isNotBlank() && !tooLong) {
                            Text("+ Add ticket")
                        }
                    }
                    if (draft.enteredNumber(week).length > 255) {
                        Text("Use at most 255 characters including the ticket prefix", color = MaterialTheme.colorScheme.error)
                    } else project?.ticketPrefix?.let { prefix ->
                        Text("Default prefix $prefix · Enter 001 for ${draft.enteredNumber(week, "001")}", color = muted, fontSize = 12.sp)
                    }
                    if (row != null && draft == Draft.open(week, draft.day, row)) {
                        row.ticketNumbers.forEach { link ->
                            val eligible = draft.day.entries.filter { other ->
                                val target = week.projects.getValue(other.project)
                                target.active && target.client == project?.client &&
                                    link !in other.ticketNumbers
                            }
                            if (eligible.isNotEmpty()) Choice("Move ${link} to…",
                                eligible.associate { it.id to week.destinationLabel(draft.day, it) }) {
                                change(draft.copy(transfer = LinkTransfer(link, it)))
                            }
                        }
                    }
                    if (row != null) Row {
                        TextButton({ change(draft.keepSavedMembership().copy(deleting = true)) }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                        if (week.adjacent(draft.day, row) != null) TextButton(
                            onClick = { change(draft.copy(boundary = true)) },
                            enabled = draft.canMoveBoundary(week)
                        ) { Text("Move boundary") }
                    }
                }
            }
        },
        dismissButton = {
            OutlinedButton(onClick = cancel, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        },
        confirmButton = { Button(submit, enabled = !busy) {
            Text(when {
                conflict != null -> "Refresh draft"
                retry -> "Retry"
                draft.deleting -> "Confirm delete"
                row == null -> "Record"
                else -> "Save"
            })
        } })
}


@Composable
private fun TicketChip(label: String, selected: Boolean, toggle: () -> Unit) {
    FilterChip(selected = selected, onClick = toggle, shape = RoundedCornerShape(16.dp),
        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = accent, selectedLabelColor = Color.White),
        label = { Text(if (selected) "$label  ×" else "+  $label") })
}

@Composable
private fun TicketLabels(week: ConnectedWeek, row: EntryBase) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        row.ticketNumbers.forEach { link ->
            val number = link
            Text(number, Modifier.background(Color(0xffdee9ff), RoundedCornerShape(8.dp))
                .padding(horizontal = 6.dp, vertical = 1.dp), color = Color(0xff214da1), fontSize = 11.sp)
        }
    }
}
