package ai.venice.rbxexec.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.venice.rbxexec.MainViewModel
import ai.venice.rbxexec.data.LogLevel

@Composable
fun ConsoleScreen(vm: MainViewModel) {
    val clip = LocalClipboardManager.current
    val shown = vm.log.filter {
        it.level in vm.consoleFilter &&
            (vm.consoleSearch.isBlank() || it.text.contains(vm.consoleSearch, true))
    }
    val state = rememberLazyListState()
    LaunchedEffect(shown.size) { if (shown.isNotEmpty()) state.animateScrollToItem(shown.lastIndex) }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            LogLevel.entries.forEach { lv ->
                FilterChip(
                    selected = lv in vm.consoleFilter,
                    onClick = {
                        vm.consoleFilter = if (lv in vm.consoleFilter) vm.consoleFilter - lv
                        else vm.consoleFilter + lv
                    },
                    label = { Text(lv.tag, fontSize = 10.sp) },
                    modifier = Modifier.padding(end = 4.dp)
                )
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { clip.setText(AnnotatedString(vm.consoleText())) },
                modifier = Modifier.size(30.dp)) {
                Icon(Icons.Default.Delete, "copy", modifier = Modifier.size(15.dp))
            }
            IconButton(onClick = { vm.clearConsole() }, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Default.Delete, "hapus", modifier = Modifier.size(15.dp))
            }
        }
        OutlinedTextField(
            value = vm.consoleSearch, onValueChange = { vm.consoleSearch = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
            placeholder = { Text("cari", fontSize = 12.sp) }, singleLine = true
        )
        LazyColumn(Modifier.fillMaxSize().background(Color(0xFF04060A)).padding(10.dp), state = state) {
            itemsIndexed(shown) { i, e ->
                Row(Modifier.padding(vertical = 1.dp)) {
                    Text("${i + 1}", fontSize = 10.sp, fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.width(32.dp))
                    Text(e.text, fontSize = 11.sp, fontFamily = FontFamily.Monospace,
                        color = when (e.level) {
                            LogLevel.ERROR -> MaterialTheme.colorScheme.error
                            LogLevel.WARN -> Color(0xFFE8C46A)
                            LogLevel.SCRIPT -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        })
                }
            }
        }
    }
}
