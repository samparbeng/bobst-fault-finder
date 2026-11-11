package com.kojo.bobstfaults.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Navy = Color(0xFF0F2A47)
val StopRed = Color(0xFFC62828)
val MechAmber = Color(0xFFE67E00)
val TechBlue = Color(0xFF1565C0)
val Paper = Color(0xFFF4F6F9)

fun kindColor(kind: String): Color = when (kind) {
    "stop" -> StopRed
    "mechanical" -> MechAmber
    else -> TechBlue
}

fun kindLabel(kind: String): String = when (kind) {
    "stop" -> "Production stop"
    "mechanical" -> "Mechanical element not in position"
    else -> "Technical trouble"
}

@Composable
fun BobstTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Navy,
            onPrimary = Color.White,
            secondary = TechBlue,
            background = Paper,
            surface = Color.White,
            surfaceVariant = Color(0xFFE8ECF2),
        ),
        content = content,
    )
}
