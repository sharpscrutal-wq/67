package ai.venice.rbxexec.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.venice.rbxexec.MainViewModel
import ai.venice.rbxexec.ui.components.EmptyState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ScriptsScreen(vm: MainViewModel) {
    if (vm.saved.isEmpty()) {
        EmptyState("belum ada script tersimpan", "bikin di Editor lalu tekan ikon centang")
        return
    }
    LazyColumn(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(vm.saved, key = { it.id }) { s ->
            Row(
                Modifier.fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(10.dp))
                    .clickable { vm.newTab(s.code, s.name) }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(s.name, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(s.at))
                                + "  " + s.code.length + " char",
                        fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { vm.execute(s.code) }) {
                    Icon(Icons.Default.PlayArrow, "run", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = { vm.deleteSaved(s.id) }) {
                    Icon(Icons.Default.Delete, "hapus", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
