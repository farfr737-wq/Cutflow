@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.cutflow.app

import android.content.Intent
import android.os.Bundle
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    private val vm: EditorViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Library.transitions.isEmpty()) Library.load(applicationContext)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF38E8C6), onPrimary = Color(0xFF00201A),
                    background = Color(0xFF101114), surface = Color(0xFF16181C),
                    surfaceVariant = Color(0xFF23262C), secondaryContainer = Color(0xFF1E5C52),
                ),
            ) {
                Surface(Modifier.fillMaxSize().systemBarsPadding(), color = MaterialTheme.colorScheme.background) {
                    EditorScreen(vm)
                }
            }
        }
    }

    override fun onStop() {
        vm.stopPlay()
        super.onStop()
    }
}

private val CLIP_PANELS = setOf(Panel.Trim, Panel.Speed, Panel.Volume, Panel.Filter, Panel.Adjust, Panel.Frame, Panel.Transition)
private val TEXT_PANELS = setOf(Panel.TextEdit, Panel.TextStyle, Panel.TextAnim, Panel.TextTime)

@Composable
fun EditorScreen(vm: EditorViewModel) {
    val ctx = LocalContext.current
    val view = LocalView.current
    var panel by remember { mutableStateOf<Panel?>(null) }
    var showExport by remember { mutableStateOf(false) }
    var confirmNew by remember { mutableStateOf(false) }
    var dpPerSec by remember { mutableFloatStateOf(40f) }

    DisposableEffect(vm.exporting, vm.playing) {
        view.keepScreenOn = vm.exporting || vm.playing
        onDispose { view.keepScreenOn = false }
    }

    val pickMedia = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { vm.addMedia(it) }
    val pickAudio = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { vm.addSoundFile(it, "Музыка", true) }
    }
    val pickPack = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let { vm.installPack(it) } }

    // закрываем панель, если она не подходит к новому выделению
    LaunchedEffect(vm.selClip, vm.selText, vm.selAudio) {
        val p = panel
        if (p != null && ((p in CLIP_PANELS && vm.selClip == null) || (p in TEXT_PANELS && vm.selText == null) ||
                (p == Panel.AudioEdit && vm.selAudio == null))) panel = null
    }
    fun deselect() { vm.selClip = null; vm.selText = null; vm.selAudio = null; panel = null }
    fun toggle(p: Panel) { panel = if (panel == p) null else p }
    BackHandler(enabled = panel != null || vm.selClip != null || vm.selText != null || vm.selAudio != null) {
        if (panel != null) panel = null else deselect()
    }

    Column(Modifier.fillMaxSize()) {
        // ---- верх
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("CutFlow", fontSize = 20.sp, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.weight(1f))
            IconBtn(Ic.New, { confirmNew = true }, enabled = vm.project.clips.isNotEmpty() || vm.project.texts.isNotEmpty())
            Spacer(Modifier.width(4.dp))
            ActionBtn(Ic.Export, "Экспорт", { showExport = true }, filled = true, enabled = vm.project.clips.isNotEmpty())
        }

        // ---- превью
        Box(Modifier.fillMaxWidth().weight(1f).background(Color.Black), contentAlignment = Alignment.Center) {
            BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val a = vm.project.aspect
                val boxA = maxWidth.value / maxHeight.value
                val w = if (boxA > a) maxHeight * a else maxWidth
                val h = if (boxA > a) maxHeight else maxWidth / a
                PreviewSurface(vm, Modifier.size(w, h))
            }
            if (vm.project.clips.isEmpty()) {
                Text("Нажмите «Медиа» внизу, чтобы добавить видео или фото", color = Color(0xFF8A8F99), fontSize = 13.sp)
            } else {
                Box(Modifier.fillMaxSize().clickable { vm.togglePlay() })
            }
        }

        // ---- управление
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { PlayTime(vm) }
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(22.dp)).background(MaterialTheme.colorScheme.primary).clickable { vm.togglePlay() },
                contentAlignment = Alignment.Center,
            ) { PlayIcon(vm) }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                IconBtn(Ic.Undo, { vm.undo() }, enabled = vm.canUndo, size = 36.dp, iconSize = 20.dp)
                IconBtn(Ic.Redo, { vm.redo() }, enabled = vm.canRedo, size = 36.dp, iconSize = 20.dp)
                IconBtn(Ic.Minus, { dpPerSec = (dpPerSec / 1.4f).coerceAtLeast(10f) }, size = 36.dp, iconSize = 20.dp)
                IconBtn(Ic.Plus, { dpPerSec = (dpPerSec * 1.4f).coerceAtMost(260f) }, size = 36.dp, iconSize = 20.dp)
            }
        }

        // ---- таймлайн
        TimelineView(vm, dpPerSec, onTransition = { id -> vm.selClip = id; vm.selText = null; vm.selAudio = null; panel = Panel.Transition })

        // ---- панель настроек
        val p = panel
        if (p != null) {
            Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
                Row(Modifier.fillMaxWidth().padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(p.title, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                    IconBtn(Ic.Close, { panel = null }, size = 40.dp, iconSize = 18.dp)
                }
                Column(Modifier.fillMaxWidth().heightIn(max = 250.dp).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp).padding(bottom = 10.dp)) {
                    val c = vm.selectedClip
                    val t = vm.selectedText
                    val au = vm.selectedAudio
                    when (p) {
                        Panel.Trim -> if (c != null) TrimPanel(vm, c)
                        Panel.Speed -> if (c != null) SpeedPanel(vm, c)
                        Panel.Volume -> if (c != null) VolumePanel(vm, c)
                        Panel.Filter -> if (c != null) FilterPanel(vm, c)
                        Panel.Adjust -> if (c != null) AdjustPanel(vm, c)
                        Panel.Frame -> if (c != null) FramePanel(vm, c)
                        Panel.Transition -> if (c != null) TransitionPanel(vm, c, vm.project.clips.indexOf(c))
                        Panel.TextEdit -> if (t != null) TextEditPanel(vm, t)
                        Panel.TextStyle -> if (t != null) TextStylePanel(vm, t)
                        Panel.TextAnim -> if (t != null) TextAnimPanel(vm, t)
                        Panel.TextTime -> if (t != null) TextTimePanel(vm, t)
                        Panel.AudioEdit -> if (au != null) AudioEditPanel(vm, au)
                        Panel.Sounds -> SoundsPanel(vm) { pickAudio.launch(arrayOf("audio/*")) }
                        Panel.Templates -> TemplatesPanel(vm)
                        Panel.Canvas -> CanvasPanel(vm)
                        Panel.Packs -> PacksPanel(vm) { pickPack.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")) }
                    }
                }
            }
        }

        // ---- нижняя панель инструментов (зависит от выделения)
        val c = vm.selectedClip
        val t = vm.selectedText
        val au = vm.selectedAudio
        Row(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            when {
                c != null -> {
                    val idx = vm.project.clips.indexOf(c)
                    ToolBtn(Ic.Trim, "Обрезка", { toggle(Panel.Trim) }, panel == Panel.Trim)
                    ToolBtn(Ic.Scissors, "Разрезать", { vm.splitAtPlayhead() })
                    ToolBtn(Ic.Speed, "Скорость", { toggle(Panel.Speed) }, panel == Panel.Speed)
                    if (!c.isImage) ToolBtn(Ic.Speaker, "Громкость", { toggle(Panel.Volume) }, panel == Panel.Volume)
                    ToolBtn(Ic.Filter, "Фильтр", { toggle(Panel.Filter) }, panel == Panel.Filter)
                    ToolBtn(Ic.Adjust, "Цвет", { toggle(Panel.Adjust) }, panel == Panel.Adjust)
                    ToolBtn(Ic.Frame, "Кадр", { toggle(Panel.Frame) }, panel == Panel.Frame)
                    ToolBtn(Ic.Transition, "Переход", { toggle(Panel.Transition) }, panel == Panel.Transition, enabled = idx > 0)
                    ToolBtn(Ic.Copy, "Дубль", { vm.duplicateSelectedClip() })
                    ToolBtn(Ic.Left, "Влево", { vm.moveSelectedClip(-1) }, enabled = idx > 0)
                    ToolBtn(Ic.Right, "Вправо", { vm.moveSelectedClip(1) }, enabled = idx < vm.project.clips.size - 1)
                    ToolBtn(Ic.Trash, "Удалить", { vm.deleteSelectedClip(); panel = null }, danger = true)
                    ToolBtn(Ic.Back, "Готово", { deselect() })
                }
                t != null -> {
                    ToolBtn(Ic.Text, "Текст", { toggle(Panel.TextEdit) }, panel == Panel.TextEdit)
                    ToolBtn(Ic.Style, "Вид", { toggle(Panel.TextStyle) }, panel == Panel.TextStyle)
                    ToolBtn(Ic.Sparkle, "Анимация", { toggle(Panel.TextAnim) }, panel == Panel.TextAnim)
                    ToolBtn(Ic.Clock, "Время", { toggle(Panel.TextTime) }, panel == Panel.TextTime)
                    ToolBtn(Ic.Trash, "Удалить", { vm.deleteText(t.id); panel = null }, danger = true)
                    ToolBtn(Ic.Back, "Готово", { deselect() })
                }
                au != null -> {
                    ToolBtn(Ic.Speaker, "Звук", { toggle(Panel.AudioEdit) }, panel == Panel.AudioEdit)
                    ToolBtn(Ic.Trash, "Удалить", { vm.deleteAudio(au.id); panel = null }, danger = true)
                    ToolBtn(Ic.Back, "Готово", { deselect() })
                }
                else -> {
                    ToolBtn(Ic.Media, "Медиа", { pickMedia.launch(arrayOf("video/*", "image/*")) })
                    ToolBtn(Ic.Text, "Текст", { vm.addText(); panel = Panel.TextEdit })
                    ToolBtn(Ic.Music, "Звук", { toggle(Panel.Sounds) }, panel == Panel.Sounds)
                    ToolBtn(Ic.Template, "Шаблоны", { toggle(Panel.Templates) }, panel == Panel.Templates)
                    ToolBtn(Ic.Canvas, "Холст", { toggle(Panel.Canvas) }, panel == Panel.Canvas)
                    ToolBtn(Ic.Pack, "Паки", { toggle(Panel.Packs) }, panel == Panel.Packs)
                }
            }
        }
    }

    // ---- диалоги
    vm.busy?.let { b ->
        AlertDialog(onDismissRequest = {}, confirmButton = {}, text = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LinearProgressIndicator(Modifier.width(60.dp)); Spacer(Modifier.width(12.dp)); Text(b)
            }
        })
    }
    vm.message?.let { m ->
        AlertDialog(onDismissRequest = { vm.message = null }, confirmButton = { TextButton({ vm.message = null }) { Text("OK") } }, text = { Text(m) })
    }
    if (confirmNew) {
        AlertDialog(
            onDismissRequest = { confirmNew = false },
            title = { Text("Новый проект?") },
            text = { Text("Текущий проект будет очищен. Файлы на телефоне не удаляются.") },
            confirmButton = { TextButton({ confirmNew = false; panel = null; vm.newProject() }) { Text("Очистить") } },
            dismissButton = { TextButton({ confirmNew = false }) { Text("Отмена") } },
        )
    }
    if (showExport) ExportDialog(vm, onClose = { showExport = false })
    if (vm.exporting) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Экспорт") },
            text = {
                Column {
                    LinearProgressIndicator(progress = { vm.exportProgress }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.size(8.dp))
                    Text("${(vm.exportProgress * 100).toInt()}%  — не сворачивайте приложение")
                }
            },
            confirmButton = { TextButton({ vm.cancelExport() }) { Text("Отмена") } },
        )
    }
    vm.exportDone?.let { r ->
        AlertDialog(
            onDismissRequest = { vm.exportDone = null },
            title = { Text("Готово") },
            text = { Text("Сохранено в Movies/CutFlow\n${r.summary}") },
            confirmButton = {
                TextButton({
                    ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(r.uri, "video/mp4").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
                    vm.exportDone = null
                }) { Text("Открыть") }
            },
            dismissButton = { TextButton({ vm.exportDone = null }) { Text("Закрыть") } },
        )
    }
    vm.exportError?.let { e ->
        AlertDialog(onDismissRequest = { vm.exportError = null }, confirmButton = { TextButton({ vm.exportError = null }) { Text("OK") } },
            title = { Text("Ошибка экспорта") }, text = { Text(e) })
    }
}

/** Время читает playhead само, поэтому перерисовывается только этот маленький кусок, а не весь экран. */
@Composable
private fun PlayTime(vm: EditorViewModel) {
    Text(fmtTime(vm.playhead) + " / " + fmtTime(vm.total), fontSize = 12.sp, color = Color(0xFFB8BCC6))
}

@Composable
private fun PlayIcon(vm: EditorViewModel) {
    Icon(if (vm.playing) Ic.Pause else Ic.Play, MaterialTheme.colorScheme.onPrimary, 24.dp)
}

/** Экран предпросмотра: SurfaceView, в который GL-поток рисует кадры напрямую. Разрешение ограничено 720p. */
@Composable
private fun PreviewSurface(vm: EditorViewModel, modifier: Modifier) {
    val aspect = vm.project.aspect
    val ph = 720
    val pw = ((ph * aspect) / 2f).roundToInt() * 2
    AndroidView(
        modifier = modifier,
        factory = { c ->
            SurfaceView(c).apply {
                holder.addCallback(object : SurfaceHolder.Callback {
                    override fun surfaceCreated(h: SurfaceHolder) {}
                    override fun surfaceChanged(h: SurfaceHolder, format: Int, w: Int, hh: Int) { vm.attachSurface(h.surface, w, hh) }
                    override fun surfaceDestroyed(h: SurfaceHolder) { vm.detachSurface() }
                })
            }
        },
        update = { v -> v.holder.setFixedSize(pw, ph) },
    )
}

@Composable
private fun ExportDialog(vm: EditorViewModel, onClose: () -> Unit) {
    var res by remember { mutableIntStateOf(1080) }
    var fps by remember { mutableIntStateOf(60) }
    var hevc by remember { mutableStateOf(false) }
    var quality by remember { mutableIntStateOf(1) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Экспорт видео") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Разрешение", fontSize = 13.sp, color = Color.Gray)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(720 to "720p", 1080 to "1080p", 1440 to "2K", 2160 to "4K").forEach { (v, n) -> FilterChip(res == v, { res = v }, { Text(n) }) }
                }
                Text("Кадров в секунду", fontSize = 13.sp, color = Color.Gray, modifier = Modifier.padding(top = 8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(24, 30, 48, 60, 90, 120).forEach { v -> FilterChip(fps == v, { fps = v }, { Text("$v") }) }
                }
                Text("Кодек", fontSize = 13.sp, color = Color.Gray, modifier = Modifier.padding(top = 8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(!hevc, { hevc = false }, { Text("H.264 (совместимо)") })
                    FilterChip(hevc, { hevc = true }, { Text("H.265 / HEVC (меньше размер)") })
                }
                Text("Качество", fontSize = 13.sp, color = Color.Gray, modifier = Modifier.padding(top = 8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Обычное", "Высокое", "Максимум").forEachIndexed { i, n -> FilterChip(quality == i, { quality = i }, { Text(n) }) }
                }
                Text("Если телефон не умеет выбранные параметры, приложение подберёт ближайшие и покажет итог.",
                    fontSize = 12.sp, color = Color.Gray, modifier = Modifier.padding(top = 10.dp))
            }
        },
        confirmButton = { TextButton({ onClose(); vm.startExport(Exporter.Settings(res, fps, hevc, quality)) }) { Text("Экспортировать") } },
        dismissButton = { TextButton(onClose) { Text("Отмена") } },
    )
}
