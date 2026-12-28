package com.andydyer.medisc.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.andydyer.medisc.shared.RoundTotal
import com.andydyer.medisc.shared.Share
import com.andydyer.medisc.shared.Zone
import com.andydyer.medisc.shared.metersToFeet
import java.text.DateFormat
import java.util.Date

/** The colors have a high contrast, because the player reads the screen in the sun. */
object Colors {
    val page = Color(0xFFF7F8F4)
    val ink = Color(0xFF171B15)
    val dim = Color(0xFF5D6658)
    val green = Color(0xFF1F6B2E)
    val greenText = Color(0xFF1F5F3A)
    val yellow = Color(0xFFFFC94A)
    val yellowInk = Color(0xFF2F2300)
    val plain = Color(0xFFE1E6DC)
    val penalty = Color(0xFFF3D3CF)
    val penaltyInk = Color(0xFF6D1A12)
    val blue = Color(0xFF1D4F86)
    val sign = Color(0xFFFFE2AD)
    val signInk = Color(0xFF5A3600)
    val message = Color(0xFFFFE9C4)
    val belowPar = Color(0xFFCFE6CC)
    val abovePar = Color(0xFFF8E3DF)
    val farAbovePar = Color(0xFFF0C4BD)
}

@Composable
fun MeDiscTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Colors.green,
            background = Colors.page,
            onBackground = Colors.ink,
            surface = Colors.page,
            onSurface = Colors.ink,
        ),
    ) {
        Surface(color = Colors.page, contentColor = Colors.ink, modifier = Modifier.fillMaxSize(), content = content)
    }
}

enum class Look(val background: Color, val ink: Color) {
    PLAIN(Colors.plain, Colors.ink),
    PRIMARY(Colors.green, Color.White),
    BASKET(Colors.yellow, Colors.yellowInk),
    PENALTY(Colors.penalty, Colors.penaltyInk),
    SELECTED(Colors.blue, Color.White),
    TEXT(Color.Transparent, Colors.greenText),
    CARD(Color.White, Colors.ink),
}

@Composable
fun Tap(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    look: Look = Look.PLAIN,
    enabled: Boolean = true,
    height: Dp = 48.dp,
    size: TextUnit = 16.sp,
    description: String? = null,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = look.background,
            contentColor = look.ink,
            disabledContainerColor = look.background.copy(alpha = look.background.alpha * 0.4f),
            disabledContentColor = look.ink.copy(alpha = 0.4f),
        ),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = height)
            .then(if (description == null) Modifier else Modifier.semantics { contentDescription = description }),
    ) {
        Text(
            text,
            fontSize = size,
            lineHeight = size * 1.15f,
            textAlign = TextAlign.Center,
            fontWeight = if (look == Look.PLAIN) FontWeight.Medium else FontWeight.Bold,
        )
    }
}

@Composable
fun CardTap(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        shadowElevation = 1.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

@Composable
fun Panel(title: String?, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(18.dp), color = Color.White, shadowElevation = 1.dp, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (title != null) Text(title, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
fun Line(content: @Composable RowScope.() -> Unit) = Row(
    Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
    content = content,
)

@Composable
fun Fact(label: String, value: String) = Line {
    Text(label, Modifier.weight(1f))
    Text(value, fontWeight = FontWeight.Bold)
}

@Composable
fun Label(text: String) = Text(text, color = Colors.dim, fontSize = 13.sp)

@Composable
fun Small(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier, color = Colors.dim, fontSize = 14.sp, lineHeight = 19.sp)

@Composable
fun SignText(text: String, modifier: Modifier = Modifier) = Text(
    text,
    modifier.background(Colors.sign, RoundedCornerShape(9.dp)).padding(horizontal = 9.dp, vertical = 3.dp),
    color = Colors.signInk,
    fontSize = 13.sp,
    fontWeight = FontWeight.SemiBold,
)

/** A message with its buttons, on the first screen. */
@Composable
fun Message(text: String, buttons: @Composable RowScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(Colors.message, RoundedCornerShape(18.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(text)
        Line(buttons)
    }
}

@Composable
fun Page(title: String, onBack: (() -> Unit)?, action: @Composable RowScope.() -> Unit = {}, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Line {
            if (onBack != null) Tap("‹", onBack, size = 22.sp, description = "Back")
            Text(title, Modifier.weight(1f), fontSize = 26.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold)
            action()
        }
        content()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Sheet(onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberBottomSheetState(SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)),
        containerColor = Colors.page,
        contentColor = Colors.ink,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content,
        )
    }
}

@Composable
fun SheetTitle(text: String, action: @Composable RowScope.() -> Unit = {}) = Line {
    Text(text, Modifier.weight(1f), fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.Bold)
    action()
}

@Composable
fun NameSheet(title: String, old: String, onClose: () -> Unit, note: String? = null, button: String = "Save", onSave: (String) -> Unit) = Sheet(onClose) {
    var name by remember { mutableStateOf(old) }
    SheetTitle(title)
    OutlinedTextField(name, { name = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
    if (note != null) Small(note)
    Tap(button, { onSave(name); onClose() }, Modifier.fillMaxWidth(), Look.PRIMARY, enabled = name.isNotBlank(), height = 56.dp)
    Tap("Cancel", onClose, Modifier.fillMaxWidth(), Look.TEXT)
}

@Composable
fun Stepper(value: String, onMinus: () -> Unit, onPlus: () -> Unit, name: String, minusEnabled: Boolean = true) = Row(
    horizontalArrangement = Arrangement.spacedBy(4.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Tap("−", onMinus, enabled = minusEnabled, size = 24.sp, description = "Decrease $name")
    Text(value, Modifier.widthIn(min = 40.dp), textAlign = TextAlign.Center, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    Tap("+", onPlus, size = 24.sp, description = "Increase $name")
}

// The words of the screens.

fun feet(meters: Double?): String = if (meters == null) "–" else "${metersToFeet(meters)} ft"

fun overPar(value: Int): String = if (value > 0) "+$value" else if (value < 0) "−${-value}" else "0"

fun RoundTotal.overPar() = overPar(score - par)

fun Share.text(): String = if (of == 0) "–" else "$percent% ($count of $of)"

fun date(timeMs: Long): String = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(timeMs))

fun count(number: Int, one: String, more: String = one + "s") = "$number ${if (number == 1) one else more}"

val Zone?.label
    get() = when (this) {
        null -> "Not known"
        Zone.FAIRWAY -> "Fairway"
        Zone.OFF_FAIRWAY -> "Off fairway"
        Zone.CIRCLE_1 -> "Circle 1"
        Zone.CIRCLE_2 -> "Circle 2"
        Zone.OUT_OF_BOUNDS -> "Out of bounds"
        Zone.BASKET -> "In the basket"
    }
