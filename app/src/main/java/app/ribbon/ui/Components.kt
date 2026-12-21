package app.ribbon.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The one signature element: a bookmark ribbon, notch half the width up from the bottom. */
@Composable
fun Ribbon(width: Dp, height: Dp, modifier: Modifier = Modifier) {
    val color = LocalTheme.current.accent
    Canvas(modifier.size(width, height)) {
        val w = size.width
        val h = size.height
        val p = Path().apply {
            moveTo(0f, 0f); lineTo(w, 0f); lineTo(w, h); lineTo(w / 2f, h - w / 2f); lineTo(0f, h); close()
        }
        drawPath(p, color)
    }
}

/** Large light page title shared by the top-level screens. */
@Composable
fun PageTitle(title: String, detail: String? = null, modifier: Modifier = Modifier) {
    val t = LocalTheme.current
    Row(modifier.fillMaxWidth().padding(top = 14.dp, bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = serif(44, t.ink, FontWeight.Light).copy(letterSpacing = (-1.4).sp), modifier = Modifier.alignByBaseline())
        if (detail != null) Text(detail, style = chrome(15, t.muted), modifier = Modifier.alignByBaseline())
    }
}

/** Ribbon with the wordmark, as on Lock. */
@Composable
fun Brand() {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Ribbon(20.dp, 64.dp)
        Text("Ribbon", style = serif(22, LocalTheme.current.muted, FontWeight.Light), modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
fun Hairline(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(LocalTheme.current.line))
}

@Composable
fun MoodDot(mood: Int) {
    val t = LocalTheme.current
    val fill = t.moods[(mood - 1).coerceIn(0, 4)]
    val edge = if (t.dark) fill else lerp(fill, t.ink, 0.45f)
    Box(Modifier.size(8.dp).clip(CircleShape).background(fill).border(1.dp, edge, CircleShape))
}

@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val t = LocalTheme.current
    Box(
        modifier.height(52.dp).clip(RoundedCornerShape(10.dp))
            .background(if (enabled) t.accent else t.accent.copy(alpha = 0.4f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Text(text, style = chrome(16, t.onAccent, FontWeight.SemiBold)) }
}

@Composable
fun LinkText(text: String, onClick: () -> Unit) {
    Text(text, style = chrome(15, LocalTheme.current.accent, FontWeight.SemiBold), modifier = Modifier.clickable(onClick = onClick))
}

@Composable
fun Field(
    value: String,
    onChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    onDone: (() -> Unit)? = null
) {
    val t = LocalTheme.current
    val shape = RoundedCornerShape(10.dp)
    BasicTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier.fillMaxWidth().height(52.dp).clip(shape).background(t.surface)
            .border(1.dp, t.line, shape).padding(horizontal = 16.dp),
        singleLine = true,
        textStyle = chrome(16, t.ink),
        cursorBrush = SolidColor(t.accent),
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
        decorationBox = { inner ->
            Box(Modifier.fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) Text(hint, style = chrome(16, t.muted))
                inner()
            }
        }
    )
}

@Composable
fun WriteButton(modifier: Modifier = Modifier, onClick: () -> Unit) {
    val t = LocalTheme.current
    Box(
        modifier.clip(RoundedCornerShape(20.dp)).background(t.accent).clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 15.dp)
    ) { Text("Write", style = chrome(16, t.onAccent, FontWeight.SemiBold)) }
}

private val TABS = listOf("Journal", "Calendar", "Memories", "Search")

/** Four text-only tabs; the active tab gets a 24x3 accent bar above a semibold ink label. */
@Composable
fun BottomNav(selected: Int, onSelect: (Int) -> Unit) {
    val t = LocalTheme.current
    Column {
        Hairline()
        Row(Modifier.fillMaxWidth().background(t.surface).navigationBarsPadding().padding(horizontal = 8.dp).padding(bottom = 8.dp)) {
            TABS.forEachIndexed { i, label ->
                val on = i == selected
                Column(
                    Modifier.weight(1f).clickable { onSelect(i) }.padding(top = 11.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        Modifier.width(24.dp).height(3.dp).clip(RoundedCornerShape(2.dp))
                            .background(if (on) t.accent else Color.Transparent)
                    )
                    Text(label, style = chrome(13, if (on) t.ink else t.muted, if (on) FontWeight.SemiBold else FontWeight.Normal))
                }
            }
        }
    }
}
