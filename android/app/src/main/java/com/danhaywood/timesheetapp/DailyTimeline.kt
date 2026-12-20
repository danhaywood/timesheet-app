package com.danhaywood.timesheetapp

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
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

@Composable
internal fun DailyTimeline(
    modifier: Modifier = Modifier,
    day: TimelineDay = remember { TimelineDay() }
) {
    val density = LocalDensity.current
    val zoom = remember(density) {
        with(density) {
            TimelineZoom(maxOf(20.dp.toPx(), 18.sp.toPx() + 2.dp.toPx()), 14.sp.roundToPx())
        }
    }
    val scroll = zoom.scroll
    val gestures = remember(day) { TimelineGestures(day) }
    BackHandler(gestures.selected != null) { gestures.dismiss() }
    LaunchedEffect(scroll.isScrollInProgress) {
        if (scroll.isScrollInProgress) gestures.dismiss()
    }
    gestures.editing?.let { AllocationEditor(it, day) { gestures.editing = null } }

    Column(modifier.fillMaxSize().gridZoom(gestures, zoom)) {
        Header(zoom, gestures)
        HorizontalDivider()
        Row(Modifier.weight(1f).timelineGestures(gestures, zoom)) {
            TimeGrid(zoom.axis, scroll, gestures, Modifier.weight(1f))
            VerticalDivider()
            Palette(gestures)
        }
    }
}

@Composable
private fun Header(zoom: TimelineZoom, gestures: TimelineGestures) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                Modifier.background(colors.primary, RoundedCornerShape(7.dp)).padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                for (length in listOf(13, 8, 11)) {
                    Spacer(Modifier.size(length.dp, 3.dp).background(colors.onPrimary, RoundedCornerShape(2.dp)))
                }
            }
            Text("Timesheet", Modifier.padding(start = 8.dp), fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text(
                "Sample day",
                Modifier.background(colors.secondaryContainer, RoundedCornerShape(20.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                color = colors.onSecondaryContainer, style = MaterialTheme.typography.labelMedium
            )
        }
        val percentage = "${(zoom.factor * 100).roundToInt()}%"
        fun applyZoom(value: Float) {
            gestures.dismiss()
            zoom.change(value)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                SampleDay.date.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.UK)),
                Modifier.weight(1f), style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            TextButton(
                onClick = { applyZoom(1f) },
                modifier = Modifier.width(76.dp).semantics { contentDescription = "Reset zoom" },
                contentPadding = PaddingValues(horizontal = 4.dp)
            ) {
                Text(percentage, fontWeight = FontWeight.Bold)
            }
        }
        Row(
            Modifier.fillMaxWidth().background(colors.surfaceContainerHigh, RoundedCornerShape(14.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val smaller = Zoom.smaller(zoom.factor)
            val larger = Zoom.larger(zoom.factor)
            IconButton(
                onClick = { smaller?.let(::applyZoom) }, enabled = smaller != null,
                modifier = Modifier.semantics { contentDescription = "Zoom out" }
            ) { Text("−", style = MaterialTheme.typography.headlineSmall) }
            Slider(
                value = zoom.factor,
                valueRange = Zoom.range,
                onValueChange = {
                    gestures.dismiss()
                    zoom.slide(it)
                },
                onValueChangeFinished = zoom::finishSlide,
                modifier = Modifier.weight(1f).semantics {
                    contentDescription = "Timeline zoom"
                    stateDescription = percentage
                }
            )
            IconButton(
                onClick = { larger?.let(::applyZoom) }, enabled = larger != null,
                modifier = Modifier.semantics { contentDescription = "Zoom in" }
            ) { Text("+", style = MaterialTheme.typography.headlineSmall) }
        }
        val candidate = gestures.preview
        val error = gestures.message
        val hint = when {
            candidate != null -> listOfNotNull(candidate.timeRange, error ?: candidate.project.name).joinToString("  ·  ")
            error != null -> error
            gestures.moving -> "Drag to move · Release to resize"
            gestures.selected != null -> "Drag a handle to resize · Tap to edit"
            else -> "Drag a project · Hold to move · Edits are temporary"
        }
        Text(hint, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.labelMedium,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            fontWeight = if (gestures.moving) FontWeight.Bold else null,
            color = when {
                error != null -> colors.error
                gestures.moving -> colors.primary
                else -> colors.onSurfaceVariant
            })
    }
}

@Composable
private fun Palette(gestures: TimelineGestures) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxHeight().widthIn(min = 90.dp).background(colors.surfaceContainerLow)
            .verticalScroll(gestures.paletteScroll).padding(horizontal = 10.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text("PROJECTS", color = colors.onSurfaceVariant, letterSpacing = 1.sp,
            style = MaterialTheme.typography.labelSmall)
        Project.entries.forEach { project ->
            Row(
                Modifier.widthIn(min = 72.dp).heightIn(min = 46.dp).onGloballyPositioned {
                    gestures.projects[project] = it.boundsInRoot()
                }, verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(Modifier.size(10.dp).background(project.color, RoundedCornerShape(3.dp)))
                Text(project.name, Modifier.padding(start = 6.dp), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun TimeGrid(axis: TimeAxis, scroll: ScrollState, gestures: TimelineGestures, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val gutter = with(LocalDensity.current) { 54.sp.toDp() }
    val densityScope = LocalDensity.current
    Box(modifier.testTag("timeGrid").onGloballyPositioned {
        val bounds = it.boundsInRoot()
        gestures.lane = bounds.copy(left = bounds.left + with(densityScope) { gutter.toPx() })
    }.verticalScroll(scroll)) {
        Box(
            Modifier.fillMaxWidth().height(with(LocalDensity.current) { axis.height.toDp() })
                .drawBehind {
                    val shade = colors.onSurface.copy(alpha = 0.06f)
                    val morning = axis.y(SampleDay.coreStart).toFloat()
                    val evening = axis.y(SampleDay.coreEnd).toFloat()
                    drawRect(shade, size = Size(size.width, morning))
                    drawRect(shade, Offset(0f, evening), Size(size.width, size.height - evening))
                    for (minute in SampleDay.start..SampleDay.end step SampleDay.interval) {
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
        ) {
            for (minute in SampleDay.start..SampleDay.end step 60) {
                Box(
                    Modifier.offset { IntOffset(0, axis.y(minute) - axis.insetPx) }
                        .width(gutter).height(with(LocalDensity.current) { (axis.insetPx * 2).toDp() }),
                    contentAlignment = Alignment.Center
                ) {
                    Text(time(minute), style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant)
                }
            }
            gestures.day.entries.forEach { entry ->
                val top = axis.y(entry.start)
                val height = with(LocalDensity.current) { (axis.y(entry.end) - top).toDp() }
                AllocationCard(entry, height, gestures, Modifier.offset { IntOffset(0, top) }
                    .padding(start = gutter, end = 8.dp))
            }
            gestures.selected?.takeUnless { gestures.moving }?.let { entry ->
                ResizeHandle(gestures, DragPart.Start, axis.y(entry.start), gutter, Modifier.align(Alignment.TopStart))
                ResizeHandle(gestures, DragPart.End, axis.y(entry.end), 8.dp, Modifier.align(Alignment.TopEnd))
            }
            gestures.preview?.let { entry ->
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
private fun AllocationCard(entry: Allocation, height: Dp, gestures: TimelineGestures, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val held = gestures.moving && gestures.selected == entry
    val foreground = if (held) colors.onPrimary else LocalContentColor.current
    val ink = entry.project.color
    val compact = height < with(LocalDensity.current) { 44.sp.toDp() }
    val twoLines = height >= with(LocalDensity.current) { 50.sp.toDp() + 10.dp }
    Row(
        modifier.fillMaxWidth().height(height).clearAndSetSemantics {
            contentDescription = listOf(entry.project.name, entry.timeRange, entry.description)
                .filter { it.isNotEmpty() }.joinToString(", ")
            onClick("Edit") { gestures.edit(entry); true }
            onLongClick("Resize") { gestures.select(entry); true }
        }.padding(vertical = 1.dp).clip(RoundedCornerShape(if (compact) 5.dp else 10.dp))
            .background(if (held) colors.primary else lerp(colors.surface, ink, 0.16f))
    ) {
        Spacer(Modifier.fillMaxHeight().width(4.dp).background(ink))
        Column(
            Modifier.fillMaxHeight().padding(horizontal = 9.dp, vertical = if (compact) 0.dp else 4.dp),
            verticalArrangement = if (compact) Arrangement.Center else Arrangement.Top
        ) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val showTime = maxWidth >= with(LocalDensity.current) { 150.sp.toDp() }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(entry.project.name, color = foreground, fontSize = 13.sp, lineHeight = 16.sp,
                        fontWeight = FontWeight.Bold, maxLines = 1)
                    if (showTime) {
                        Spacer(Modifier.weight(1f))
                        Text(if (held) "↕ Move" else entry.timeRange, color = foreground,
                            fontSize = if (held) 13.sp else 11.sp, lineHeight = 14.sp, maxLines = 1)
                    }
                }
            }
            if (!compact) {
                Text(entry.description, color = foreground, fontSize = 13.sp, lineHeight = 17.sp,
                    maxLines = if (twoLines) 2 else 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
