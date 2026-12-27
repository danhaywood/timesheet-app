package com.danhaywood.timesheetapp

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import kotlin.math.roundToInt
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val Project.color get() = Color(argb)

@Composable
internal fun WorkingDay(modifier: Modifier, screen: WorkingTimeline) {
    DailyTimeline(modifier, screen.day ?: screen.loadingDay, screen)
    screen.manager?.let { ProjectsDialog(screen, it) }
    screen.report?.let { TotalsDialog(it, screen::closeTotals) }
}

@Composable
internal fun DailyTimeline(
    modifier: Modifier = Modifier,
    day: TimelineDay = remember { TimelineDay() },
    screen: WorkingTimeline? = null
) {
    val density = LocalDensity.current
    val zoom = remember(density, screen) {
        with(density) {
            val unit = maxOf(20.dp.toPx(), 18.sp.toPx() + 2.dp.toPx())
            val inset = 14.sp.roundToPx()
            val previous = screen?.viewport
            TimelineZoom(unit, inset, screen?.zoomPreferences).also { next ->
                if (previous != null) next.change(previous.factor, 0f,
                    previous.axis.anchor(previous.scroll.value, 0f), 0)
                screen?.viewport = next
            }
        }
    }
    val scroll = zoom.scroll
    val paletteScroll = rememberScrollState()
    val gestures = remember(day, screen) { TimelineGestures(day, screen, paletteScroll) }
    androidx.compose.runtime.DisposableEffect(gestures) {
        screen?.gestureOwner = gestures
        onDispose { if (screen?.gestureOwner === gestures) screen.gestureOwner = null }
    }
    val preview = screen?.connection?.preview
    val server = preview?.server == true
    val editable = !server && screen?.editable != false
    LaunchedEffect(screen?.status) {
        if (screen?.status == StorageStatus.SaveFailed || screen?.status == StorageStatus.ReadFailed) {
            gestures.dismiss()
        }
    }
    LaunchedEffect(screen?.manager) {
        if (screen?.manager != null) gestures.dismiss()
    }
    LaunchedEffect(screen?.manager, screen?.favourites?.revealTop) {
        if (screen != null && screen.manager == null && screen.favourites.revealTop) {
            paletteScroll.scrollTo(0)
            screen.favourites.revealTop = false
        }
    }
    BackHandler(gestures.selected != null || gestures.range != null) { gestures.dismiss() }
    LaunchedEffect(scroll.isScrollInProgress) {
        if (scroll.isScrollInProgress) gestures.dismiss(keepRange = true)
    }
    if (gestures.choices.isNotEmpty() && editable) TimeChoices(gestures)
    if (gestures.boundaryOptions.isNotEmpty() && editable) BoundaryChoices(gestures)
    day.editor?.let { AllocationEditor(it, day, screen) }
    LaunchedEffect(day, day.deleted) {
        if (day.deleted) {
            kotlinx.coroutines.delay(4000)
            day.deleted = false
        }
    }

    Column(modifier.fillMaxSize().gridZoom(gestures, zoom)) {
        Header(zoom, gestures, screen)
        HorizontalDivider()
        if (server) {
            val week = preview.cached
            if (week == null) {
                PreviewStatus(preview, screen.date)
            } else {
                val entries = remember(week, screen.date) { week.activities(screen.date) }
                TimeGrid(zoom.axis, scroll, gestures, Modifier.weight(1f).fillMaxWidth()) {
                    ServerCards(zoom.axis, entries)
                    if (entries.isEmpty()) {
                        Text("No activities", Modifier.align(Alignment.TopCenter)
                            .offset { IntOffset(0, scroll.value + 16.dp.roundToPx()) }
                            .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(8.dp))
                            .padding(8.dp))
                    }
                }
            }
        } else Row(Modifier.weight(1f).then(if (editable) Modifier.timelineGestures(gestures, zoom) else Modifier)) {
            TimeGrid(zoom.axis, scroll, gestures, Modifier.weight(1f))
            VerticalDivider()
            Palette(gestures)
        }
    }
}

@Composable
private fun TimeChoices(gestures: TimelineGestures) {
    fun close() { gestures.choices = emptyList() }
    ChoiceDialog("Choose a time", ::close) {
        gestures.choices.forEachIndexed { i, (range, entry) ->
            TextButton(onClick = {
                close()
                if (entry == null) gestures.tapSlot(range.start) else gestures.edit(entry)
            }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                val label = range.label + " · " + (entry?.project?.let(gestures.day::label) ?: "Free")
                val clash = entry != null && gestures.lanes[entry.id.toString()]?.overlaps == true
                Text(if (clash) "${i+1}. $label · ${entry?.origin} · ${entry?.description.orEmpty()}" else label,
                    Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun Header(zoom: TimelineZoom, gestures: TimelineGestures, screen: WorkingTimeline?) {
    val preview = screen?.connection?.preview
    val navigate = screen?.canNavigate == true && !gestures.touching && !gestures.moving &&
        gestures.preview == null && gestures.handover == null && gestures.editing == null
    val percentage = "${(zoom.factor * 100).roundToInt()}%"
    fun applyZoom(value: Float) {
        gestures.dismiss(keepRange = true)
        zoom.change(value)
    }
    val colors = MaterialTheme.colorScheme
    val idle = gestures.range == null && gestures.preview == null && gestures.handover == null &&
        gestures.selected == null && gestures.message == null && gestures.choices.isEmpty()
    val historyEnabled = gestures.editable && !gestures.touching && !gestures.moving &&
        gestures.preview == null && gestures.handover == null && gestures.editing == null
    Column(Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
        if (screen != null) {
            WorkingHeaderRow(screen, navigate, navigate && idle && screen.editable) {
                LocalHistory(gestures, historyEnabled, gestures.day)
            }
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Sample day", Modifier.weight(1f).background(colors.secondaryContainer, RoundedCornerShape(20.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                    color = colors.onSecondaryContainer, style = MaterialTheme.typography.labelMedium)
                LocalHistory(gestures, historyEnabled, gestures.day)
                AboutButton(null, enabled = !gestures.touching && gestures.editing == null)
            }
        }
        if (screen == null) Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                SampleDay.date.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.UK)),
                Modifier.weight(1f), style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            ResetZoom(percentage) { applyZoom(1f) }
        }
        @Composable
        fun ZoomControls(modifier: Modifier) {
            Row(
                modifier.background(colors.surfaceContainerHigh, RoundedCornerShape(14.dp)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OverlapButton(gestures, screen)
                val smaller = Zoom.smaller(zoom.factor)
                val larger = Zoom.larger(zoom.factor)
                HeaderHint("Zoom out") {
                    IconButton(
                        onClick = { smaller?.let(::applyZoom) }, enabled = smaller != null,
                        modifier = Modifier.semantics { contentDescription = "Zoom out" }
                    ) { Text("−", style = MaterialTheme.typography.headlineSmall) }
                }
                Slider(
                    value = zoom.factor,
                    valueRange = Zoom.range,
                    onValueChange = {
                        gestures.dismiss(keepRange = true)
                        zoom.slide(it)
                    },
                    onValueChangeFinished = zoom::finishSlide,
                    modifier = Modifier.weight(1f).semantics {
                        contentDescription = "Timeline zoom"
                        stateDescription = percentage
                    }
                )
                HeaderHint("Zoom in") {
                    IconButton(
                        onClick = { larger?.let(::applyZoom) }, enabled = larger != null,
                        modifier = Modifier.semantics { contentDescription = "Zoom in" }
                    ) { Text("+", style = MaterialTheme.typography.headlineSmall) }
                }
            }
        }
        when {
            screen == null -> {
                ZoomControls(Modifier.fillMaxWidth())
                EditBar(gestures)
            }
            preview?.server != true && !screen.editable && screen.status != StorageStatus.Loading ->
                StorageBar(screen)
            preview?.server != true && !idle -> EditBar(gestures)
            else -> BoxWithConstraints(Modifier.fillMaxWidth()) {
                val wrap = maxWidth < 352.dp || LocalDensity.current.fontScale > 1.25f
                @Composable fun ZoomRow(modifier: Modifier) {
                    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
                        ZoomControls(Modifier.weight(1f))
                        ResetZoom(percentage) { applyZoom(1f) }
                    }
                }
                if (wrap) Column {
                    ZoomRow(Modifier.fillMaxWidth())
                    TimelineStatus(screen, Modifier.fillMaxWidth())
                } else Row(verticalAlignment = Alignment.CenterVertically) {
                    ZoomRow(Modifier.weight(3f))
                    TimelineStatus(screen, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun LocalHistory(gestures: TimelineGestures, available: Boolean, day: TimelineDay) {
    HeaderIcon(R.drawable.ic_undo, "Undo", available && day.canUndo) {
        gestures.dismiss()
        day.undo()
    }
    HeaderIcon(R.drawable.ic_redo, "Redo", available && day.canRedo) {
        gestures.dismiss()
        day.redo()
    }
}

@Composable
private fun ResetZoom(percentage: String, reset: () -> Unit) {
    TextButton(
        onClick = reset,
        modifier = Modifier.widthIn(min = 76.dp).semantics { contentDescription = "Reset zoom" },
        contentPadding = PaddingValues(horizontal = 4.dp)
    ) { Text(percentage, fontWeight = FontWeight.Bold) }
}

@Composable
private fun EditBar(gestures: TimelineGestures) {
    val colors = MaterialTheme.colorScheme
    val range = gestures.range
    val candidate = gestures.preview
    val pair = gestures.handover
    val error = gestures.message
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        if (range != null) {
            Column(Modifier.weight(1f)) {
                Text("${range.label} · ${range.end - range.start} min",
                    style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text(error ?: "Tap a project to assign", style = MaterialTheme.typography.labelSmall,
                    color = if (error == null) colors.primary else colors.error)
            }
            if (gestures.gap != null) {
                TextButton(onClick = gestures::fillGap) { Text("Fill gap") }
            }
            TextButton(onClick = { gestures.dismiss() }) { Text("Cancel") }
        } else {
            val hint = when {
                pair != null -> "${pair.left.timeRange}  ·  ${pair.right.timeRange}"
                candidate != null -> listOf(candidate.timeRange, error ?: gestures.day.label(candidate.project)).joinToString("  ·  ")
                error != null -> error
                gestures.moving -> "Drag to move · Release to resize"
                gestures.selected?.let { gestures.neighbours(it).isNotEmpty() } == true ->
                    "Drag Both to shift the boundary · Ends resize one entry"
                gestures.selected != null -> "Drag a handle to resize · Tap to edit"
                gestures.day.deleted -> "Deleted · Undo to restore"
                else -> "Tap free time or drag a project · Edits are temporary"
            }
            Column {
                Text(hint, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (gestures.moving) FontWeight.Bold else null,
                    color = when {
                        error != null -> colors.error
                        gestures.moving -> colors.primary
                        else -> colors.onSurfaceVariant
                    })
                if (pair != null && error != null) Text(error, color = colors.error, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun Palette(gestures: TimelineGestures) {
    val colors = MaterialTheme.colorScheme
    val surface = Modifier.background(colors.surfaceContainerLow)
    if (gestures.day.activeProjects.isEmpty() && gestures.canManage) {
        TextButton(onClick = gestures::openProjects, modifier = surface.heightIn(min = 48.dp)) {
            Text("Add project")
        }
    } else {
        Column(surface.fillMaxHeight().width(112.dp)
            .verticalScroll(gestures.paletteScroll).padding(horizontal = 3.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text("PROJECTS", Modifier.padding(horizontal = 10.dp), color = colors.onSurfaceVariant,
                letterSpacing = 1.sp, style = MaterialTheme.typography.labelSmall)
            gestures.day.activeProjects.forEach { project -> key(project.id) { PaletteItem(project, gestures) } }
        }
    }
}

@Composable
private fun PaletteItem(project: Project, gestures: TimelineGestures) {
    val favourite = gestures.day.isFavourite(project)
    val fill = project.color.copy(alpha = 1f)
    val ink = fill.paletteInk()
    val shape = RoundedCornerShape(7.dp)
    Box(
        Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .background(fill, shape)
            .then(if (gestures.pressedProject == project) Modifier.border(3.dp, ink, shape) else Modifier)
            .onGloballyPositioned { gestures.projects[project] = it.boundsInRoot() }
            .semantics(mergeDescendants = true) {
                if (favourite) stateDescription = "Favourite"
                if (gestures.canManage) {
                    onLongClick("Edit ${gestures.day.label(project)}") { gestures.editProject(project) }
                }
                if (gestures.editable && gestures.range != null) {
                    onClick("Assign ${gestures.day.label(project)}") { gestures.assign(project); true }
                }
            }.padding(horizontal = 4.dp, vertical = 4.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (favourite) Text("★", Modifier.clearAndSetSemantics {}.padding(end = 3.dp), color = ink)
            Text(gestures.day.label(project), color = ink, maxLines = 2, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun TimeGrid(axis: TimeAxis, scroll: ScrollState, gestures: TimelineGestures, modifier: Modifier,
    serverCards: (@Composable BoxScope.() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    val gutter = with(LocalDensity.current) { 54.sp.toDp() }
    val densityScope = LocalDensity.current
    Box(modifier.testTag("timeGrid").onGloballyPositioned {
        val bounds = it.boundsInRoot()
        gestures.grid = bounds
        gestures.lane = bounds.copy(left = bounds.left + with(densityScope) { gutter.toPx() })
    }.verticalScroll(scroll)) {
        Box(
            Modifier.fillMaxWidth().height(with(LocalDensity.current) { axis.height.toDp() })
                .drawBehind {
                    val shade = colors.onSurface.copy(alpha = 0.06f)
                    val morning = axis.y(GridHours.coreStart).toFloat()
                    val evening = axis.y(GridHours.coreEnd).toFloat()
                    drawRect(shade, size = Size(size.width, morning))
                    drawRect(shade, Offset(0f, evening), Size(size.width, size.height - evening))
                    for (minute in GridHours.start..GridHours.end step GridHours.interval) {
                        val y = axis.y(minute).toFloat()
                        val hour = minute % 60 == 0
                        val tick = if (minute % 30 == 0) 10.dp else 5.dp
                        drawLine(
                            colors.outlineVariant.copy(alpha = if (hour) 1f else 0.48f),
                            Offset(gutter.toPx(), y), Offset(size.width, y), 1.dp.toPx()
                        )
                        if (!hour) {
                            drawLine(colors.outline, Offset(gutter.toPx() - tick.toPx(), y),
                                Offset(gutter.toPx(), y), 1.dp.toPx())
                        }
                    }
                }
        ) grid@{
            for (minute in GridHours.start..GridHours.end step 60) {
                if (axis.slotPx * 4 < axis.insetPx * 2 && minute % 120 != 0 &&
                    minute != GridHours.start) continue
                Box(
                    Modifier.offset { IntOffset(0, axis.y(minute) - axis.insetPx) }
                        .width(gutter).height(with(LocalDensity.current) { (axis.insetPx * 2).toDp() }),
                    contentAlignment = Alignment.Center
                ) {
                    Text(time(minute), style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant)
                }
            }
            if (serverCards != null) {
                Box(Modifier.fillMaxSize().padding(start = gutter, end = 8.dp)) { serverCards() }
                return@grid
            }
            gestures.range?.let { range ->
                val top = axis.y(range.start)
                Box(Modifier.offset { IntOffset(0, top) }.padding(start = gutter, end = 8.dp)
                    .fillMaxWidth().height(with(densityScope) { (axis.y(range.end) - top).toDp() })
                    .background(colors.primaryContainer, RoundedCornerShape(6.dp))
                    .border(2.dp, colors.primary, RoundedCornerShape(6.dp))
                    .semantics { contentDescription = "Selected ${range.label}" },
                    contentAlignment = Alignment.Center
                ) {
                    Text(range.label, color = colors.onPrimaryContainer, style = MaterialTheme.typography.labelSmall)
                }
            }
            gestures.day.entries.forEach { entry ->
                val top = axis.y(entry.start)
                val height = with(LocalDensity.current) { (axis.y(entry.end) - top).toDp() }
                val lane = gestures.lanes.getValue(entry.id.toString())
                AllocationCard(entry, height, gestures, lane, Modifier.offset { IntOffset(0, top) }
                    .padding(start = gutter, end = 8.dp).bookingColumn(lane, local = true))
            }
            gestures.selected?.takeIf { !gestures.moving && it in gestures.day.entries }?.let { entry ->
                ResizeHandle(gestures, DragPart.Start, axis.y(entry.start), gutter, Modifier.align(Alignment.TopStart))
                ResizeHandle(gestures, DragPart.End, axis.y(entry.end), 8.dp, Modifier.align(Alignment.TopEnd))
                gestures.boundaries(entry).forEach { pair ->
                    val height = minOf(40.dp, with(densityScope) { (axis.slotPx * 0.8f).toDp() })
                    Box(Modifier.align(Alignment.TopCenter).padding(start = gutter)
                        .offset { IntOffset(0, axis.y(pair.at) - height.roundToPx() / 2) }
                        .width(64.dp).height(height)
                        .onGloballyPositioned { gestures.sharedHandles[pair] = it.boundsInRoot() }
                        .clearAndSetSemantics { contentDescription = "Move boundary at ${time(pair.at)}" },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("↕ Both", Modifier.background(colors.tertiary, RoundedCornerShape(12.dp))
                            .padding(horizontal = 7.dp), color = colors.onTertiary,
                            style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            val pair = gestures.handover
            val previews = if (pair == null) listOfNotNull(gestures.preview) else listOf(pair.left, pair.right)
            previews.forEach { entry ->
                val top = axis.y(entry.start)
                val height = (axis.y(entry.end) - top).coerceAtLeast(4)
                val color = if (gestures.message == null) colors.primary else colors.error
                Box(Modifier.offset { IntOffset(0, top) }.padding(start = gutter, end = 8.dp)
                    .fillMaxWidth().height(with(densityScope) { height.toDp() })
                    .background(color.copy(alpha = 0.22f), RoundedCornerShape(6.dp))
                    .border(2.dp, color, RoundedCornerShape(6.dp)))
            }
        }
    }
}

@Composable
private fun ResizeHandle(
    gestures: TimelineGestures, part: DragPart, y: Int, margin: Dp, modifier: Modifier
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier.padding(horizontal = margin).offset { IntOffset(0, y - 22.dp.roundToPx()) }
            .size(44.dp).onGloballyPositioned { gestures.handles[part] = it.boundsInRoot() }
            .clearAndSetSemantics { contentDescription = if (part == DragPart.Start) "Adjust start" else "Adjust end" },
        contentAlignment = Alignment.Center
    ) {
        Spacer(Modifier.size(30.dp, 14.dp).background(colors.primary, RoundedCornerShape(9.dp))
            .border(2.dp, colors.surface, RoundedCornerShape(9.dp)))
    }
}

@Composable
private fun AllocationCard(entry: Allocation, height: Dp, gestures: TimelineGestures, lane: BookingLane, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val numbers = entry.links.joinToString(", ") { gestures.day.book.tickets.getValue(it.ticketId).number }
    val held = gestures.moving && gestures.selected == entry
    val foreground = if (held) colors.onPrimary else LocalContentColor.current
    val ink = entry.project.color
    val compact = height < with(LocalDensity.current) { 44.sp.toDp() }
    val tiny = height < with(LocalDensity.current) { 18.sp.toDp() }
    val twoLines = height >= with(LocalDensity.current) { 50.sp.toDp() + 10.dp }
    Row(
        modifier.fillMaxWidth().height(height).clearAndSetSemantics {
            contentDescription = listOf(gestures.day.label(entry.project), entry.timeRange, entry.description, numbers,
                if (lane.overlaps) "Overlap, ${entry.origin}" else "")
                .filter { it.isNotEmpty() }.joinToString(", ")
            if (gestures.editable) {
                onClick("Edit") { gestures.edit(entry); true }
                onLongClick("Resize") { gestures.select(entry); true }
            }
        }.padding(vertical = 1.dp).clip(RoundedCornerShape(if (compact) 5.dp else 10.dp))
            .then(if (tiny) Modifier.border(1.dp, colors.outline, RoundedCornerShape(5.dp)) else Modifier)
            .background(if (held) colors.primary else lerp(colors.surface, ink, 0.16f))
    ) {
        if (lane.index > 0) {
            Spacer(Modifier.fillMaxSize().padding(horizontal = 1.dp).background(ink))
            return@Row
        }
        Spacer(Modifier.fillMaxHeight().width(4.dp).background(ink))
        if (tiny) return@Row
        Column(
            Modifier.fillMaxHeight().padding(horizontal = 9.dp, vertical = if (compact) 0.dp else 4.dp),
            verticalArrangement = if (compact) Arrangement.Center else Arrangement.Top
        ) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val showTime = maxWidth >= with(LocalDensity.current) { 150.sp.toDp() }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text((if (lane.overlaps) "⚠ " else "") + gestures.day.label(entry.project), color = foreground, fontSize = 13.sp, lineHeight = 16.sp,
                        fontWeight = FontWeight.Bold, maxLines = 1)
                    if (showTime) {
                        Spacer(Modifier.weight(1f))
                        Text(if (held) "↕ Move" else entry.timeRange, color = foreground,
                            fontSize = if (held) 13.sp else 11.sp, lineHeight = 14.sp, maxLines = 1)
                    }
                }
            }
            if (!compact && entry.description.isNotEmpty()) {
                Text(entry.description, color = foreground, fontSize = 13.sp, lineHeight = 17.sp,
                    maxLines = if (twoLines) 2 else 1, overflow = TextOverflow.Ellipsis)
            }
            val roomForTags = if (entry.description.isEmpty()) !compact
                else height >= with(LocalDensity.current) { 68.sp.toDp() + 10.dp }
            if (numbers.isNotEmpty() && roomForTags) {
                Text(numbers, color = foreground, fontSize = 12.sp, lineHeight = 16.sp,
                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
