package ai.venice.rbxexec.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.venice.rbxexec.MainViewModel

@Composable
fun HubScreen(vm: MainViewModel) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = vm.prompt, onValueChange = { vm.prompt = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("minta script ke AI...") },
                minLines = 2
            )
            Spacer(Modifier.width(8.dp))
            Button(onClick = { vm.generate() }, enabled = !vm.busy,
                shape = RoundedCornerShape(10.dp)) { Text("AI") }
        }

        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("hub", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f))
            IconButton(onClick = { vm.refreshHub() }, enabled = !vm.busy) {
                Icon(Icons.Default.Refresh, "muat ulang", modifier = Modifier.size(16.dp))
            }
        }

        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(vm.hub) { h ->
                Row(
                    Modifier.fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(h.name, fontSize = 13.sp)
                        Text("${h.author} - ${h.desc}", fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { vm.installHub(h) }, enabled = !vm.busy) { Text("ambil") }
                }
            }
        }
    }
}
