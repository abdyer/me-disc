package com.andydyer.medisc.watch

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonColors
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.ButtonGroup
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TimeText
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight

/** The meaning of a button. */
enum class Look { PLAIN, PRIMARY, BASKET, PENALTY, SELECTED }

@Composable
private fun Look.colors(): ButtonColors = with(MaterialTheme.colorScheme) {
    when (this@colors) {
        Look.PLAIN -> ButtonDefaults.filledTonalButtonColors()
        Look.PRIMARY -> ButtonDefaults.buttonColors()
        Look.BASKET -> ButtonDefaults.buttonColors(containerColor = tertiary, contentColor = onTertiary)
        Look.PENALTY -> ButtonDefaults.buttonColors(containerColor = errorContainer, contentColor = onErrorContainer)
        Look.SELECTED -> ButtonDefaults.buttonColors(containerColor = secondaryContainer, contentColor = onSecondaryContainer)
    }
}

/** A place on the round screen. All values are a part of the width of the screen. */
class Dial(val side: Dp, private val scope: BoxScope) {
    @Composable
    fun Say(
        text: String, top: Float, style: TextStyle, color: Color = MaterialTheme.colorScheme.onSurface,
        lines: Int = 1, width: Float = 0.84f,
    ) = with(scope) {
        Text(
            text,
            Modifier.align(Alignment.TopCenter).absoluteOffset(y = side * top).fillMaxWidth(width),
            color = color, style = style, textAlign = TextAlign.Center, maxLines = lines, overflow = TextOverflow.Ellipsis,
        )
    }

    /** A standard button at its place. */
    @Composable
    fun Press(
        text: String, left: Float, top: Float, width: Float, height: Dp, onClick: () -> Unit,
        look: Look = Look.PLAIN, style: TextStyle = MaterialTheme.typography.labelMedium, enabled: Boolean = true,
    ) = with(scope) {
        Button(
            onClick,
            Modifier.align(Alignment.TopStart).absoluteOffset(x = side * left, y = side * top).size(side * width, height),
            enabled = enabled,
            colors = look.colors(),
            contentPadding = PaddingValues(horizontal = 6.dp),
        ) { ButtonText(text, style) }
    }

    /** An area of the hole screen. No standard button has the shape of these areas. */
    @Composable
    fun Area(
        text: String, left: Float, top: Float, width: Float, height: Dp, onClick: () -> Unit, shape: Shape,
        color: Color = MaterialTheme.colorScheme.surfaceContainer, ink: Color = MaterialTheme.colorScheme.onSurface,
        style: TextStyle = MaterialTheme.typography.labelMedium, enabled: Boolean = true, lift: Dp = 0.dp,
    ) = with(scope) {
        Box(
            Modifier
                .align(Alignment.TopStart)
                .absoluteOffset(x = side * left, y = side * top)
                .size(side * width, height)
                .clip(shape)
                .background(if (enabled) color else color.copy(alpha = 0.4f))
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text, Modifier.padding(bottom = lift), color = if (enabled) ink else ink.copy(alpha = 0.5f),
                style = style, textAlign = TextAlign.Center, maxLines = 2,
            )
        }
    }
}

@Composable
private fun ButtonText(text: String, style: TextStyle = MaterialTheme.typography.labelMedium) =
    Text(text, Modifier.fillMaxWidth(), style = style, textAlign = TextAlign.Center, maxLines = 2)

@Composable
fun DialScreen(modifier: Modifier = Modifier, content: @Composable Dial.() -> Unit) {
    BoxWithConstraints(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
        val side = minOf(maxWidth, maxHeight)
        Box(Modifier.size(side)) { Dial(side, this).content() }
    }
}

/** The standard list of Wear OS, with the time at the top. The crown scrolls it. */
@Composable
fun WatchList(title: String, onBack: () -> Unit, content: TransformingLazyColumnScope.() -> Unit) {
    val state = rememberTransformingLazyColumnState()
    ScreenScaffold(state, timeText = { TimeText() }) { padding ->
        TransformingLazyColumn(Modifier.fillMaxSize(), state = state, contentPadding = padding) {
            item {
                val spec = rememberTransformationSpec()
                ListHeader(Modifier.fillMaxWidth().transformedHeight(this, spec), transformation = SurfaceTransformation(spec)) {
                    Text(title, textAlign = TextAlign.Center)
                }
            }
            content()
            item { ListTap("Back", onBack) }
        }
    }
}

/** One button of a list. */
@Composable
fun TransformingLazyColumnItemScope.ListTap(text: String, onClick: () -> Unit, look: Look = Look.PLAIN, enabled: Boolean = true) {
    val spec = rememberTransformationSpec()
    Button(
        onClick,
        Modifier.fillMaxWidth().transformedHeight(this, spec),
        transformation = SurfaceTransformation(spec),
        enabled = enabled,
        colors = look.colors(),
    ) { ButtonText(text) }
}

/** Two buttons of a list, next to each other. */
@Composable
fun TwoTaps(first: String, onFirst: () -> Unit, firstEnabled: Boolean, second: String, onSecond: () -> Unit, secondEnabled: Boolean) =
    ButtonGroup(Modifier.fillMaxWidth()) {
        Button(onFirst, Modifier.weight(1f).height(52.dp), enabled = firstEnabled, colors = Look.PLAIN.colors()) { ButtonText(first) }
        Button(onSecond, Modifier.weight(1f).height(52.dp), enabled = secondEnabled, colors = Look.PLAIN.colors()) { ButtonText(second) }
    }
