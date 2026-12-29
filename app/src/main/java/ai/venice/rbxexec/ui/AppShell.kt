package ai.venice.rbxexec.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.venice.rbxexec.MainViewModel
import ai.venice.rbxexec.data.LogLevel
import ai.venice.rbxexec.data.Route
import ai.venice.rbxexec.ui.components.StatusPill
import ai.venice.rbxexec.ui.screens.*
import kotlinx.coroutines.launch

@Composable
fun AppShell(vm: MainViewModel) {
    val scope = rememberCoroutineScope()
    val drawer = rememberDrawerState(DrawerValue.Closed)

    ModalNavigationDrawer(
        drawerState = drawer,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.width(230.dp)
            ) {
                Spacer(Modifier.height(28.dp))
                Text("  RbxExec", fontSize = 17.sp, fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.SansSerif,
                    color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(4.dp))
                Text("  root executor", fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(20.dp))
                Route.entries.forEach { r ->
                    NavigationDrawerItem(
                        label = { Text(r.label, fontFamily = FontFamily.SansSerif) },
                        selected = vm.route == r,
                        onClick = { vm.route = r; scope.launch { drawer.close() } },
                        icon = {
                            Icon(
                                when (r) {
                                    Route.EDITOR -> Icons.Default.Edit
                                    Route.SCRIPTS -> Icons.Default.List
                                    Route.HUB -> Icons.Default.Star
                                    Route.CONSOLE -> Icons.Default.Info
                                    Route.SETTINGS -> Icons.Default.Settings
                                }, null
                            )
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                    )
                }
            }
        }
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { scope.launch { drawer.open() } }) {
                        Icon(Icons.Default.Menu, "menu")
                    }
                    Column(Modifier.weight(1f)) {
                        Text(vm.route.label, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.SansSerif)
                        StatusPill(
                            if (!vm.hasRoot) "no root" else if (vm.attached) "attached" else "ready",
                            when {
                                !vm.hasRoot -> 1
                                vm.attached -> 0
                                else -> 2
                            }
                        )
                    }
                    if (vm.attached) {
                        TextButton(onClick = { vm.detach() }) { Text("detach", fontSize = 12.sp) }
                    } else {
                        TextButton(onClick = { vm.attach() }, enabled = !vm.busy) {
                            Text("attach", fontSize = 12.sp)
                        }
                    }
                    Button(
                        onClick = { vm.execute(vm.active?.code.orEmpty()) },
                        enabled = !vm.busy,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) { Text("Run", fontFamily = FontFamily.SansSerif) }
                }
            },
            bottomBar = { if (vm.route == Route.EDITOR) ConsolePeek(vm) }
        ) { pad ->
            Box(Modifier.padding(pad).fillMaxSize()) {
                when (vm.route) {
                    Route.EDITOR -> EditorScreen(vm)
                    Route.SCRIPTS -> ScriptsScreen(vm)
                    Route.HUB -> HubScreen(vm)
                    Route.CONSOLE -> ConsoleScreen(vm)
                    Route.SETTINGS -> SettingsScreen(vm)
                }
            }
        }
    }
}

@Composable
private fun ConsolePeek(vm: MainViewModel) {
    val last = vm.log.takeLast(3)
    Column(
        Modifier.fillMaxWidth().background(Color(0xFF04060A))
            .navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("console", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f).clickable { vm.route = Route.CONSOLE })
            Text("${vm.log.size}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (last.isEmpty()) {
            Text("belum ada output", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            last.forEach {
                Text(
                    "[${it.level.tag}] ${it.text}",
                    fontSize = 10.sp, maxLines = 1,
                    color = when (it.level) {
                        LogLevel.ERROR -> MaterialTheme.colorScheme.error
                        LogLevel.WARN -> Color(0xFFE8C46A)
                        LogLevel.SCRIPT -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}
