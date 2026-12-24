package com.example.prosteco_rehabilitacion

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

private val Scrim = Color(0xB3000000)

@Composable
fun SessionScreen(config: SessionConfig, onFinish: (elapsedMs: Long) -> Unit) {
    val camera = rememberCameraState(config.useFrontCamera)
    val totalMs = config.minutes * 60_000L
    var elapsedMs by rememberSaveable { mutableLongStateOf(0L) }
    var running by rememberSaveable { mutableStateOf(false) }
    val finish by rememberUpdatedState(onFinish)

    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var last = withFrameMillis { it }
        while (elapsedMs < totalMs) {
            withFrameMillis { now ->
                elapsedMs = (elapsedMs + now - last).coerceAtMost(totalMs)
                last = now
            }
        }
        finish(totalMs)
    }
    // Si entra una llamada o se cambia de app, el tiempo no debe seguir corriendo.
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { running = false }
    // El primer "atrás" pausa; el segundo termina. Así un toque accidental no corta la sesión.
    BackHandler { if (running) running = false else finish(elapsedMs) }
    ImmersiveScreenOn()

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Row(Modifier.fillMaxSize()) {
            Hand.entries.forEach { side ->
                val isReal = side == config.realHand
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    CameraPanel(camera, mirrored = !isReal, modifier = Modifier.fillMaxSize())
                }
                if (side == Hand.LEFT) Spacer(Modifier.width(2.dp).fillMaxHeight().background(Color.White))
            }
        }

        CameraMessage(camera, Modifier.align(Alignment.Center))

        Box(Modifier.fillMaxSize().safeDrawingPadding().padding(12.dp)) {
            Hand.entries.forEach { side ->
                Text(
                    if (side == config.realHand) "Mano real" else "Reflejo",
                    Modifier
                        .align(if (side == Hand.LEFT) Alignment.TopStart else Alignment.TopEnd)
                        .background(Scrim, RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            SessionControls(
                exercise = config.exercise,
                elapsedMs = { elapsedMs },
                totalMs = totalMs,
                running = running,
                cameraReady = remember { derivedStateOf { camera.value is CameraState.Frame } },
                onToggle = { running = !running },
                onFinish = { finish(elapsedMs) },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Composable
private fun CameraMessage(camera: State<CameraState>, modifier: Modifier = Modifier) {
    val message by remember {
        derivedStateOf {
            when (camera.value) {
                CameraState.Starting -> "Abriendo la cámara…"
                CameraState.Failed -> "No se pudo abrir la cámara. Cierra otras apps que la usen y vuelve a entrar."
                is CameraState.Frame -> null
            }
        }
    }
    message?.let {
        Text(
            it,
            modifier.background(Color.Black).padding(20.dp),
            color = Color.White,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

@Composable
private fun SessionControls(
    exercise: Exercise,
    elapsedMs: () -> Long,
    totalMs: Long,
    running: Boolean,
    cameraReady: State<Boolean>,
    onToggle: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val elapsed = elapsedMs()
    val guidance = exercise.guidanceAt(elapsed)
    Row(
        modifier.fillMaxWidth().background(Scrim, RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.width(110.dp)) {
            Text(
                formatClock(totalMs - elapsed + 999),
                color = Color.White,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
            )
            if (guidance != null) {
                Text("${guidance.completedReps} rep.", color = Color.White, style = MaterialTheme.typography.bodyMedium)
            }
        }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                when {
                    !running && elapsed == 0L -> "Coloca la mano en su lado"
                    !running -> "En pausa"
                    guidance != null -> guidance.cue
                    else -> exercise.title
                },
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            if (running && guidance != null) {
                LinearProgressIndicator(
                    progress = { guidance.phaseProgress },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.3f),
                    drawStopIndicator = {},
                )
            } else {
                Text(
                    if (running) "Mueve despacio y mira el reflejo" else exercise.description,
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
            }
        }
        if (!running) {
            OutlinedButton(
                onClick = onFinish,
                modifier = Modifier.heightIn(min = 56.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
            ) { Text(if (elapsed == 0L) "Volver" else "Terminar") }
        }
        Button(onClick = onToggle, enabled = running || cameraReady.value, modifier = Modifier.heightIn(min = 56.dp)) {
            Text(if (running) "Pausar" else if (elapsed == 0L) "Empezar" else "Seguir")
        }
    }
}

/** Oculta las barras del sistema y evita que la pantalla se apague durante la sesión. */
@Composable
private fun ImmersiveScreenOn() {
    val view = LocalView.current
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window, view) {
        val bars = WindowCompat.getInsetsController(window, view)
        bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        bars.hide(WindowInsetsCompat.Type.systemBars())
        view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = false
            bars.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}
