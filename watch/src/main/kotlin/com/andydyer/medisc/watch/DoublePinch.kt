package com.andydyer.medisc.watch

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.wear.compose.material3.onehandedgesture.OneHandedGestureAction
import androidx.wear.compose.material3.onehandedgesture.oneHandedGesture
import androidx.wear.compose.material3.onehandedgesture.rememberOneHandedGestureConfiguration

/**
 * A double pinch is the same as a tap on Mark. If wrong pinches occur during play, delete this file
 * and its one use in HoleScreen.
 */
@Composable
fun Modifier.doublePinch(onMark: () -> Unit): Modifier = oneHandedGesture(
    gestureConfiguration = rememberOneHandedGestureConfiguration(OneHandedGestureAction.Primary),
    onGestureLabel = "Mark",
) { onMark() }
