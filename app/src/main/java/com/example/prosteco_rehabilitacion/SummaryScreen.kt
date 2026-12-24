package com.example.prosteco_rehabilitacion

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun SummaryScreen(config: SessionConfig, elapsedMs: Long, onRepeat: () -> Unit, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val reps = config.exercise.guidanceAt(elapsedMs)?.completedReps
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Sesión terminada", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(config.exercise.title, style = MaterialTheme.typography.titleMedium)
        Text(
            formatClock(elapsedMs) + " de práctica" + when (reps) {
                null -> ""
                1 -> " · 1 repetición"
                else -> " · $reps repeticiones"
            },
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            "Descansa la mano. Si has notado molestias, coméntalo con tu terapeuta.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onRepeat, modifier = Modifier.heightIn(min = 56.dp)) { Text("Repetir") }
            Button(onClick = onClose, modifier = Modifier.heightIn(min = 56.dp)) { Text("Volver al inicio") }
        }
    }
}
