package ai.venice.rbxexec.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LogPanel(log: List<Pair<Boolean, String>>, mod: Modifier) {
    val list = rememberLazyListState()
    LaunchedEffect(log.size) { if (log.isNotEmpty()) list.animateScrollToItem(log.size - 1) }

    LazyColumn(mod.background(Color(0xFF05070A)).padding(10.dp), state = list) {
        itemsIndexed(log) { _, (err, line) ->
            Text(line, fontFamily = FontFamily.Monospace, fontSize = 11.sp,
                color = if (err) Color(0xFFFF6B6B) else Color(0xFF8A96A3))
        }
    }
}
