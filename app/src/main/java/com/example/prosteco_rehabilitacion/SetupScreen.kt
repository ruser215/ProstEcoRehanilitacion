package com.example.prosteco_rehabilitacion

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

private val Durations = listOf(3, 5, 10, 15)

@Composable
fun SetupScreen(
    config: SessionConfig,
    totals: Totals,
    onConfigChange: (SessionConfig) -> Unit,
    onStart: () -> Unit,
) {
    val context = LocalContext.current
    var showPermissionHelp by remember { mutableStateOf(false) }
    val permissionRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) onStart() else showPermissionHelp = true
    }

    Row(
        Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Column(Modifier.weight(1f).fillMaxHeight()) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SectionTitle("Mano que quieres imitar")
                OptionRow {
                    Hand.entries.forEach { hand ->
                        Option(
                            title = hand.label.replaceFirstChar(Char::uppercase),
                            detail = "Se reflejará como ${hand.opposite.label}",
                            selected = config.realHand == hand,
                            onClick = { onConfigChange(config.copy(realHand = hand)) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                SectionTitle("Duración", Modifier.padding(top = 8.dp))
                OptionRow {
                    Durations.forEach { minutes ->
                        Option(
                            title = "$minutes min",
                            selected = config.minutes == minutes,
                            onClick = { onConfigChange(config.copy(minutes = minutes)) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                SectionTitle("Cámara", Modifier.padding(top = 8.dp))
                OptionRow {
                    Option(
                        title = "Trasera",
                        detail = "Móvil encima de la mano",
                        selected = !config.useFrontCamera,
                        onClick = { onConfigChange(config.copy(useFrontCamera = false)) },
                        modifier = Modifier.weight(1f),
                    )
                    Option(
                        title = "Frontal",
                        detail = "Móvil apoyado delante de ti",
                        selected = config.useFrontCamera,
                        onClick = { onConfigChange(config.copy(useFrontCamera = true)) },
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    "Sigue las pautas de tu profesional de rehabilitación. Para si notas dolor o mareo. " +
                        "La cámara no graba nada.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            Button(
                onClick = {
                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
                    if (granted == PackageManager.PERMISSION_GRANTED) onStart()
                    else permissionRequest.launch(Manifest.permission.CAMERA)
                },
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp).heightIn(min = 56.dp),
            ) { Text("Preparar sesión", style = MaterialTheme.typography.titleMedium) }
        }

        Column(
            Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SectionTitle("Ejercicio")
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Exercise.entries.forEach { exercise ->
                    Option(
                        title = exercise.title,
                        detail = exercise.description,
                        selected = config.exercise == exercise,
                        onClick = { onConfigChange(config.copy(exercise = exercise)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            if (totals.sessions > 0) {
                val sessions = if (totals.sessions == 1) "1 sesión" else "${totals.sessions} sesiones"
                Text(
                    "Llevas $sessions y ${totals.seconds / 60} min de práctica.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (showPermissionHelp) {
        AlertDialog(
            onDismissRequest = { showPermissionHelp = false },
            title = { Text("Hace falta la cámara") },
            text = { Text("Sin ella no se puede mostrar tu mano ni su reflejo. Puedes activarla en los ajustes de la app, en Permisos.") },
            confirmButton = {
                TextButton(onClick = {
                    showPermissionHelp = false
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                    )
                }) { Text("Abrir ajustes") }
            },
            dismissButton = { TextButton(onClick = { showPermissionHelp = false }) { Text("Ahora no") } },
        )
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier.semantics { heading() },
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
private fun OptionRow(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

@Composable
private fun Option(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    Surface(
        modifier.clip(shape).selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        shape = shape,
        color = if (selected) colors.primaryContainer else colors.surface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.primary else colors.outline),
    ) {
        Column(
            Modifier.heightIn(min = 52.dp).padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
    }
}
