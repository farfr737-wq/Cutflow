@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.cutflow.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

enum class Panel(val title: String) {
    Trim("Обрезка"), Speed("Скорость"), Volume("Громкость"), Filter("Фильтры"), Adjust("Коррекция цвета"),
    Frame("Кадр"), Transition("Переход"), TextEdit("Текст и шрифт"), TextStyle("Оформление"), TextAnim("Анимация"),
    TextTime("Время текста"), AudioEdit("Звуковая дорожка"), Sounds("Звуки и музыка"), Templates("Шаблоны"),
    Canvas("Холст"), Packs("Паки"),
}

private val DANGER = Color(0xFFFF6B6B)
private val COLORS = listOf(
    0xFFFFFFFF, 0xFF000000, 0xFFFF3B30, 0xFFFF9500, 0xFFFFD400, 0xFF34C759,
    0xFF38E8C6, 0xFF0A84FF, 0xFF5E5CE6, 0xFFFF2D92, 0xFFB0B0B0, 0xFF8B5E3C,
).map { it.toInt() }

private fun f1(v: Float) = String.format(Locale.US, "%.1f", v)
private fun f2(v: Float) = String.format(Locale.US, "%.2f", v)

// ---------------------------------------------------------------------------- виджеты

@Composable
fun Section(title: String) {
    Text(title, fontSize = 12.sp, color = Color(0xFF8A8F99), modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
}

@Composable
fun Hint(s: String) { Text(s, color = Color(0xFF8A8F99), fontSize = 13.sp) }

@Composable
fun LabeledSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, valueText: String, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 13.sp, modifier = Modifier.width(92.dp))
        Slider(value.coerceIn(range.start, range.endInclusive), onChange, valueRange = range, modifier = Modifier.weight(1f))
        Text(valueText, fontSize = 12.sp, modifier = Modifier.width(52.dp))
    }
}

@Composable
fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, Modifier.weight(1f), fontSize = 14.sp)
        Switch(checked, onChange)
    }
}

@Composable
fun ColorRow(selected: Int, onPick: (Int) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        COLORS.forEach { c ->
            Box(
                Modifier.size(30.dp).clip(RoundedCornerShape(15.dp)).background(Color(c))
                    .border(if (c == selected) 3.dp else 1.dp, if (c == selected) MaterialTheme.colorScheme.primary else Color.Gray, RoundedCornerShape(15.dp))
                    .clickable { onPick(c) },
            )
        }
    }
}

@Composable
fun ActionBtn(ic: Ic, text: String, onClick: () -> Unit, filled: Boolean = false, danger: Boolean = false, enabled: Boolean = true) {
    val content: @Composable () -> Unit = {
        Icon(ic, if (filled) MaterialTheme.colorScheme.onPrimary else if (danger) DANGER else MaterialTheme.colorScheme.onSurface, 18.dp)
        Spacer(Modifier.width(6.dp))
        Text(text, fontSize = 13.sp)
    }
    if (filled) Button(onClick, enabled = enabled, contentPadding = ButtonDefaults.ContentPadding) { content() }
    else OutlinedButton(onClick, enabled = enabled, colors = ButtonDefaults.outlinedButtonColors(contentColor = if (danger) DANGER else MaterialTheme.colorScheme.onSurface)) { content() }
}

// ---------------------------------------------------------------------------- клип

@Composable
fun TrimPanel(vm: EditorViewModel, c: Clip) {
    if (c.isImage) {
        LabeledSlider("Длительность", (c.outUs - c.inUs) / 1e6f, 0.5f..15f, f1((c.outUs - c.inUs) / 1e6f) + " с") {
            vm.updateClip(c.id, "dur") { x -> x.copy(outUs = x.inUs + (it * 1e6f).toLong()) }
        }
    } else {
        RangeSlider(
            value = (c.inUs / 1e6f)..(c.outUs / 1e6f),
            onValueChange = { r ->
                if (r.endInclusive - r.start >= 0.3f)
                    vm.updateClip(c.id, "trim") { x -> x.copy(inUs = (r.start * 1e6f).toLong(), outUs = (r.endInclusive * 1e6f).toLong()) }
            },
            valueRange = 0f..(c.sourceUs / 1e6f).coerceAtLeast(0.5f),
        )
        Text("${fmtTime(c.inUs)}  —  ${fmtTime(c.outUs)}   (всего ${fmtTime(c.sourceUs)})", fontSize = 12.sp, color = Color(0xFF8A8F99))
    }
}

@Composable
fun SpeedPanel(vm: EditorViewModel, c: Clip) {
    LabeledSlider("Скорость", c.speed, 0.25f..4f, "x" + f2(c.speed)) { vm.updateClip(c.id, "speed") { x -> x.copy(speed = it) } }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(0.25f, 0.5f, 1f, 2f, 3f, 4f).forEach { v ->
            FilterChip(c.speed == v, { vm.updateClip(c.id) { x -> x.copy(speed = v) } }, { Text("x$v") })
        }
    }
}

@Composable
fun VolumePanel(vm: EditorViewModel, c: Clip) {
    if (c.isImage) { Hint("У фото нет звука."); return }
    LabeledSlider("Громкость", c.volume, 0f..2f, "${(c.volume * 100).toInt()}%") { vm.updateClip(c.id, "vol") { x -> x.copy(volume = it) } }
    SwitchRow("Выключить звук клипа", c.volume == 0f) { off -> vm.updateClip(c.id) { x -> x.copy(volume = if (off) 0f else 1f) } }
}

@Composable
fun FilterPanel(vm: EditorViewModel, c: Clip) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Filters.list.forEach { (id, name) -> FilterChip(c.filter == id, { vm.updateClip(c.id) { it.copy(filter = id) } }, { Text(name) }) }
    }
    Spacer(Modifier.size(8.dp))
    ActionBtn(Ic.Filter, "Применить ко всем клипам", { vm.update { p -> p.copy(clips = p.clips.map { it.copy(filter = c.filter) }) } })
}

@Composable
fun AdjustPanel(vm: EditorViewModel, c: Clip) {
    LabeledSlider("Яркость", c.brightness, -0.5f..0.5f, f2(c.brightness)) { vm.updateClip(c.id, "bri") { x -> x.copy(brightness = it) } }
    LabeledSlider("Контраст", c.contrast, 0.5f..1.5f, f2(c.contrast)) { vm.updateClip(c.id, "con") { x -> x.copy(contrast = it) } }
    LabeledSlider("Насыщенность", c.saturation, 0f..2f, f2(c.saturation)) { vm.updateClip(c.id, "sat") { x -> x.copy(saturation = it) } }
    TextButton({ vm.updateClip(c.id) { x -> x.copy(brightness = 0f, contrast = 1f, saturation = 1f) } }) { Text("Сбросить") }
}

@Composable
fun FramePanel(vm: EditorViewModel, c: Clip) {
    LabeledSlider("Масштаб", c.zoom, 0.5f..3f, f2(c.zoom)) { vm.updateClip(c.id, "zoom") { x -> x.copy(zoom = it) } }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ActionBtn(Ic.Rotate, "Повернуть 90", { vm.updateClip(c.id) { x -> x.copy(rotation = (x.rotation + 90f) % 360f) } })
        Text("${c.rotation.toInt()} градусов", fontSize = 12.sp, color = Color(0xFF8A8F99))
    }
    SwitchRow("Зеркало", c.mirror) { v -> vm.updateClip(c.id) { x -> x.copy(mirror = v) } }
    SwitchRow("Заполнить кадр (обрезать края)", c.fill) { v -> vm.updateClip(c.id) { x -> x.copy(fill = v) } }
    SwitchRow("Плавный наезд (Ken Burns)", c.kenBurns) { v -> vm.updateClip(c.id) { x -> x.copy(kenBurns = v) } }
}

@Composable
fun TransitionPanel(vm: EditorViewModel, c: Clip, index: Int) {
    Library.version
    if (index <= 0) { Hint("У первого клипа нет перехода. Выберите любой другой клип."); return }
    LabeledSlider("Длительность", c.transitionUs / 1e6f, 0.2f..2.5f, f1(c.transitionUs / 1e6f) + " с") {
        vm.updateClip(c.id, "tdur") { x -> x.copy(transitionUs = (it * 1e6f).toLong()) }
    }
    ActionBtn(Ic.Transition, "Применить ко всем стыкам", {
        vm.update { p -> p.copy(clips = p.clips.mapIndexed { i, x -> if (i == 0) x else x.copy(transition = c.transition, transitionUs = c.transitionUs) }) }
    })
    Section("Переходов: ${Library.transitions.size - 1}")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Library.transitions.forEach { t ->
            FilterChip(c.transition == t.id, { vm.setTransition(c.id, t.id) }, { Text(t.name + if (t.pack != null) " (${t.pack})" else "") })
        }
    }
}

// ---------------------------------------------------------------------------- текст

@Composable
fun TextEditPanel(vm: EditorViewModel, t: TextItem) {
    Library.version
    OutlinedTextField(t.text, { v -> vm.updateText(t.id, "txt") { it.copy(text = v) } }, Modifier.fillMaxWidth(), label = { Text("Текст") })
    Section("Шрифт (${Library.fonts.size})")
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(Library.fonts, key = { it.id }) { f ->
            val tf = remember(f.id) { Library.typeface(f.id) }
            FilterChip(t.font == f.id, { vm.updateText(t.id) { it.copy(font = f.id) } }, { Text(f.name, fontFamily = FontFamily(tf)) })
        }
    }
    LabeledSlider("Размер", t.sizeFrac, 0.02f..0.3f, "${(t.sizeFrac * 100).toInt()}") { vm.updateText(t.id, "size") { x -> x.copy(sizeFrac = it) } }
    SwitchRow("Жирный", t.bold) { v -> vm.updateText(t.id) { it.copy(bold = v) } }
}

@Composable
fun TextStylePanel(vm: EditorViewModel, t: TextItem) {
    Section("Цвет текста")
    ColorRow(t.color) { c -> vm.updateText(t.id) { it.copy(color = c) } }
    SwitchRow("Обводка", t.stroke) { v -> vm.updateText(t.id) { it.copy(stroke = v) } }
    if (t.stroke) ColorRow(t.strokeColor) { c -> vm.updateText(t.id) { it.copy(strokeColor = c) } }
    SwitchRow("Тень", t.shadow) { v -> vm.updateText(t.id) { it.copy(shadow = v) } }
    Section("Плашка под текстом")
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton({ vm.updateText(t.id) { it.copy(bgColor = 0) } }) { Text("Нет") }
        COLORS.forEach { c ->
            Box(Modifier.size(30.dp).clip(RoundedCornerShape(6.dp)).background(Color(c))
                .clickable { vm.updateText(t.id) { it.copy(bgColor = (c and 0x00FFFFFF) or 0xAA000000.toInt()) } })
        }
    }
    Section("Положение")
    LabeledSlider("По горизонтали", t.x, 0f..1f, f2(t.x)) { vm.updateText(t.id, "x") { x -> x.copy(x = it) } }
    LabeledSlider("По вертикали", t.y, 0f..1f, f2(t.y)) { vm.updateText(t.id, "y") { x -> x.copy(y = it) } }
}

@Composable
fun TextAnimPanel(vm: EditorViewModel, t: TextItem) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        TEXT_ANIMS.forEach { (id, name) -> FilterChip(t.anim == id, { vm.updateText(t.id) { it.copy(anim = id) } }, { Text(name) }) }
    }
}

@Composable
fun TextTimePanel(vm: EditorViewModel, t: TextItem) {
    val tot = vm.total.coerceAtLeast(1_000_000L)
    LabeledSlider("Начало", t.startUs / 1e6f, 0f..(tot / 1e6f), f1(t.startUs / 1e6f) + " с") { vm.updateText(t.id, "st") { x -> x.copy(startUs = (it * 1e6f).toLong()) } }
    LabeledSlider("Длительность", t.durUs / 1e6f, 0.3f..30f, f1(t.durUs / 1e6f) + " с") { vm.updateText(t.id, "du") { x -> x.copy(durUs = (it * 1e6f).toLong()) } }
    ActionBtn(Ic.Clock, "Начать с маркера", { vm.updateText(t.id) { x -> x.copy(startUs = vm.playhead) } })
    Hint("Блок текста на таймлайне можно перетаскивать пальцем.")
}

// ---------------------------------------------------------------------------- звук

@Composable
fun AudioEditPanel(vm: EditorViewModel, a: AudioItem) {
    LabeledSlider("Громкость", a.volume, 0f..2f, "${(a.volume * 100).toInt()}%") { vm.updateAudio(a.id, "av") { x -> x.copy(volume = it) } }
    LabeledSlider("Начало", a.startUs / 1e6f, 0f..(vm.total.coerceAtLeast(1_000_000L) / 1e6f), f1(a.startUs / 1e6f) + " с") { vm.updateAudio(a.id, "as") { x -> x.copy(startUs = (it * 1e6f).toLong()) } }
    if (a.music) LabeledSlider("Длина", a.durUs / 1e6f, 0.5f..600f, f1(a.durUs / 1e6f) + " с") { vm.updateAudio(a.id, "ad") { x -> x.copy(durUs = (it * 1e6f).toLong()) } }
    ActionBtn(Ic.Clock, "Начать с маркера", { vm.updateAudio(a.id) { x -> x.copy(startUs = vm.playhead) } })
}

@Composable
fun SoundsPanel(vm: EditorViewModel, onPickMusic: () -> Unit) {
    Library.version
    var picked by remember { mutableStateOf<SoundDef?>(null) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ActionBtn(Ic.Music, "Музыка из файла", onPickMusic, filled = true)
        ActionBtn(Ic.Plus, "Добавить на маркер", {
            val s = picked
            if (s == null) vm.msg("Сначала выберите звук из списка")
            else if (s.uri == null) vm.addSfx(s.id, s.name) else vm.addSoundFile(s.uri, s.name, false)
        })
    }
    Hint("Нажмите на эффект, чтобы прослушать и выбрать.")
    Library.sounds.groupBy { it.pack ?: it.cat }.forEach { (cat, list) ->
        Section(cat)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            list.forEach { s -> FilterChip(picked?.id == s.id, { picked = s; vm.audition(s) }, { Text(s.name) }) }
        }
    }
}

// ---------------------------------------------------------------------------- общие

@Composable
fun TemplatesPanel(vm: EditorViewModel) {
    Library.version
    Hint("Шаблон применяется к клипам проекта: фильтр, переходы, тайминг, тексты, звуки. Отмена — стрелка назад.")
    Spacer(Modifier.size(8.dp))
    Library.templates.forEach { t ->
        Card(
            Modifier.fillMaxWidth().padding(vertical = 3.dp).clickable { vm.applyTemplate(t.json) },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        ) { Text(t.name + if (t.pack != null) "   (${t.pack})" else "", Modifier.padding(14.dp)) }
    }
}

@Composable
fun CanvasPanel(vm: EditorViewModel) {
    val opts = listOf("16:9" to 16f / 9f, "9:16" to 9f / 16f, "1:1" to 1f, "4:5" to 0.8f, "3:4" to 0.75f, "4:3" to 4f / 3f, "21:9" to 21f / 9f)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        opts.forEach { (n, a) -> FilterChip(kotlin.math.abs(vm.project.aspect - a) < 0.01f, { vm.setAspect(a) }, { Text(n) }) }
    }
    Spacer(Modifier.size(8.dp))
    Hint("Для каждого клипа можно выбрать «Вписать» или «Заполнить кадр» в инструменте «Кадр».")
}

@Composable
fun PacksPanel(vm: EditorViewModel, onPick: () -> Unit) {
    Library.version
    ActionBtn(Ic.Pack, "Установить пак (.zip)", onPick, filled = true)
    Spacer(Modifier.size(6.dp))
    Hint("Пак может содержать переходы (.glsl), шрифты, звуки и шаблоны. Формат описан в README.md проекта.")
    Section("Установленные паки")
    val packs = Library.packs
    if (packs.isEmpty()) Hint("Пока нет.")
    packs.forEach { n ->
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(n, Modifier.weight(1f))
            TextButton({ vm.removePack(n) }) { Text("Удалить", color = DANGER) }
        }
    }
    Section("Библиотека")
    Text("Переходов: ${Library.transitions.size - 1}   Шрифтов: ${Library.fonts.size}   Звуков: ${Library.sounds.size}   Шаблонов: ${Library.templates.size}", fontSize = 13.sp)
}
