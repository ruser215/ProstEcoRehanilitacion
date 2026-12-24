package com.example.prosteco_rehabilitacion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExerciseTest {
    @Test
    fun `empieza por la primera fase sin repeticiones`() {
        assertEquals(Guidance("Cierra la mano", 0f, 0), Exercise.OPEN_CLOSE.guidanceAt(0))
    }

    @Test
    fun `cambia de fase justo en el limite`() {
        assertEquals("Cierra la mano", Exercise.OPEN_CLOSE.guidanceAt(2_999)?.cue)
        assertEquals("Mantén", Exercise.OPEN_CLOSE.guidanceAt(3_000)?.cue)
        assertEquals("Abre la mano", Exercise.OPEN_CLOSE.guidanceAt(4_000)?.cue)
    }

    @Test
    fun `cuenta la repeticion al completar el ciclo`() {
        assertEquals(0, Exercise.OPEN_CLOSE.guidanceAt(8_999)?.completedReps)
        assertEquals(Guidance("Cierra la mano", 0f, 1), Exercise.OPEN_CLOSE.guidanceAt(9_000))
    }

    @Test
    fun `el movimiento libre no marca ritmo`() {
        assertNull(Exercise.FREE.guidanceAt(5_000))
    }

    @Test
    fun `formatea el reloj`() {
        assertEquals("0:05", formatClock(5_999))
        assertEquals("10:00", formatClock(600_000))
    }
}
