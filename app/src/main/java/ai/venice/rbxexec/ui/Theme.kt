package ai.venice.rbxexec.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp

private val Dark = darkColorScheme(
    primary = Color(0xFF22D3EE),
    onPrimary = Color(0xFF00201F),
    background = Color(0xFF080A0D),
    surface = Color(0xFF0E1216),
    surfaceVariant = Color(0xFF171D23),
    onSurface = Color(0xFFE4E9EE),
    onSurfaceVariant = Color(0xFF8A96A3),
    error = Color(0xFFFF6B6B)
)

private val Type = Typography(
    bodyMedium = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp)
)

@Composable
fun RbxExecTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = Dark, typography = Type, content = content)
