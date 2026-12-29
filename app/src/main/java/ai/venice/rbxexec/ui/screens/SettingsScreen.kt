package ai.venice.rbxexec.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.venice.rbxexec.MainViewModel

private val ACCENTS = listOf(0xFF22D3EE, 0xFF4ADE80, 0xFFF472B6, 0xFFE8C46A, 0xFFA78BFA)
private val MODELS = listOf("venice-uncensored", "qwen3-235b", "deepseek-v3.1")

@Composable
fun SettingsScreen(vm: MainViewModel) {
    Column(
        Modifier.fillMaxSize().padding(14.dp).verticalScroll(rememberScrollState())
    ) {
        Section("AI")
        OutlinedTextField(
            value = vm.apiKey,
            onValueChange = { vm.setKey(it) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Venice API key") },
            singleLine = true
        )
        Spacer(Modifier.height(8.dp))
        Button(onClick = { vm.checkKey() }, enabled = !vm.busy) { Text("Tes key") }
        Spacer(Modifier.height(14.dp))
        Text("model", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        MODELS.forEach { m ->
            Row(
                Modifier.fillMaxWidth().clickable { vm.setModel(m) }.padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(m == vm.model, { vm.setModel(m) })
                Text(m, fontSize = 12.sp)
            }
        }

        Spacer(Modifier.height(18.dp))
        Section("Editor")
        Text(
            "ukuran font ${vm.fontSize.toInt()} sp", fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(
            value = vm.fontSize, onValueChange = { vm.setFont(it) },
            valueRange = 10f..22f, steps = 11
        )

        Spacer(Modifier.height(10.dp))
        Section("Aksen")
        Row {
            ACCENTS.forEach { c ->
                Box(
                    Modifier.padding(4.dp).size(30.dp)
                        .background(Color(c), CircleShape)
                        .clickable { vm.setAccent(c) }
                )
            }
        }

        Spacer(Modifier.height(18.dp))
        Section("Root")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(vm.autoAttach, { vm.setAutoAttach(it) })
            Spacer(Modifier.width(10.dp))
            Text("auto attach saat run", fontSize = 12.sp)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "status: ${if (vm.hasRoot) "root ok" else "belum root"}",
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(30.dp))
    }
}

@Composable
private fun Section(t: String) {
    Text(
        t, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}
