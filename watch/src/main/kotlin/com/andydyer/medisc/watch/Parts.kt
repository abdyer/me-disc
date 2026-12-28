package com.andydyer.medisc.watch

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.Text

object Colors {
    val mark = Color(0xFFC0F0A0)
    val markOff = Color(0xFF6E8C5C)
    val markInk = Color(0xFF10240A)
    val basket = Color(0xFFFFC94A)
    val basketInk = Color(0xFF2F2300)
    val plain = Color(0xFF30363B)
    val penalty = Color(0xFF7A2A20)
    val selected = Color(0xFF1D5C99)
    val fairway = Color(0xFF255C3A)
    val off = Color(0xFF5A4A2A)
    val dim = Color(0xFFB5BCC2)
    val sign = Color(0xFFFFB74D)
}

/** A place on the round screen. All values are a part of the width of the screen. */
class Dial(val side: Dp, private val scope: BoxScope) {
    @Composable
    fun Say(text: String, top: Float, size: TextUnit, color: Color = Color.White, weight: FontWeight? = null, lines: Int = 1, width: Float = 0.84f) =
        with(scope) {
            Text(
                text,
                Modifier.align(Alignment.TopCenter).absoluteOffset(y = side * top).fillMaxWidth(width),
                color = color, fontSize = size, lineHeight = size * 1.1f, fontWeight = weight,
                textAlign = TextAlign.Center, maxLines = lines, overflow = TextOverflow.Ellipsis,
            )
        }

    @Composable
    fun Tap(
        text: String, left: Float, top: Float, width: Float, height: Dp, onClick: () -> Unit,
        color: Color = Colors.plain, ink: Color = Color.White, size: TextUnit = 15.sp,
        shape: Shape = RoundedCornerShape(24.dp), enabled: Boolean = true, modifier: Modifier = Modifier, lift: Dp = 0.dp,
    ) = with(scope) {
        Box(
            modifier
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
                text, Modifier.padding(bottom = lift), color = if (enabled) ink else ink.copy(alpha = 0.5f), fontSize = size,
                lineHeight = size * 1.1f, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2,
            )
        }
    }
}

@Composable
fun DialScreen(modifier: Modifier = Modifier, content: @Composable Dial.() -> Unit) {
    BoxWithConstraints(modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        val side = minOf(maxWidth, maxHeight)
        Box(Modifier.size(side)) { Dial(side, this).content() }
    }
}

/** One line of a list. */
@Composable
fun ListTap(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = Colors.plain, ink: Color = Color.White, enabled: Boolean = true) {
    Box(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(if (enabled) color else color.copy(alpha = 0.4f))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text, color = if (enabled) ink else ink.copy(alpha = 0.5f), fontSize = 15.sp, lineHeight = 17.sp,
            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2,
        )
    }
}
