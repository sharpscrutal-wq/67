package ai.venice.rbxexec.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.venice.rbxexec.MainViewModel
import ai.venice.rbxexec.data.Route
import ai.venice.rbxexec.ui.LUAU_API
import ai.venice.rbxexec.ui.LuauHighlight

private const val TEMPLATE = """-- script baru
local function main()
    print("halo dari rbxexec")
end
task.spawn(main)
"""

private val WORD = Regex("[A-Za-z_][A-Za-z0-9_.:]*$")

@Composable
fun EditorScreen(vm: MainViewModel) {
    var field by remember(vm.activeId) {
        mutableStateOf(TextFieldValue(vm.active?.code.orEmpty()))
    }
    val scroll = rememberScrollState()
    val accent = MaterialTheme.colorScheme.primary

    val text = field.text
    val lines = text.count { it == '\n' } + 1
    val gutterWidth = (lines.toString().length * 8 + 14).dp

    val prefix = remember(field.selection, text) {
        WORD.find(text.take(field.selection.start))?.value
    }
    val suggestions = remember(prefix) {
        if (prefix.isNullOrEmpty()) emptyList()
        else LUAU_API.filter { it.startsWith(prefix, true) && it != prefix }.take(8)
    }

    fun accept(word: String) {
        val p = prefix ?: return
        val start = field.selection.start - p.length
        val next = text.replaceRange(start, field.selection.start, word)
        field = TextFieldValue(next, TextRange(start + word.length))
        vm.updateActive(next)
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                .background(MaterialTheme.colorScheme.surface)
        ) {
            vm.tabs.forEach { t ->
                val sel = t.id == vm.activeId
                Row(
                    Modifier.clickable { vm.activeId = t.id }
                        .background(
                            if (sel) MaterialTheme.colorScheme.surfaceVariant
                            else MaterialTheme.colorScheme.surface
                        )
                        .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        t.name, fontSize = 12.sp, maxLines = 1,
                        color = if (sel) accent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(onClick = { vm.closeTab(t.id) }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Close, "tutup", modifier = Modifier.size(13.dp))
                    }
                }
            }
            IconButton(onClick = { vm.newTab() }, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Default.Add, "tab baru", modifier = Modifier.size(17.dp))
            }
        }

        Row(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            IconButton(onClick = { vm.saveActive() }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.Check, "simpan", modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = {
                vm.newTab(TEMPLATE)
            }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.Create, "template", modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = {
                vm.updateActive("")
                field = TextFieldValue("")
            }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.Clear, "kosongkan", modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = { vm.route = Route.HUB }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.Star, "hub", modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.weight(1f))
            Text(
                "${text.length} char", fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 8.dp, top = 10.dp)
            )
        }

        if (suggestions.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                suggestions.forEach { s ->
                    SuggestionChip(
                        onClick = { accept(s) },
                        label = { Text(s, fontSize = 11.sp, fontFamily = FontFamily.Monospace) }
                    )
                }
            }
        }

        Row(
            Modifier.fillMaxSize().verticalScroll(scroll)
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(topEnd = 12.dp))
                .padding(vertical = 8.dp)
        ) {
            Column(
                Modifier.width(gutterWidth).padding(end = 6.dp),
                horizontalAlignment = Alignment.End
            ) {
                repeat(lines) {
                    Text(
                        "${it + 1}",
                        fontSize = (vm.fontSize - 2).sp,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            BasicTextField(
                value = field,
                onValueChange = { field = it; vm.updateActive(it.text) },
                modifier = Modifier.weight(1f).padding(end = 10.dp),
                textStyle = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = vm.fontSize.sp,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(accent),
                visualTransformation = LuauHighlight(accent)
            )
        }
    }
}
