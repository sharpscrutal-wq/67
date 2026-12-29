package ai.venice.rbxexec.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.venice.rbxexec.MainViewModel

@Composable
fun ExecScreen(vm: MainViewModel) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val log by vm.log.collectAsState()
    val root by vm.hasRoot.collectAsState()

    LaunchedEffect(Unit) { vm.refreshRoot() }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("RbxExec", fontSize = 18.sp, fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.SansSerif,
                    color = MaterialTheme.colorScheme.onSurface)
                AssistChip(
                    onClick = { vm.refreshRoot() },
                    label = { Text(if (root) "root OK" else "root belum") },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = if (root) Color(0xFF10312B) else Color(0xFF3A1414)
                    )
                )
            }
            Button(
                onClick = { vm.execute() },
                enabled = !vm.busy,
                shape = RoundedCornerShape(10.dp)
            ) { Text("Execute", fontFamily = FontFamily.SansSerif) }
        }

        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            when (tab) {
                0 -> BasicTextField(
                    value = vm.script,
                    onValueChange = { vm.script = it },
                    modifier = Modifier.fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    textStyle = TextStyle(
                        fontFamily = FontFamily.Monospace, fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
                1 -> Column {
                    OutlinedTextField(
                        value = vm.prompt,
                        onValueChange = { vm.prompt = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("auto farm kayu + GUI toggle") },
                        minLines = 3
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = { vm.generate() }, enabled = !vm.busy) {
                        Text(if (vm.busy) "mikir..." else "Generate")
                    }
                }
                else -> Column {
                    OutlinedTextField(
                        value = vm.key,
                        onValueChange = { vm.key = it; ai.venice.rbxexec.KeyStore.apiKey = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Venice API key") },
                        singleLine = true
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = { vm.checkKey() }, enabled = !vm.busy) { Text("Tes key") }
                }
            }
        }

        LogPanel(log, Modifier.fillMaxWidth().height(150.dp))
        NavigationBar {
            NavigationBarItem(tab == 0, { tab = 0 }, icon = {}, label = { Text("Script") })
            NavigationBarItem(tab == 1, { tab = 1 }, icon = {}, label = { Text("AI") })
            NavigationBarItem(tab == 2, { tab = 2 }, icon = {}, label = { Text("Set") })
        }
    }
}
