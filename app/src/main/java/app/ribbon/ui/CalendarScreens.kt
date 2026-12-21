package app.ribbon.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.ribbon.AppViewModel
import app.ribbon.Dest
import java.text.NumberFormat
import java.text.Normalizer
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalendarScreen(vm: AppViewModel) {
    val t = LocalTheme.current
    val today = LocalDate.now()
    var ym by remember { mutableStateOf(YearMonth.from(today)) }
    var moodMode by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(today) }
    val byDate = remember(vm.entries) { vm.entries.groupBy { it.entryDate } }
    val dayEntries = byDate[selected.toString()].orEmpty()
    val shape = RoundedCornerShape(10.dp)

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(ym.month.fullName(), style = serif(34, t.ink, FontWeight.Light), modifier = Modifier.alignByBaseline())
                Text(ym.year.toString(), style = chrome(16, t.muted), modifier = Modifier.alignByBaseline())
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.clip(shape).border(1.dp, t.line, shape)) {
                    listOf("Entries" to false, "Mood" to true).forEach { (label, m) ->
                        val on = moodMode == m
                        Text(
                            label, style = chrome(14, if (on) t.onAccent else t.muted, if (on) FontWeight.SemiBold else FontWeight.Normal),
                            modifier = Modifier.background(if (on) t.accent else Color.Transparent).clickable { moodMode = m }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Text("◂", style = chrome(20, t.ink), modifier = Modifier.clickable { ym = ym.minusMonths(1) }.padding(horizontal = 14.dp, vertical = 6.dp))
                Text("▸", style = chrome(20, t.ink), modifier = Modifier.clickable { ym = ym.plusMonths(1) }.padding(horizontal = 14.dp, vertical = 6.dp))
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("M", "T", "W", "T", "F", "S", "S").forEach {
                    Text(it, style = chrome(12, t.muted), textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                }
            }
            val lead = ym.atDay(1).dayOfWeek.value - 1
            val rows = (lead + ym.lengthOfMonth() + 6) / 7
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (r in 0 until rows) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (c in 0..6) {
                        val day = r * 7 + c - lead + 1
                        if (day < 1 || day > ym.lengthOfMonth()) Spacer(Modifier.weight(1f).height(46.dp))
                        else {
                            val d = ym.atDay(day)
                            DayCell(d, byDate[d.toString()].orEmpty(), moodMode, d == selected, d == today, d.isAfter(today),
                                onClick = { selected = d },
                                onLong = { vm.open(Dest.Editor(null, d.toString())) })
                        }
                    }
                }
            }
            Hairline(Modifier.padding(top = 18.dp, bottom = 14.dp))
            Text(
                "${selected.format(DAY_MONTH)} · ${if (dayEntries.size == 1) "1 entry" else "${dayEntries.size} entries"}",
                style = chrome(16, t.ink, FontWeight.SemiBold)
            )
            if (dayEntries.isEmpty()) Text(
                "Nothing written on this day. Write the first entry.", style = chrome(14, t.accent, FontWeight.SemiBold),
                modifier = Modifier.padding(top = 12.dp).clickable { vm.open(Dest.Editor(null, selected.toString())) }
            )
        }
        items(dayEntries) { e ->
            EntryRow(e, showRail = false, showDate = false) { vm.open(Dest.Reader(e.id)) }
            Hairline()
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RowScope.DayCell(
    d: LocalDate, entries: List<app.ribbon.data.Entry>, moodMode: Boolean,
    selected: Boolean, isToday: Boolean, future: Boolean, onClick: () -> Unit, onLong: () -> Unit
) {
    val t = LocalTheme.current
    val shape = RoundedCornerShape(10.dp)
    val count = entries.size
    val mood = entries.mapNotNull { it.mood }.takeIf { it.isNotEmpty() }?.average()?.roundToInt()
    val bg = when {
        selected -> t.accent
        future -> Color.Transparent
        moodMode && mood != null -> t.moods[(mood - 1).coerceIn(0, 4)]
        moodMode -> t.surface
        else -> t.heat(count)
    }
    val fg = when {
        selected -> t.onAccent
        future -> t.muted
        else -> t.onFill(bg)
    }
    val ring = when {
        isToday -> Modifier.border(2.dp, t.accent, shape)
        !future && !selected && (if (moodMode) mood == null else count == 0) -> Modifier.border(1.dp, t.line, shape)
        else -> Modifier
    }
    Box(
        Modifier.weight(1f).height(46.dp).clip(shape).background(bg).then(ring)
            .combinedClickable(onClick = onClick, onLongClick = onLong),
        contentAlignment = Alignment.Center
    ) { Text(d.dayOfMonth.toString(), style = chrome(14, fg, if (selected) FontWeight.SemiBold else FontWeight.Normal)) }
}

@Composable
fun MemoriesScreen(vm: AppViewModel) {
    val t = LocalTheme.current
    val today = LocalDate.now()
    val past = vm.entries.filter {
        val d = it.date(); d.monthValue == today.monthValue && d.dayOfMonth == today.dayOfMonth && d.year < today.year
    }.sortedByDescending { it.entryDate }
    var year by remember(past) { mutableStateOf(past.firstOrNull()?.date()?.year) }
    val shown = past.firstOrNull { it.date().year == year }
    val favs = vm.entries.count { it.favorite }
    val thisYear = vm.entries.filter { it.date().year == today.year }
    val words = thisYear.sumOf { it.wordCount }
    val days = thisYear.map { it.date() }.distinct().sorted()
    var best = 0; var run = 0; var prev: LocalDate? = null
    for (d in days) {
        run = if (prev != null && prev.plusDays(1) == d) run + 1 else 1
        best = max(best, run); prev = d
    }
    val nf = NumberFormat.getIntegerInstance(Locale.ENGLISH)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {
        Text("Memories", style = serif(34, t.ink, FontWeight.Light), modifier = Modifier.padding(vertical = 8.dp))
        if (shown != null) {
            val card = RoundedCornerShape(20.dp)
            Column(
                Modifier.padding(top = 10.dp, bottom = 10.dp).fillMaxWidth().clip(card).background(t.surface).border(1.dp, t.line, card)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("On this day", style = chrome(13, t.accent, FontWeight.SemiBold))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    past.map { it.date().year }.distinct().forEach { y ->
                        val on = y == year
                        val chip = RoundedCornerShape(10.dp)
                        Text(
                            y.toString(), style = chrome(13, if (on) t.onAccent else t.accent, FontWeight.SemiBold),
                            modifier = Modifier.clip(chip).background(if (on) t.accent else Color.Transparent)
                                .border(1.dp, t.accent, chip).clickable { year = y }.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                Text(
                    shown.previewText(), style = serif(16, t.ink, FontWeight.Normal, 1.5f), maxLines = 4,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.clickable { vm.open(Dest.Reader(shown.id)) }
                )
            }
        }
        MemoryRow("Favorites", "$favs ${if (favs == 1) "entry" else "entries"}") { vm.open(Dest.Favorites) }
        MemoryRow("Surprise me", "") { vm.entries.randomOrNull()?.let { vm.open(Dest.Reader(it.id)) } }
        Text("This year", style = chrome(16, t.ink, FontWeight.SemiBold), modifier = Modifier.padding(top = 28.dp, bottom = 12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Stat(nf.format(thisYear.size), "entries", Modifier.weight(1f))
            Stat(nf.format(words), "words", Modifier.weight(1f))
            Stat(best.toString(), "day streak", Modifier.weight(1f))
        }
    }
}

@Composable
private fun MemoryRow(label: String, detail: String, onClick: () -> Unit) {
    val t = LocalTheme.current
    Hairline()
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = chrome(16, t.ink, FontWeight.SemiBold), modifier = Modifier.weight(1f))
        if (detail.isNotEmpty()) Text(detail, style = chrome(14, t.muted))
        Text("  ›", style = chrome(16, t.muted))
    }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier) {
    val t = LocalTheme.current
    Column(modifier) {
        Text(value, style = serif(32, t.ink, FontWeight.Light))
        Text(label, style = chrome(12, t.muted))
    }
}

@Composable
fun FavoritesScreen(vm: AppViewModel) {
    val t = LocalTheme.current
    val favs = vm.entries.filter { it.favorite }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 20.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("‹", style = chrome(32, t.ink), modifier = Modifier.clickable { vm.back() }.padding(horizontal = 8.dp))
            Text("Favorites", style = serif(24, t.ink, FontWeight.SemiBold), modifier = Modifier.padding(start = 8.dp))
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 20.dp)) {
            if (favs.isEmpty()) item {
                Text("No favorites yet. Tap the star in an entry.", style = chrome(14, t.muted), modifier = Modifier.padding(top = 16.dp))
            }
            items(favs) { e ->
                EntryRow(e, showRail = true, showDate = true) { vm.open(Dest.Reader(e.id)) }
                Hairline()
            }
        }
    }
}

@Composable
fun SearchScreen(vm: AppViewModel) {
    val t = LocalTheme.current
    var q by remember { mutableStateOf("") }
    val needle = Normalizer.normalize(q.trim(), Normalizer.Form.NFC)
    val results = remember(needle, vm.entries) {
        if (needle.isEmpty()) emptyList()
        else vm.entries.filter { "${it.title.orEmpty()} ${it.body}".contains(needle, ignoreCase = true) }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Text("Search", style = serif(34, t.ink, FontWeight.Light), modifier = Modifier.padding(vertical = 8.dp))
        Field(q, { q = it }, "Search entries or #tags")
        if (needle.isNotEmpty() && results.isEmpty())
            Text("No entries match “$needle”.", style = chrome(14, t.muted), modifier = Modifier.padding(top = 16.dp))
        LazyColumn(Modifier.fillMaxSize().padding(top = 8.dp)) {
            items(results) { e ->
                EntryRow(e, showRail = true, showDate = true) { vm.open(Dest.Reader(e.id)) }
                Hairline()
            }
        }
    }
}
