package ai.venice.rbxexec.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

private const val KEYWORDS =
    "local|function|end|if|then|else|elseif|for|while|do|return|break|in|" +
        "repeat|until|and|or|not|export|type|continue|self"

private val TOKEN = Regex(
    "--[^\n]*" +
        "|\"([^\"\\\\\n]|\\\\.)*\"" +
        "|'([^'\\\\\n]|\\\\.)*'" +
        "|\\[\\[[\\s\\S]*?\\]\\]" +
        "|\\b\\d+(\\.\\d+)?\\b" +
        "|\\b($KEYWORDS)\\b" +
        "|\\b(true|false|nil)\\b"
)

private val COMMENT = Color(0xFF5A6673)
private val STRING = Color(0xFF9CD67A)
private val NUMBER = Color(0xFFF0B27A)
private val KEYWORD = Color(0xFFC792EA)

fun highlightLuau(src: String, accent: Color): AnnotatedString {
    val out = buildAnnotatedString {
        var last = 0
        for (m in TOKEN.findAll(src)) {
            if (m.range.first > last) append(src.substring(last, m.range.first))
            val t = m.value
            val style = when {
                t.startsWith("--") -> SpanStyle(color = COMMENT)
                t.startsWith("\"") || t.startsWith("'") || t.startsWith("[[") -> SpanStyle(color = STRING)
                t[0].isDigit() -> SpanStyle(color = NUMBER)
                t == "true" || t == "false" || t == "nil" -> SpanStyle(color = NUMBER)
                else -> SpanStyle(color = accent, fontWeight = FontWeight.Medium)
            }
            pushStyle(style)
            append(t)
            popStyle()
            last = m.range.last + 1
        }
        if (last < src.length) append(src.substring(last))
    }
    return out
}

class LuauHighlight(private val accent: Color) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val code = text.text
        val styled = highlightLuau(code, accent)
        return TransformedText(styled, OffsetMapping.Identity)
    }
}
