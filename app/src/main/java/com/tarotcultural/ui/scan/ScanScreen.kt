package com.tarotcultural.ui.scan

import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import com.tarotcultural.domain.recognition.CardFrame
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarotcultural.ui.ReadingViewModel
import com.tarotcultural.ui.theme.Arcan
import com.tarotcultural.ui.theme.ArcanMotion
import com.tarotcultural.ui.theme.Eyebrow
import com.tarotcultural.ui.theme.drawCornerMarks
import com.tarotcultural.ui.theme.rememberReducedMotion

/**
 * Pantalla de escaneo: preview CameraX + captura. Al capturar, el bitmap va
 * al motor de reconocimiento y se navega a resultados.
 */
@Composable
fun ScanScreen(
    viewModel: ReadingViewModel,
    onRecognized: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    DarkroomSystemBars()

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
        viewModel.resetForNewScan()
        viewModel.warmUpVision()
        viewModel.recognition.collect { state ->
            if (state is ReadingViewModel.RecognitionState.Done) currentOnRecognized()
        }
    }

    val imageCapture = remember { ImageCapture.Builder().build() }
    // Tamaño de la vista previa: con él se sabe qué parte de la foto cae en el marco.
    var viewSize by remember { mutableStateOf(IntSize.Zero) }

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

    val processing = recognitionState.value is ReadingViewModel.RecognitionState.Processing
    val error = (recognitionState.value as? ReadingViewModel.RecognitionState.Error)?.message

    val capture: () -> Unit = {
        imageCapture.takePicture(
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    val bitmap = image.toUprightBitmap()
                    image.close()
                    val region = if (viewSize.width > 0 && viewSize.height > 0) {
                        CardFrame.regionInImage(
                            viewSize.width.toFloat(), viewSize.height.toFloat(), bitmap.width, bitmap.height
                        )
                    } else {
                        null
                    }
                    viewModel.recognize(bitmap, region)
                }

                override fun onError(exception: ImageCaptureException) {
                    viewModel.reportError(
                        "No se pudo tomar la foto. Intenta de nuevo o elige una foto."
                    )
                }
            }
        )
    }
    val pickPhoto: () -> Unit = {
        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black).onSizeChanged { viewSize = it }) {
        if (hasPermission) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val previewView = PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                    val providerFuture = ProcessCameraProvider.getInstance(ctx)
                    providerFuture.addListener({
                        val provider = providerFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.setSurfaceProvider(previewView.surfaceProvider)
                        }
                        // Si la cámara falla en algún equipo, se avisa y queda
                        // "Galería" en vez de cerrar la app.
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
            CardFrameOverlay(Modifier.fillMaxSize())
        } else {
            PermissionRequest(
                modifier = Modifier.align(Alignment.Center),
                onRequest = { permissionLauncher.launch(Manifest.permission.CAMERA) }
            )
        }

        // Marca y acceso al corpus
        Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter)
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.7f), Color.Transparent)))
                .statusBarsPadding()
                .padding(start = 4.dp, end = 20.dp, top = 12.dp, bottom = 28.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = Arcan.OnDark)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Escanear", style = MaterialTheme.typography.headlineMedium, color = Arcan.OnDark)
                Eyebrow("Una carta o varias", color = Arcan.Ochre)
            }
        }

        // Controles inferiores
        Column(
            modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))))
                .navigationBarsPadding()
                .padding(top = 40.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (error != null) {
                Text(
                    error,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Arcan.OnDark,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                        .background(Arcan.DarkroomRaised.copy(alpha = 0.92f), RoundedCornerShape(12.dp))
                        .border(1.dp, Arcan.AlertOnDark.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                )
            } else if (hasPermission) {
                Text(
                    "Encuadra una carta o deja visibles los nombres de varias",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Arcan.OnDark.copy(alpha = 0.85f),
                    modifier = Modifier.padding(bottom = 18.dp)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundAction(
                    icon = Icons.Outlined.PhotoLibrary,
                    label = "Galería",
                    enabled = !processing,
                    onClick = pickPhoto
                )
                ShutterButton(enabled = hasPermission && !processing, onClick = capture)
                Spacer(Modifier.width(64.dp))
            }
        }

        AnimatedVisibility(
            visible = processing,
            enter = fadeIn(ArcanMotion.enter(260)),
            exit = fadeOut(ArcanMotion.exit(200))
        ) {
            Column(
                modifier = Modifier.fillMaxSize().background(Arcan.Darkroom.copy(alpha = 0.75f)),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(color = Arcan.Ochre, strokeWidth = 2.dp)
                Spacer(Modifier.height(16.dp))
                Text("Leyendo la carta…", style = MaterialTheme.typography.titleMedium, color = Arcan.OnDark)
            }
        }
    }
}

/** Oscurece todo menos un marco con proporción de carta y marca sus esquinas. */
@Composable
private fun CardFrameOverlay(modifier: Modifier) {
    // Las esquinas «respiran» despacio: invitan a encuadrar sin distraer.
    val reduced = rememberReducedMotion()
    val breath = rememberInfiniteTransition(label = "marco")
    val glow by breath.animateFloat(
        initialValue = if (reduced) 1f else 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(1600, easing = ArcanMotion.Emphasized), RepeatMode.Reverse
        ),
        label = "brillo"
    )
    Canvas(modifier) {
        val (left, top, frameW, frameH) = CardFrame.inView(size.width, size.height).toList()
        val topLeft = Offset(left, top)
        val frame = Size(frameW, frameH)
        val radius = CornerRadius(frameW * 0.05f)
        val hole = Path().apply { addRoundRect(RoundRect(Rect(topLeft, frame), radius)) }
        clipPath(hole, clipOp = ClipOp.Difference) {
            drawRect(Color.Black.copy(alpha = 0.45f))
        }
        drawRoundRect(Arcan.Ochre.copy(alpha = 0.35f), topLeft, frame, radius, style = Stroke(1.dp.toPx()))
        drawCornerMarks(
            topLeft, frame, Arcan.Ochre.copy(alpha = glow),
            length = (22f + 6f * glow).dp.toPx(), width = 3.dp.toPx()
        )
    }
}

@Composable
private fun ShutterButton(enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier.size(78.dp)
            .border(2.dp, if (enabled) Arcan.Ochre else Arcan.OchreDim, CircleShape)
            .padding(6.dp)
            .background(if (enabled) Arcan.OnDark else Arcan.OnDarkFaint, CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = "Capturar", onClick = onClick)
            .semantics { contentDescription = "Capturar" }
    )
}

@Composable
private fun RoundAction(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    Column(
        // widthIn y no width: con letra grande «Galería» no se parte en dos líneas.
        modifier = Modifier.widthIn(min = 64.dp).clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(48.dp).background(Color.White.copy(alpha = 0.12f), CircleShape)
                .border(1.dp, Arcan.OnDark.copy(alpha = 0.3f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Arcan.OnDark)
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = Arcan.OnDark, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun PermissionRequest(modifier: Modifier, onRequest: () -> Unit) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Outlined.PhotoCamera, contentDescription = null, tint = Arcan.Ochre, modifier = Modifier.size(40.dp))
        Spacer(Modifier.height(16.dp))
        Text(
            "Elige una foto de la galería o activa la cámara.",
            style = MaterialTheme.typography.titleLarge,
            color = Arcan.OnDark,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Para fotografiar varias cartas, procura que se lean los nombres.",
            style = MaterialTheme.typography.bodyMedium,
            color = Arcan.OnDarkMuted,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        Button(onClick = onRequest) { Text("Permitir la cámara") }
    }
}

/** Decodifica la imagen elegida (respetando su orientación EXIF en API 28+). */
private fun loadBitmap(context: Context, uri: Uri): Bitmap? = try {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val longest = maxOf(info.size.width, info.size.height)
            if (longest > 3072) decoder.setTargetSampleSize((longest + 3071) / 3072)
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

/**
 * La app es de papel claro (íconos de sistema oscuros); el escáner es un cuarto
 * oscuro. Mientras está en pantalla, los íconos de las barras se vuelven claros.
 */
@Composable
private fun DarkroomSystemBars() {
    val view = LocalView.current
    if (view.isInEditMode) return
    DisposableEffect(view) {
        val window = (view.context as? android.app.Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val antes = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = false
        onDispose {
            controller?.isAppearanceLightStatusBars = antes ?: true
            controller?.isAppearanceLightNavigationBars = antes ?: true
        }
    }
}
