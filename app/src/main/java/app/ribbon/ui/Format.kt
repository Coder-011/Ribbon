package app.ribbon.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.ribbon.data.Entry
import java.time.LocalDate
import java.time.Month
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as DateTextStyle
import java.util.Locale

val DAY_MONTH: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
val DAY_MONTH_YEAR: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

fun Entry.date(): LocalDate = LocalDate.parse(entryDate)
fun LocalDate.weekdayShort(): String = dayOfWeek.getDisplayName(DateTextStyle.SHORT, Locale.ENGLISH)
fun LocalDate.weekdayFull(): String = dayOfWeek.getDisplayName(DateTextStyle.FULL, Locale.ENGLISH)
fun Month.fullName(): String = getDisplayName(DateTextStyle.FULL, Locale.ENGLISH)

private val TAG = Regex("#\\p{L}[\\p{L}\\p{M}\\p{N}_]*")
fun Entry.tags(): List<String> = TAG.findAll(body).map { it.value }.distinct().toList()
fun Entry.previewText(): String = body.replace(Regex("[*_#>]+"), "").replace(Regex("\\s+"), " ").trim()
fun Entry.displayTitle(): String = title?.takeIf { it.isNotBlank() } ?: previewText().take(40)

fun inlineMd(s: String): AnnotatedString = buildAnnotatedString {
    var last = 0
    for (m in Regex("\\*\\*(.+?)\\*\\*|\\*(.+?)\\*").findAll(s)) {
        append(s.substring(last, m.range.first))
        val bold = m.groups[1]?.value
        if (bold != null) withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(bold) }
        else withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(m.groups[2]?.value ?: "") }
        last = m.range.last + 1
    }
    append(s.substring(last))
}

/** Markdown subset: heading, bold, italic, quote, list. Left-aligned, never justified. */
@Composable
fun Markdown(body: String) {
    val t = LocalTheme.current
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        body.split(Regex("\n\\s*\n")).map { it.trim('\n') }.filter { it.isNotBlank() }.forEach { block ->
            val lines = block.lines()
            when {
                block.startsWith("# ") ->
                    Text(inlineMd(block.removePrefix("# ")), style = serif(22, t.ink, FontWeight.SemiBold, 1.3f))
                block.startsWith("> ") ->
                    Row(Modifier.height(IntrinsicSize.Min)) {
                        Column(Modifier.width(2.dp).fillMaxHeight().background(t.accent)) {}
                        Text(
                            inlineMd(lines.joinToString("\n") { it.removePrefix("> ") }),
                            style = serif(18, t.muted, FontWeight.Normal, 1.6f).copy(fontStyle = FontStyle.Italic),
                            modifier = Modifier.padding(start = 12.dp)
                        )
                    }
                lines.all { it.startsWith("- ") } ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        lines.forEach { Text(inlineMd("•  " + it.removePrefix("- ")), style = serif(18, t.ink, FontWeight.Normal, 1.6f)) }
                    }
                else -> Text(inlineMd(block), style = serif(18, t.ink, FontWeight.Normal, 1.6f))
            }
        }
    }
}
