package com.example.prosteco_rehabilitacion

/** Un paso de un ejercicio: lo que hay que hacer y durante cuánto tiempo. */
data class Phase(val cue: String, val seconds: Int)

/** Los ejercicios sin fases son de movimiento libre: no marcan ritmo ni cuentan repeticiones. */
enum class Exercise(val title: String, val description: String, val phases: List<Phase>) {
    OPEN_CLOSE(
        "Abrir y cerrar la mano",
        "Cierra el puño sin apretar y vuelve a estirar los dedos.",
        listOf(Phase("Cierra la mano", 3), Phase("Mantén", 1), Phase("Abre la mano", 3), Phase("Descansa", 2)),
    ),
    SPREAD(
        "Separar los dedos",
        "Con la mano plana, separa los dedos y vuelve a juntarlos.",
        listOf(Phase("Separa los dedos", 3), Phase("Mantén", 1), Phase("Junta los dedos", 3), Phase("Descansa", 2)),
    ),
    THUMB(
        "Pulgar a cada dedo",
        "Toca con el pulgar la punta de cada dedo, uno por uno.",
        listOf(
            Phase("Pulgar con índice", 2), Phase("Pulgar con corazón", 2),
            Phase("Pulgar con anular", 2), Phase("Pulgar con meñique", 2), Phase("Abre y descansa", 2),
        ),
    ),
    WRIST(
        "Subir y bajar la muñeca",
        "Apoya el antebrazo y mueve solo la mano.",
        listOf(Phase("Sube la mano", 3), Phase("Mantén", 1), Phase("Baja la mano", 3), Phase("Descansa", 2)),
    ),
    ROTATION(
        "Girar la palma",
        "Con el codo quieto, gira la palma hacia arriba y hacia abajo.",
        listOf(Phase("Palma hacia arriba", 3), Phase("Mantén", 1), Phase("Palma hacia abajo", 3), Phase("Descansa", 2)),
    ),
    FREE("Movimiento libre", "Sin ritmo marcado, para lo que te indique tu terapeuta.", emptyList()),
}

data class Guidance(val cue: String, val phaseProgress: Float, val completedReps: Int)

/** Qué indicar al paciente en un instante de la sesión. Devuelve null en movimiento libre. */
fun Exercise.guidanceAt(elapsedMs: Long): Guidance? {
    if (phases.isEmpty()) return null
    val cycleMs = phases.sumOf { it.seconds } * 1000L
    var remaining = elapsedMs % cycleMs
    for (phase in phases) {
        val phaseMs = phase.seconds * 1000L
        if (remaining < phaseMs) {
            return Guidance(phase.cue, remaining.toFloat() / phaseMs, (elapsedMs / cycleMs).toInt())
        }
        remaining -= phaseMs
    }
    error("El resto siempre cae dentro de una fase")
}

fun formatClock(ms: Long): String {
    val seconds = ms / 1000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
