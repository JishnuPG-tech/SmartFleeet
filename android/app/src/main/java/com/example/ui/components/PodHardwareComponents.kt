package com.example.ui.components

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.LocalVahanColors
import java.io.File

/**
 * Embedded CameraX capture component writing directly to app-private cache storage
 * (requires only CAMERA permission; zero broad storage permissions).
 */
@Composable
fun PodCameraCaptureBox(
    capturedPhotoPath: String?,
    onPhotoCaptured: (String) -> Unit,
    onRetake: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = LocalVahanColors.current
    val strings = LocalAppStrings.current

    var captureError by remember { mutableStateOf<String?>(null) }
    var isCapturing by remember { mutableStateOf(false) }
    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (capturedPhotoPath != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.5.dp, colors.statusSuccess, RoundedCornerShape(18.dp)),
            ) {
                AsyncImage(
                    model = Uri.fromFile(File(capturedPhotoPath)),
                    contentDescription = strings.photoCapturedLabel,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = strings.photoCapturedLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.statusSuccess,
            )
            Spacer(Modifier.height(10.dp))
            VahanButton(
                text = strings.retakePhoto,
                onClick = onRetake,
                style = VahanButtonStyle.OUTLINE,
                icon = Icons.Filled.Refresh,
                tag = "pod_retake_photo_button",
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF1A1B19))
                    .border(1.dp, colors.divider, RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center,
            ) {
                CameraPreviewSurface(
                    context = context,
                    lifecycleOwner = lifecycleOwner,
                    imageCapture = imageCapture,
                    onBindError = { captureError = it },
                )
            }
            if (captureError != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = captureError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.destructive,
                )
            }
            Spacer(Modifier.height(12.dp))
            VahanButton(
                text = if (isCapturing) "Capturing..." else strings.capturePhoto,
                enabled = !isCapturing,
                icon = Icons.Filled.CameraAlt,
                tag = "pod_capture_photo_button",
                onClick = {
                    isCapturing = true
                    captureError = null
                    val dir = File(context.cacheDir, "pod_photos").apply { mkdirs() }
                    val outFile = File(dir, "pod_${System.currentTimeMillis()}.jpg")
                    val outputOptions = ImageCapture.OutputFileOptions.Builder(outFile).build()
                    imageCapture.takePicture(
                        outputOptions,
                        ContextCompat.getMainExecutor(context),
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                isCapturing = false
                                onPhotoCaptured(outFile.absolutePath)
                            }

                            override fun onError(exception: ImageCaptureException) {
                                isCapturing = false
                                Log.e("PodCamera", "Capture failed", exception)
                                captureError = "Camera capture unavailable on this device: ${exception.message ?: "error"}"
                            }
                        },
                    )
                },
            )
        }
    }
}

@Composable
private fun CameraPreviewSurface(
    context: Context,
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    imageCapture: ImageCapture,
    onBindError: (String) -> Unit,
) {
    val previewView = remember { PreviewView(context) }

    DisposableEffect(lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        val listener = Runnable {
            runCatching {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageCapture,
                )
            }.onFailure { err ->
                onBindError("Camera preview could not start (${err.localizedMessage ?: "hardware unavailable"})")
            }
        }
        cameraProviderFuture.addListener(listener, executor)
        onDispose {
            runCatching { cameraProviderFuture.get().unbindAll() }
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = Modifier.fillMaxSize(),
    )
}

/**
 * Touch-drawn signature capture pad exporting compact SVG path markup
 * compatible with `proof_of_delivery.signature_svg`.
 */
@Composable
fun SignatureCapturePad(
    onSignatureChanged: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalVahanColors.current
    val strings = LocalAppStrings.current
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var currentStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    val padDesc = stringResource(R.string.cd_signature_pad)

    fun serializeSvg(allStrokes: List<List<Offset>>): String {
        if (allStrokes.isEmpty()) return ""
        val paths = allStrokes.mapNotNull { pts ->
            if (pts.size < 2) return@mapNotNull null
            val d = buildString {
                append("M %.1f %.1f".format(pts.first().x, pts.first().y))
                pts.drop(1).forEach { p ->
                    append(" L %.1f %.1f".format(p.x, p.y))
                }
            }
            """<path d="$d" stroke="#242522" stroke-width="3" fill="none" stroke-linecap="round"/>"""
        }
        return if (paths.isEmpty()) "" else """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 600 260">${paths.joinToString("")}</svg>"""
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = strings.signInsideBox,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
            TextButton(
                onClick = {
                    strokes.clear()
                    currentStroke = emptyList()
                    onSignatureChanged("")
                },
                modifier = Modifier.testTag("clear_signature_button"),
            ) {
                Icon(Icons.Filled.Clear, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text(strings.btnClearSignature)
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .testTag("signature_pad_canvas")
                .semantics { contentDescription = padDesc },
            shape = RoundedCornerShape(18.dp),
            color = colors.surfaceElevated,
            border = BorderStroke(1.5.dp, colors.brand.copy(alpha = 0.5f)),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    currentStroke = listOf(start)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val pos = change.position
                                    val clamped = Offset(
                                        pos.x.coerceIn(0f, size.width.toFloat()),
                                        pos.y.coerceIn(0f, size.height.toFloat()),
                                    )
                                    currentStroke = currentStroke + clamped
                                },
                                onDragEnd = {
                                    if (currentStroke.size >= 2) {
                                        strokes.add(currentStroke)
                                        onSignatureChanged(serializeSvg(strokes))
                                    }
                                    currentStroke = emptyList()
                                },
                                onDragCancel = {
                                    currentStroke = emptyList()
                                },
                            )
                        },
                ) {
                    // Subtle signature baseline
                    val baseY = size.height * 0.78f
                    drawLine(
                        color = colors.divider,
                        start = Offset(24.dp.toPx(), baseY),
                        end = Offset(size.width - 24.dp.toPx(), baseY),
                        strokeWidth = 1.5.dp.toPx(),
                    )

                    val strokeStyle = Stroke(
                        width = 4.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    )

                    (strokes + listOf(currentStroke)).forEach { pts ->
                        if (pts.size >= 2) {
                            val path = Path().apply {
                                moveTo(pts.first().x, pts.first().y)
                                pts.drop(1).forEach { lineTo(it.x, it.y) }
                            }
                            drawPath(path = path, color = colors.text, style = strokeStyle)
                        }
                    }
                }

                if (strokes.isEmpty() && currentStroke.isEmpty()) {
                    Text(
                        text = "Sign here ✕",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textTertiary,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 24.dp, bottom = 52.dp),
                    )
                }
            }
        }
    }
}
