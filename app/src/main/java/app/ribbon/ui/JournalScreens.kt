package app.ribbon.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.sp
import app.ribbon.AppViewModel
import app.ribbon.Dest
import app.ribbon.data.Entry
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.math.abs

@Composable
fun EntryRow(e: Entry, showRail: Boolean, showDate: Boolean, onClick: () -> Unit) {
    val t = LocalTheme.current
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(top = 18.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (showRail) Column(Modifier.width(42.dp)) {
            if (showDate) {
                val d = e.date()
                Text(d.dayOfMonth.toString(), style = serif(34, if (d == LocalDate.now()) t.accent else t.ink, FontWeight.Light))
                Text(d.weekdayShort(), style = chrome(12, t.muted))
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(e.displayTitle(), style = serif(18, t.ink, FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            val preview = e.previewText()
            if (preview.isNotEmpty() && !e.title.isNullOrBlank())
                Text(preview, style = serif(15, t.muted, FontWeight.Normal, 1.5f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            val tags = e.tags().take(3)
            if (e.mood != null || tags.isNotEmpty()) Row(
                Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                e.mood?.let { MoodDot(it); Text(MoodLabels[(it - 1).coerceIn(0, 4)], style = chrome(12, t.muted)) }
                tags.forEach { Text(it, style = chrome(12, t.accent)) }
            }
        }
    }
}

private sealed interface Item {
    data class Month(val label: String) : Item
    data class Row(val e: Entry, val showDate: Boolean) : Item
}

@Composable
fun JournalScreen(vm: AppViewModel) {
    val t = LocalTheme.current
    val today = LocalDate.now()
    var menu by remember { mutableStateOf(false) }
    val entries = vm.entries
    val items = remember(entries) {
        val out = mutableListOf<Item>()
        var prev: Entry? = null
        for (e in entries) {
            val d = e.date()
            val p = prev?.date()
            if (p != null && (p.year != d.year || p.month != d.month)) out.add(Item.Month("${d.month.fullName()} ${d.year}"))
            out.add(Item.Row(e, p == null || p != d))
            prev = e
        }
        out
    }
    val cont = entries.firstOrNull { it.id == vm.continueId }
    val otd = entries.filter {
        val d = it.date(); d.monthValue == today.monthValue && d.dayOfMonth == today.dayOfMonth && d.year < today.year
    }.maxByOrNull { it.entryDate }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(today.month.fullName(), style = serif(44, t.ink, FontWeight.Light).copy(letterSpacing = (-1.4).sp), modifier = Modifier.alignByBaseline())
            Text(today.year.toString(), style = chrome(15, t.muted), modifier = Modifier.alignByBaseline())
            Spacer(Modifier.weight(1f))
            Box {
                Text("···", style = chrome(20, t.muted), modifier = Modifier.clickable { menu = true })
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Lock now") }, onClick = { menu = false; vm.lock() })
                }
            }
        }
        Box(Modifier.weight(1f)) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 88.dp)) {
                if (cont != null) item {
                    Row(
                        Modifier.fillMaxWidth().clickable { vm.open(Dest.Reader(cont.id)) }.padding(top = 10.dp, bottom = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Ribbon(16.dp, 46.dp)
                        Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Continue reading", style = chrome(16, t.ink, FontWeight.SemiBold))
                            Text("${cont.date().format(DAY_MONTH)} · ${cont.displayTitle()}", style = chrome(13, t.muted), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                if (otd != null) item {
                    val shape = RoundedCornerShape(20.dp)
                    Column(
                        Modifier.padding(bottom = 10.dp).fillMaxWidth().clip(shape).background(t.surface)
                            .border(1.dp, t.line, shape).clickable { vm.open(Dest.Reader(otd.id)) }
                            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.width(18.dp).height(2.dp).background(t.accent))
                            Text("On this day · ${otd.date().year}", style = chrome(13, t.accent, FontWeight.SemiBold))
                        }
                        Text(
                            otd.previewText(), style = serif(17, t.ink, FontWeight.Normal, 1.55f).copy(fontStyle = FontStyle.Italic),
                            maxLines = 3, overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (entries.isEmpty()) item {
                    Column(
                        Modifier.fillMaxWidth().padding(top = 72.dp).clickable { vm.open(Dest.Editor(null, null)) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Ribbon(28.dp, 96.dp)
                        Text("Your first page is waiting", style = serif(24, t.ink, FontWeight.SemiBold))
                        Text("Write the first entry", style = chrome(15, t.accent, FontWeight.SemiBold))
                    }
                }
                items(items) { it ->
                    when (it) {
                        is Item.Month -> Text(it.label, style = serif(22, t.ink, FontWeight.Light), modifier = Modifier.padding(top = 20.dp, bottom = 4.dp))
                        is Item.Row -> {
                            EntryRow(it.e, showRail = true, showDate = it.showDate) { vm.open(Dest.Reader(it.e.id)) }
                            Hairline(Modifier.padding(start = 58.dp))
                        }
                    }
                }
            }
            WriteButton(Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 20.dp)) {
                vm.open(Dest.Editor(null, null))
            }
        }
    }
}

@Composable
fun ReaderScreen(vm: AppViewModel, id: Long) {
    val t = LocalTheme.current
    val idx = vm.entries.indexOfFirst { it.id == id }
    if (idx < 0) { LaunchedEffect(Unit) { vm.back() }; return }
    val e = vm.entries[idx]
    val d = e.date()
    val older = vm.entries.getOrNull(idx + 1)
    val newer = vm.entries.getOrNull(idx - 1)
    var menu by remember { mutableStateOf(false) }
    LaunchedEffect(id) { vm.markRead(id) }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 14.dp, end = 68.dp, top = 10.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically
            ) {
                Text("‹", style = chrome(32, t.ink), modifier = Modifier.clickable { vm.back() }.padding(horizontal = 8.dp))
                Spacer(Modifier.weight(1f))
                Star(e.favorite) { vm.toggleFavorite(e) }
                Box {
                    Text("···", style = chrome(20, t.muted), modifier = Modifier.clickable { menu = true })
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("Edit") }, onClick = { menu = false; vm.open(Dest.Editor(e.id, null)) })
                        DropdownMenuItem(text = { Text("Delete") }, onClick = { menu = false; vm.delete(e.id) })
                    }
                }
            }
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 14.dp).widthIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(d.dayOfMonth.toString(), style = serif(80, t.ink, FontWeight.Light).copy(letterSpacing = (-3).sp))
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(d.weekdayFull(), style = chrome(16, t.ink, FontWeight.SemiBold))
                        Text("${d.month.fullName()} ${d.year}", style = chrome(14, t.muted))
                    }
                }
                if (!e.title.isNullOrBlank()) Text(e.title, style = serif(26, t.ink, FontWeight.SemiBold, 1.2f))
                Box(Modifier.width(28.dp).height(2.dp).background(t.accent))
                Markdown(e.body)
            }
            Hairline()
            Row(Modifier.fillMaxWidth().padding(start = 28.dp, end = 28.dp, top = 16.dp, bottom = 30.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                if (older != null) Text("‹  ${older.date().format(DAY_MONTH)}", style = chrome(15, t.muted), modifier = Modifier.clickable { vm.open(Dest.Reader(older.id)) })
                else Spacer(Modifier)
                if (newer != null) Text("${newer.date().format(DAY_MONTH)}  ›", style = chrome(15, t.muted), modifier = Modifier.clickable { vm.open(Dest.Reader(newer.id)) })
            }
        }
        Ribbon(20.dp, 72.dp, Modifier.align(Alignment.TopEnd).padding(end = 24.dp))
    }
}

/** Outlined favorite star from the Reader design; filled once set. */
@Composable
private fun Star(on: Boolean, onClick: () -> Unit) {
    val t = LocalTheme.current
    val color = if (on) t.accent else t.ink
    Canvas(
        Modifier.clickable(onClick = onClick).padding(6.dp).size(22.dp)
            .semantics { contentDescription = if (on) "Remove favorite" else "Add favorite" }
    ) {
        val u = size.width / 24f
        val points = listOf(12f to 3.2f, 14.7f to 8.8f, 20.8f to 9.6f, 16.3f to 13.8f, 17.4f to 19.8f,
            12f to 16.8f, 6.6f to 19.8f, 7.7f to 13.8f, 3.2f to 9.6f, 9.3f to 8.8f)
        val path = Path()
        points.forEachIndexed { i, (x, y) -> if (i == 0) path.moveTo(x * u, y * u) else path.lineTo(x * u, y * u) }
        path.close()
        if (on) drawPath(path, color)
        drawPath(path, color, style = Stroke(width = 1.6f * u, join = StrokeJoin.Round))
    }
}

private fun TextFieldValue.wrap(m: String): TextFieldValue {
    val s = selection.min; val e = selection.max
    return copy(text = text.substring(0, s) + m + text.substring(s, e) + m + text.substring(e), selection = TextRange(s + m.length, e + m.length))
}

private fun TextFieldValue.linePrefix(p: String): TextFieldValue {
    val s = selection.min
    val ls = text.lastIndexOf('\n', s - 1) + 1
    return copy(text = text.substring(0, ls) + p + text.substring(ls), selection = TextRange(selection.min + p.length, selection.max + p.length))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(vm: AppViewModel, id: Long?, presetDate: String?) {
    val t = LocalTheme.current
    val scope = rememberCoroutineScope()
    val zone = ZoneId.systemDefault()
    val base = remember { id?.let { i -> vm.entries.firstOrNull { it.id == i } } }
    var title by remember { mutableStateOf(base?.title ?: "") }
    var body by remember { mutableStateOf(TextFieldValue(base?.body ?: "")) }
    var date by remember { mutableStateOf(base?.entryDate ?: presetDate ?: LocalDate.now().toString()) }
    var mood by remember { mutableStateOf(base?.mood) }
    var savedId by remember { mutableStateOf(id) }
    var dirty by remember { mutableStateOf(false) }
    var showMood by remember { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }
    val created = remember { base?.createdAtUtc ?: Instant.now().toString() }
    val focus = remember { FocusRequester() }

    fun build(): Entry? {
        if (title.isBlank() && body.text.isBlank()) return null
        val text = Normalizer.normalize(body.text, Normalizer.Form.NFC)
        return Entry(
            id = savedId ?: 0L, entryDate = date, createdAtUtc = created, updatedAtUtc = Instant.now().toString(),
            tzId = base?.tzId ?: zone.id,
            tzOffsetMin = base?.tzOffsetMin ?: (zone.rules.getOffset(Instant.now()).totalSeconds / 60),
            title = Normalizer.normalize(title.trim(), Normalizer.Form.NFC).ifBlank { null },
            body = text, mood = mood, favorite = base?.favorite ?: false,
            wordCount = text.split(Regex("\\s+")).count { it.isNotEmpty() }
        )
    }
    suspend fun persist() { if (dirty) build()?.let { savedId = vm.save(it) } }

    // Autosave: closing never loses text.
    LaunchedEffect(title, body.text, date, mood) { delay(1500); persist() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    val close: () -> Unit = { scope.launch { persist(); vm.back() } }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("×", style = chrome(30, t.muted), modifier = Modifier.clickable { close() })
            val shape = RoundedCornerShape(10.dp)
            Text(
                LocalDate.parse(date).format(DAY_MONTH_YEAR), style = chrome(14, t.ink, FontWeight.SemiBold),
                modifier = Modifier.clip(shape).background(t.surface).border(1.dp, t.line, shape).clickable { showPicker = true }.padding(horizontal = 12.dp, vertical = 8.dp)
            )
            Spacer(Modifier.weight(1f))
            Text(
                "Save", style = chrome(15, t.onAccent, FontWeight.SemiBold),
                modifier = Modifier.clip(shape).background(t.accent).clickable { close() }.padding(horizontal = 18.dp, vertical = 9.dp)
            )
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 28.dp).padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (base != null && base.tzId != zone.id) {
                val o = base.tzOffsetMin
                Text("Time zone: ${base.tzId}, UTC${if (o < 0) "-" else "+"}${abs(o) / 60}:${"%02d".format(abs(o) % 60)}", style = chrome(12, t.muted))
            }
            BasicTextField(
                value = title, onValueChange = { title = it; dirty = true }, modifier = Modifier.fillMaxWidth(),
                textStyle = serif(26, t.ink, FontWeight.SemiBold), cursorBrush = SolidColor(t.accent), singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                decorationBox = { inner -> Box { if (title.isEmpty()) Text("Title (optional)", style = serif(26, t.muted, FontWeight.SemiBold)); inner() } }
            )
            BasicTextField(
                value = body, onValueChange = { body = it; dirty = true },
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
                textStyle = serif(18, t.ink, FontWeight.Normal, 1.65f), cursorBrush = SolidColor(t.accent),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
            )
        }
        Hairline()
        if (showMood) Row(Modifier.fillMaxWidth().background(t.surface).padding(horizontal = 20.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            MoodLabels.forEachIndexed { i, label ->
                val on = mood == i + 1
                Row(
                    Modifier.clickable { mood = if (on) null else i + 1; dirty = true },
                    horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically
                ) {
                    MoodDot(i + 1)
                    Text(label, style = chrome(13, if (on) t.ink else t.muted, if (on) FontWeight.SemiBold else FontWeight.Normal))
                }
            }
        }
        Row(Modifier.fillMaxWidth().background(t.surface).padding(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
            val f = chrome(17, t.ink, FontWeight.SemiBold)
            Text("B", style = f, modifier = Modifier.clickable { body = body.wrap("**"); dirty = true })
            Text("I", style = f, modifier = Modifier.clickable { body = body.wrap("*"); dirty = true })
            Text("H", style = f, modifier = Modifier.clickable { body = body.linePrefix("# "); dirty = true })
            Text("\"", style = f, modifier = Modifier.clickable { body = body.linePrefix("> "); dirty = true })
            Text("•", style = f, modifier = Modifier.clickable { body = body.linePrefix("- "); dirty = true })
            Spacer(Modifier.weight(1f))
            Text("Photo", style = chrome(15, t.accent, FontWeight.SemiBold), modifier = Modifier.alpha(0.4f))
            Text("Mood", style = chrome(15, t.accent, FontWeight.SemiBold), modifier = Modifier.clickable { showMood = !showMood })
        }
    }

    if (showPicker) {
        val st = rememberDatePickerState(initialSelectedDateMillis = LocalDate.parse(date).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    st.selectedDateMillis?.let { date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString(); dirty = true }
                    showPicker = false
                }) { Text("Done") }
            }
        ) { DatePicker(state = st) }
    }
}
