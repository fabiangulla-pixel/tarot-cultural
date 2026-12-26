package com.tarotcultural.ui.scan

import android.Manifest
import android.content.pm.PackageManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.activity.result.PickVisualMediaRequest
import android.graphics.Matrix
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarotcultural.ui.ReadingViewModel

/**
 * Pantalla de escaneo: preview CameraX + captura. Al capturar, el bitmap va
 * al motor de reconocimiento y se navega a resultados.
 */
@Composable
fun ScanScreen(
    viewModel: ReadingViewModel,
    onRecognized: () -> Unit,
    onOpenCorpus: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasPermission = granted }

    val recognitionState = viewModel.recognition.collectAsStateWithLifecycle()
    val currentOnRecognized by rememberUpdatedState(onRecognized)

    // Reiniciar y escuchar en la misma corrutina: así solo navega un
    // reconocimiento nuevo. Con dos efectos separados, al volver a esta
    // pantalla el estado Done anterior se veía antes del reinicio y la app
    // regresaba sola a los resultados.
    LaunchedEffect(Unit) {
        if (!hasPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
        viewModel.resetForNewScan()
        viewModel.recognition.collect { state ->
            if (state is ReadingViewModel.RecognitionState.Done) currentOnRecognized()
        }
    }

    val imageCapture = remember { ImageCapture.Builder().build() }

    // Elegir una foto ya tomada: el selector del sistema no requiere permisos.
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val bitmap = loadBitmap(context, uri)
            if (bitmap != null) viewModel.recognize(bitmap)
            else viewModel.reportError("No se pudo abrir la imagen elegida.")
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f)) {
            if (hasPermission) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        val previewView = PreviewView(ctx)
                        val providerFuture = ProcessCameraProvider.getInstance(ctx)
                        providerFuture.addListener({
                            val provider = providerFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.setSurfaceProvider(previewView.surfaceProvider)
                            }
                            // Si la cámara falla en algún equipo, se avisa y queda
                            // "Elegir foto" en vez de cerrar la app.
                            try {
                                provider.unbindAll()
                                provider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    imageCapture
                                )
                            } catch (e: Exception) {
                                android.util.Log.w("ArcanApp", "Fallo al abrir la cámara", e)
                                viewModel.reportError(
                                    "No se pudo abrir la cámara. Puedes elegir una foto."
                                )
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                        previewView
                    }
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Se necesita permiso de cámara para escanear cartas.")
                    Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                        Text("Conceder permiso")
                    }
                }
            }
            if (recognitionState.value is ReadingViewModel.RecognitionState.Processing) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
            (recognitionState.value as? ReadingViewModel.RecognitionState.Error)?.let {
                Text(
                    text = it.message,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onOpenCorpus) { Text("Corpus") }
            TextButton(
                enabled = recognitionState.value !is ReadingViewModel.RecognitionState.Processing,
                onClick = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }
            ) { Text("Elegir foto") }
            Button(
                enabled = hasPermission &&
                    recognitionState.value !is ReadingViewModel.RecognitionState.Processing,
                onClick = {
                    imageCapture.takePicture(
                        ContextCompat.getMainExecutor(context),
                        object : ImageCapture.OnImageCapturedCallback() {
                            override fun onCaptureSuccess(image: ImageProxy) {
                                val bitmap = image.toUprightBitmap()
                                image.close()
                                viewModel.recognize(bitmap)
                            }

                            override fun onError(exception: ImageCaptureException) {
                                viewModel.reportError(
                                    "No se pudo tomar la foto. Intenta de nuevo o elige una foto."
                                )
                            }
                        }
                    )
                }
            ) {
                Text("Capturar")
            }
        }
    }
}

/** Decodifica la imagen elegida (respetando su orientación EXIF en API 28+). */
private fun loadBitmap(context: Context, uri: Uri): Bitmap? = try {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
            // software: ML Kit necesita leer los píxeles del bitmap
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    } else {
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
    }
} catch (e: Exception) {
    null
}

/** Convierte el ImageProxy a Bitmap corrigiendo la rotación del sensor. */
private fun ImageProxy.toUprightBitmap(): Bitmap {
    val bitmap = toBitmap()
    val rotation = imageInfo.rotationDegrees
    if (rotation == 0) return bitmap
    val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
}
