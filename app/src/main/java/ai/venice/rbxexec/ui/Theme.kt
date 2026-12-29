package ai.venice.rbxexec.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp

@Composable
fun RbxExecTheme(accent: Long, content: @Composable () -> Unit) {
    val scheme = darkColorScheme(
        primary = Color(accent),
        onPrimary = Color(0xFF00120F),
        background = Color(0xFF07090C),
        surface = Color(0xFF0D1116),
        surfaceVariant = Color(0xFF161C23),
        onSurface = Color(0xFFE4E9EE),
        onSurfaceVariant = Color(0xFF8693A0),
        error = Color(0xFFFF6B6B),
        outline = Color(0xFF26303A)
    )
    MaterialTheme(
        colorScheme = scheme,
        typography = Typography(bodyMedium = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp)),
        content = content
    )
}
