package ru.coffeerun.app

import android.graphics.Bitmap
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Observer
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay

@Composable
fun ProfileCamera(close: () -> Unit, takePhoto: (Bitmap) -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current
    val view = remember(context) {
        PreviewView(context).apply { implementationMode = PreviewView.ImplementationMode.COMPATIBLE }
    }
    var streaming by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }

    DisposableEffect(view, lifecycle) {
        val preview = Preview.Builder().build()
        val streamObserver = Observer<PreviewView.StreamState> { streaming = it == PreviewView.StreamState.STREAMING }
        val providerFuture = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null
        var active = true
        view.previewStreamState.observe(lifecycle, streamObserver)
        providerFuture.addListener({
            if (active) {
                try {
                    val cameraProvider = providerFuture.get()
                    provider = cameraProvider
                    val camera = if (cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }
                    preview.setSurfaceProvider(view.surfaceProvider)
                    cameraProvider.bindToLifecycle(lifecycle, camera, preview)
                } catch (_: Exception) {
                    problem = "Не удалось открыть камеру. Фото можно выбрать из галереи."
                }
            }
        }, ContextCompat.getMainExecutor(context))
        onDispose {
            active = false
            view.previewStreamState.removeObserver(streamObserver)
            provider?.unbind(preview)
        }
    }

    LaunchedEffect(streaming, problem) {
        if (!streaming && problem == null) {
            delay(10_000)
            problem = "Камера не отвечает. Фото можно выбрать из галереи."
        }
    }

    AlertDialog(
        onDismissRequest = close,
        title = { Text("Камера") },
        text = {
            val message = problem
            if (message == null) {
                AndroidView(factory = { view }, modifier = Modifier.fillMaxWidth().aspectRatio(1f))
            } else {
                Text(message)
            }
        },
        dismissButton = { TextButton(onClick = close) { Text("Закрыть") } },
        confirmButton = {
            TextButton(
                enabled = streaming && problem == null,
                onClick = {
                    val photo = runCatching { view.bitmap }.getOrNull()
                    if (photo == null) {
                        problem = "Кадр недоступен. Фото можно выбрать из галереи."
                    } else {
                        takePhoto(photo)
                    }
                }
            ) { Text("Снять фото") }
        }
    )
}
