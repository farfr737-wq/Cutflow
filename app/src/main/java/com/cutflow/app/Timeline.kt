package com.cutflow.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

private val VIDEO_H = 54.dp
private val LANE_H = 26.dp
private val RULER_H = 20.dp
private val TEXT_COLOR = Color(0xFF3F5FD0)
private val AUDIO_COLOR = Color(0xFF1F8F78)

private fun lanesOf(items: List<Triple<Long, Long, Long>>): Pair<Map<Long, Int>, Int> {
    val ends = ArrayList<Long>()
    val m = HashMap<Long, Int>()
    for ((id, s, e) in items.sortedBy { it.second }) {
        var l = ends.indexOfFirst { it <= s }
        if (l < 0) { ends.add(e); l = ends.size - 1 } else ends[l] = e
        m[id] = l.coerceAtMost(3)
    }
    return Pair(m, ends.size.coerceIn(1, 4))
}

fun fmtTime(us: Long): String {
    val s = us / 1_000_000.0
    val m = (s / 60).toInt()
    return String.format(Locale.US, "%02d:%04.1f", m, s - m * 60)
}

/**
 * Таймлайн: маркер воспроизведения всегда в центре, дорожки прокручиваются под ним (как в CapCut).
 * Скролл пальцем = перемотка; при воспроизведении дорожки едут сами.
 */
@Composable
fun TimelineView(vm: EditorViewModel, dpPerSec: Float, onTransition: (Long) -> Unit) {
    val p = vm.project
    val density = LocalDensity.current
    val pxPerSec = with(density) { dpPerSec.dp.toPx() }
    val scroll = rememberScrollState()
    val half = (LocalConfiguration.current.screenWidthDp / 2f).dp
    val scale = dpPerSec / 1_000_000f // dp на микросекунду
    val prog = remember { BooleanArray(1) }
    val starts = remember(p.clips) { p.starts() }
    val total = p.totalUs

    LaunchedEffect(pxPerSec) {
        snapshotFlow { scroll.value }.collect { v ->
            if (!vm.playing && !prog[0]) vm.seek((v / pxPerSec * 1_000_000f).toLong())
        }
    }
    LaunchedEffect(pxPerSec) {
        snapshotFlow { vm.playhead }.collect { t ->
            val target = (t / 1_000_000f * pxPerSec).roundToInt()
            if (abs(scroll.value - target) > 1 && !scroll.isScrollInProgress) {
                prog[0] = true
                try { scroll.scrollTo(target) } finally { prog[0] = false }
            }
        }
    }

    val (textLane, textLanes) = remember(p.texts) { lanesOf(p.texts.map { Triple(it.id, it.startUs, it.startUs + it.durUs) }) }
    val (audioLane, audioLanes) = remember(p.audios) { lanesOf(p.audios.map { Triple(it.id, it.startUs, it.startUs + it.durUs) }) }
    val hasText = p.texts.isNotEmpty()
    val hasAudio = p.audios.isNotEmpty()
    val videoY = RULER_H + 2.dp
    val textY = videoY + VIDEO_H + 4.dp
    val audioY = textY + (if (hasText) LANE_H * textLanes + 2.dp else 0.dp)
    val contentH = audioY + (if (hasAudio) LANE_H * audioLanes else 0.dp) + 6.dp

    Box(
        Modifier.fillMaxWidth().height(contentH).background(MaterialTheme.colorScheme.surface)
            .pointerInput(Unit) {
                // любое касание останавливает воспроизведение, не перехватывая жест
                awaitEachGesture { awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial); vm.stopPlay() }
            },
    ) {
        Box(Modifier.fillMaxSize().horizontalScroll(scroll)) {
            Box(Modifier.width((total * scale).dp + half * 2).height(contentH)) {
                // линейка
                val stepSec = listOf(1, 2, 5, 10, 15, 30, 60, 120, 300).firstOrNull { it * dpPerSec >= 56f } ?: 600
                val n = (total / 1_000_000L / stepSec).toInt() + 1
                for (i in 0..n.coerceAtMost(400)) {
                    val sec = i * stepSec
                    Text(
                        if (sec >= 60) "${sec / 60}:${String.format(Locale.US, "%02d", sec % 60)}" else "${sec}s",
                        fontSize = 9.sp, color = Color(0xFF8A8F99),
                        modifier = Modifier.offset(x = half + (sec * dpPerSec).dp - 6.dp, y = 2.dp),
                    )
                }

                // клипы
                p.clips.forEachIndexed { i, c ->
                    ClipBlock(vm, c, (half + (starts[i] * scale).dp), (c.durationUs * scale).dp, videoY, vm.selClip == c.id)
                }
                // маркеры переходов
                p.clips.forEachIndexed { i, c ->
                    if (i > 0) {
                        val ov = p.overlap(i)
                        val cx = half + ((starts[i] + ov / 2) * scale).dp
                        val on = c.transition != "none"
                        Box(
                            Modifier.offset(x = cx - 11.dp, y = videoY + VIDEO_H / 2 - 11.dp).size(22.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (on) MaterialTheme.colorScheme.primary else Color(0xCC1B1D22))
                                .clickable { onTransition(c.id) },
                            contentAlignment = Alignment.Center,
                        ) { Icon(Ic.Transition, if (on) Color.Black else Color.White, 14.dp) }
                    }
                }

                // тексты
                p.texts.forEach { t ->
                    TrackBar(
                        half + (t.startUs * scale).dp, (t.durUs * scale).dp.coerceAtLeast(28.dp),
                        textY + LANE_H * (textLane[t.id] ?: 0), "T  " + t.text, TEXT_COLOR, vm.selText == t.id, pxPerSec / 1_000_000f,
                        onClick = { vm.selText = t.id; vm.selClip = null; vm.selAudio = null },
                        onMove = { d -> vm.updateText(t.id, "mv") { x -> x.copy(startUs = (x.startUs + d).coerceAtLeast(0L)) } },
                    )
                }
                // звук
                p.audios.forEach { a ->
                    TrackBar(
                        half + (a.startUs * scale).dp, (a.durUs * scale).dp.coerceAtLeast(28.dp),
                        audioY + LANE_H * (audioLane[a.id] ?: 0), a.name, AUDIO_COLOR, vm.selAudio == a.id, pxPerSec / 1_000_000f,
                        onClick = { vm.selAudio = a.id; vm.selClip = null; vm.selText = null },
                        onMove = { d -> vm.updateAudio(a.id, "mv") { x -> x.copy(startUs = (x.startUs + d).coerceAtLeast(0L)) } },
                    )
                }
            }
        }
        // маркер
        Box(Modifier.align(Alignment.TopCenter).width(2.dp).fillMaxHeight().background(Color.White))
        if (p.clips.isEmpty()) {
            Text("Добавьте видео или фото кнопкой «Медиа» внизу", color = Color(0xFF8A8F99), fontSize = 13.sp,
                modifier = Modifier.align(Alignment.Center))
        }
    }
}

@Composable
private fun ClipBlock(vm: EditorViewModel, c: Clip, x: androidx.compose.ui.unit.Dp, w: androidx.compose.ui.unit.Dp, y: androidx.compose.ui.unit.Dp, selected: Boolean) {
    LaunchedEffect(c.id) { vm.thumb(c) }
    val shape = RoundedCornerShape(7.dp)
    Box(
        Modifier.offset(x = x, y = y).width(w.coerceAtLeast(24.dp)).height(VIDEO_H).clip(shape)
            .background(Color(0xFF2A2D34))
            .border(if (selected) 2.dp else 0.dp, MaterialTheme.colorScheme.primary, shape)
            .clickable { vm.selClip = c.id; vm.selText = null; vm.selAudio = null },
    ) {
        val th = vm.thumbs[c.id]
        if (th != null) {
            Row(Modifier.fillMaxSize()) {
                val tiles = ceil(w.value / VIDEO_H.value).toInt().coerceIn(1, 40)
                repeat(tiles) { Image(th, null, Modifier.size(VIDEO_H), contentScale = ContentScale.Crop) }
            }
        }
        Text(
            fmtTime(c.durationUs).drop(3) + "s", fontSize = 10.sp,
            modifier = Modifier.align(Alignment.BottomStart).padding(2.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xAA000000)).padding(horizontal = 4.dp),
        )
        if (c.speed != 1f) Text(
            "x" + String.format(Locale.US, "%.2g", c.speed), fontSize = 10.sp,
            modifier = Modifier.align(Alignment.TopEnd).padding(2.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xAA000000)).padding(horizontal = 4.dp),
        )
    }
}

@Composable
private fun TrackBar(
    x: androidx.compose.ui.unit.Dp, w: androidx.compose.ui.unit.Dp, y: androidx.compose.ui.unit.Dp,
    label: String, color: Color, selected: Boolean, pxPerUs: Float, onClick: () -> Unit, onMove: (Long) -> Unit,
) {
    val move by rememberUpdatedState(onMove)
    val shape = RoundedCornerShape(6.dp)
    Box(
        Modifier.offset(x = x, y = y).width(w).height(LANE_H - 3.dp).clip(shape)
            .background(color)
            .border(if (selected) 2.dp else 0.dp, Color.White, shape)
            .clickable(onClick = onClick)
            .pointerInput(pxPerUs) {
                detectDragGestures(onDragStart = { onClick() }) { change, drag ->
                    change.consume()
                    move((drag.x / pxPerUs).toLong())
                }
            }
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.CenterStart,
    ) { Text(label, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Clip, color = Color.White) }
}
