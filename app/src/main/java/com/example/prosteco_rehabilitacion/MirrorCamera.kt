package com.example.prosteco_rehabilitacion

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.util.Size
import android.view.Display
import android.view.Surface
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import java.util.concurrent.Executors
import kotlin.math.max

sealed interface CameraState {
    data object Starting : CameraState
    data object Failed : CameraState
    class Frame(val image: ImageBitmap, val rotationDegrees: Int) : CameraState
}

/**
 * Abre la cámara UNA sola vez y publica cada fotograma. Los dos paneles dibujan el mismo
 * fotograma, así que nunca compiten por la cámara y la mano y su reflejo van sincronizados.
 *
 * Los fotogramas llegan sin el volteo automático que PreviewView aplica a la cámara frontal:
 * una mano izquierda se ve como izquierda, y solo el panel reflejado la convierte en derecha.
 */
@SuppressLint("WrongConstant") // Display.rotation ya es una constante Surface.ROTATION_*.
@Composable
fun rememberCameraState(useFrontCamera: Boolean): State<CameraState> {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state = remember { mutableStateOf<CameraState>(CameraState.Starting) }

    LaunchedEffect(useFrontCamera, lifecycleOwner) {
        state.value = CameraState.Starting
        val displays = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        fun displayRotation() = displays.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_90

        val executor = Executors.newSingleThreadExecutor()
        val analysis = ImageAnalysis.Builder()
            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setTargetRotation(displayRotation())
            .setResolutionSelector(
                // 4:3 porque cada mitad de la pantalla es casi cuadrada: se recorta menos.
                ResolutionSelector.Builder()
                    .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                    .setResolutionStrategy(
                        ResolutionStrategy(Size(1280, 960), ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER)
                    ).build()
            ).build()
        analysis.setAnalyzer(executor) { proxy ->
            proxy.use { state.value = CameraState.Frame(it.toBitmap().asImageBitmap(), it.imageInfo.rotationDegrees) }
        }

        // Girar el móvil 180° entre los dos apaisados no recrea la actividad.
        val rotationListener = object : DisplayManager.DisplayListener {
            override fun onDisplayChanged(displayId: Int) { analysis.targetRotation = displayRotation() }
            override fun onDisplayAdded(displayId: Int) = Unit
            override fun onDisplayRemoved(displayId: Int) = Unit
        }
        displays.registerDisplayListener(rotationListener, Handler(Looper.getMainLooper()))

        var provider: ProcessCameraProvider? = null
        try {
            provider = ProcessCameraProvider.awaitInstance(context)
            val wanted = if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
            val other = if (useFrontCamera) CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA
            provider.bindToLifecycle(lifecycleOwner, if (provider.hasCamera(wanted)) wanted else other, analysis)
            awaitCancellation()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("MirrorCamera", "No se pudo abrir la cámara", e)
            state.value = CameraState.Failed
        } finally {
            displays.unregisterDisplayListener(rotationListener)
            analysis.clearAnalyzer()
            provider?.unbind(analysis)
            executor.shutdown()
        }
    }
    return state
}

/** Dibuja el último fotograma llenando el panel; con [mirrored] lo voltea horizontalmente. */
@Composable
fun CameraPanel(state: State<CameraState>, mirrored: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier.clipToBounds()) {
        // Se lee aquí dentro para que cada fotograma solo redibuje, sin recomponer la pantalla.
        val frame = state.value as? CameraState.Frame ?: return@Canvas
        val image = frame.image
        val sideways = frame.rotationDegrees % 180 != 0
        val uprightWidth = if (sideways) image.height else image.width
        val uprightHeight = if (sideways) image.width else image.height
        val fill = max(size.width / uprightWidth, size.height / uprightHeight)
        withTransform({
            translate(size.width / 2, size.height / 2)
            scale(if (mirrored) -fill else fill, fill, Offset.Zero)
            rotate(frame.rotationDegrees.toFloat(), Offset.Zero)
        }) {
            drawImage(
                image,
                dstOffset = IntOffset(-image.width / 2, -image.height / 2),
                dstSize = IntSize(image.width, image.height),
                filterQuality = FilterQuality.Low,
            )
        }
    }
}
