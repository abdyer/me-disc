package com.andydyer.medisc.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.andydyer.medisc.R
import com.andydyer.medisc.shared.RoundTotal
import com.andydyer.medisc.shared.Share
import com.andydyer.medisc.shared.Zone
import com.andydyer.medisc.shared.metersToFeet
import java.text.DateFormat
import java.util.Date

/** The importance or the meaning of a button. */
enum class Look { PLAIN, PRIMARY, BASKET, PENALTY, TEXT }

@Composable
private fun Look.colors(): ButtonColors = when (this) {
    Look.PLAIN -> ButtonDefaults.filledTonalButtonColors()
    Look.PRIMARY -> ButtonDefaults.buttonColors()
    Look.BASKET -> ButtonDefaults.buttonColors(GolfColors.basket, GolfColors.onBasket)
    Look.PENALTY -> ButtonDefaults.buttonColors(MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
    Look.TEXT -> ButtonDefaults.textButtonColors()
}

/** A button with words. A button of [LARGE] or more is for use during play. */
@Composable
fun Tap(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    look: Look = Look.PLAIN,
    enabled: Boolean = true,
    height: Dp = 48.dp,
    @DrawableRes icon: Int? = null,
    @DrawableRes iconAfter: Int? = null,
    description: String? = null,
) {
    val large = height >= LARGE
    val content: @Composable RowScope.() -> Unit = {
        if (icon != null) {
            Icon(painterResource(icon), null, Modifier.size(ButtonDefaults.IconSize))
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        }
        Text(text, style = if (large) MaterialTheme.typography.titleLarge else MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
        if (iconAfter != null) Icon(painterResource(iconAfter), null)
    }
    val size = modifier.heightIn(min = height)
        .then(if (description == null) Modifier else Modifier.semantics { contentDescription = description })
    val shape = if (large) MaterialTheme.shapes.extraLarge else ButtonDefaults.shape
    val padding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
    if (look == Look.TEXT) {
        TextButton(onClick, size, enabled, contentPadding = padding, content = content)
    } else {
        Button(onClick, size, enabled, shape, look.colors(), contentPadding = padding, content = content)
    }
}

val LARGE = 60.dp

@Composable
fun IconTap(@DrawableRes icon: Int, description: String, onClick: () -> Unit, enabled: Boolean = true) =
    FilledTonalIconButton(onClick, Modifier.size(48.dp), enabled) { Icon(painterResource(icon), description) }

/** A choice between two to four options. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> Choice(options: List<T>, selected: T?, label: (T) -> String, modifier: Modifier = Modifier, onSelect: (T) -> Unit) =
    SingleChoiceSegmentedButtonRow(modifier) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == selected,
                onClick = { onSelect(option) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                modifier = Modifier.heightIn(min = 48.dp),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.tertiary,
                    activeContentColor = MaterialTheme.colorScheme.onTertiary,
                    inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                ),
                contentPadding = PaddingValues(horizontal = 6.dp),
                icon = {},
            ) { Text(label(option), style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center) }
        }
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Chips(content: @Composable () -> Unit) = FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { content() }

/** One option of a choice with many options. */
@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit) = FilterChip(
    selected = selected,
    onClick = onClick,
    label = { Text(text) },
    colors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.tertiary,
        selectedLabelColor = MaterialTheme.colorScheme.onTertiary,
    ),
)

/** One item of a list, which opens a different page or sheet. */
@Composable
fun ItemCard(
    title: String,
    note: String?,
    onClick: () -> Unit,
    leading: @Composable (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = { Icon(painterResource(R.drawable.ic_next), null) },
) = ElevatedCard(onClick, Modifier.fillMaxWidth()) {
    ListItem(
        supportingContent = note?.let { { Text(it) } },
        leadingContent = leading,
        trailingContent = trailing,
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    ) { Text(title, fontWeight = FontWeight.Bold) }
}

@Composable
fun Panel(title: String?, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) =
    ElevatedCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (title != null) Text(title, style = MaterialTheme.typography.titleMedium)
            content()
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
fun Label(text: String) =
    Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.titleSmall)

@Composable
fun Small(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)

@Composable
fun SignText(text: String, modifier: Modifier = Modifier) =
    Surface(modifier, MaterialTheme.shapes.small, golfColors.sign, golfColors.onSign) {
        Text(text, Modifier.padding(horizontal = 10.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
    }

/** A message with its buttons, on the first screen. */
@Composable
fun Message(text: String, buttons: @Composable RowScope.() -> Unit) =
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(golfColors.sign, golfColors.onSign)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text)
            Line(buttons)
        }
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Page(title: String, onBack: (() -> Unit)?, action: @Composable RowScope.() -> Unit = {}, content: @Composable ColumnScope.() -> Unit) =
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    if (onBack != null) IconButton(onBack) { Icon(painterResource(R.drawable.ic_back), "Back") }
                },
                actions = action,
            )
        },
    ) { insets ->
        Column(
            Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Sheet(onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberBottomSheetState(SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)),
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

@Composable
fun SheetTitle(text: String, action: @Composable RowScope.() -> Unit = {}) = Line {
    Text(text, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
    action()
}

/** A question about the data, or a short answer. [confirm] is null if there is only one button. */
@Composable
fun AskDialog(
    title: String, text: String, close: String, onClose: () -> Unit,
    confirm: String? = null, deletes: Boolean = false, onConfirm: () -> Unit = {},
) = AlertDialog(
    onDismissRequest = onClose,
    title = { Text(title) },
    text = { Text(text) },
    confirmButton = {
        if (confirm == null) Tap(close, onClose, look = Look.TEXT)
        else Tap(confirm, onConfirm, look = if (deletes) Look.PENALTY else Look.PRIMARY)
    },
    dismissButton = if (confirm == null) null else ({ Tap(close, onClose, look = Look.TEXT) }),
)

@Composable
fun NameSheet(title: String, old: String, onClose: () -> Unit, note: String? = null, button: String = "Save", onSave: (String) -> Unit) = Sheet(onClose) {
    var name by remember { mutableStateOf(old) }
    SheetTitle(title)
    OutlinedTextField(
        name, { name = it }, Modifier.fillMaxWidth(), singleLine = true,
        label = { Text("Name") }, supportingText = note?.let { { Text(it) } },
    )
    Tap(button, { onSave(name); onClose() }, Modifier.fillMaxWidth(), Look.PRIMARY, enabled = name.isNotBlank(), height = 56.dp)
    Tap("Cancel", onClose, Modifier.fillMaxWidth(), Look.TEXT)
}

@Composable
fun Stepper(value: String, onMinus: () -> Unit, onPlus: () -> Unit, name: String, minusEnabled: Boolean = true) = Row(
    horizontalArrangement = Arrangement.spacedBy(4.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    IconTap(R.drawable.ic_remove, "Decrease $name", onMinus, minusEnabled)
    Text(value, Modifier.widthIn(min = 40.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge)
    IconTap(R.drawable.ic_add, "Increase $name", onPlus)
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
