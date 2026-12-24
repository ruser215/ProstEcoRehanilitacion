package com.example.prosteco_rehabilitacion

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.prosteco_rehabilitacion.ui.theme.ProstecoRehabilitacionTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { ProstecoRehabilitacionTheme { RehabApp() } }
    }
}

private enum class Screen { SETUP, SESSION, SUMMARY }

@Composable
private fun RehabApp() {
    val context = LocalContext.current
    val store = remember { SessionStore(context) }
    var config by remember { mutableStateOf(store.loadConfig()) }
    var screen by rememberSaveable { mutableStateOf(Screen.SETUP) }
    var lastElapsedMs by rememberSaveable { mutableLongStateOf(0L) }

    Surface(color = MaterialTheme.colorScheme.background) {
        when (screen) {
            Screen.SETUP -> SetupScreen(
                config = config,
                totals = remember { store.totals() },
                onConfigChange = { config = it; store.saveConfig(it) },
                onStart = { screen = Screen.SESSION },
            )
            Screen.SESSION -> SessionScreen(
                config = config,
                onFinish = { elapsedMs ->
                    // Salir sin haber empezado no cuenta como sesión.
                    if (elapsedMs > 0) {
                        store.addSession(elapsedMs)
                        lastElapsedMs = elapsedMs
                        screen = Screen.SUMMARY
                    } else {
                        screen = Screen.SETUP
                    }
                },
            )
            Screen.SUMMARY -> SummaryScreen(
                config = config,
                elapsedMs = lastElapsedMs,
                onRepeat = { screen = Screen.SESSION },
                onClose = { screen = Screen.SETUP },
            )
        }
    }
}
