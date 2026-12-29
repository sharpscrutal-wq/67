package ai.venice.rbxexec

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import ai.venice.rbxexec.ui.ExecScreen
import ai.venice.rbxexec.ui.RbxExecTheme

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        KeyStore.init(this)
        setContent { RbxExecTheme { ExecScreen(vm) } }
    }
}
