package com.escaner3d.feature.capture

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.escaner3d.core.designsystem.BadgeTone
import com.escaner3d.core.designsystem.StatusBadge
import com.escaner3d.core.model.capture.HeightBand
import java.util.concurrent.Executors

@Composable
fun CaptureScreen(onBack: () -> Unit, onFinish: (sessionDir: String) -> Unit, vm: CaptureViewModel = viewModel()) {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(Unit) { if (!granted) permission.launch(Manifest.permission.CAMERA) }

    if (!granted) {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)) {
            Text("Permiso de cámara", style = MaterialTheme.typography.headlineMedium)
            Text("La app necesita la cámara para fotografiar el objeto. Las fotos se guardan solo en tu teléfono.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = { permission.launch(Manifest.permission.CAMERA) }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("Permitir cámara") }
            FilledTonalButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Volver") }
        }
        return
    }
    CaptureContent(vm, onBack, onFinish)
}

@Composable
private fun CaptureContent(vm: CaptureViewModel, onBack: () -> Unit, onFinish: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state by vm.state.collectAsStateWithLifecycle()
    val imageCapture = remember { ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY).build() }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val previewView = remember { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }

    DisposableEffect(lifecycleOwner) {
        vm.orientation.start()
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            val provider = future.get()
            val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
            var last = 0L
            val analysis = ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build().also {
                it.setAnalyzer(analysisExecutor) { img ->
                    val now = System.currentTimeMillis()
                    if (now - last > 400) { last = now; vm.onLiveFrame(img.toLumaFrame()) }
                    img.close()
                }
            }
            provider.unbindAll()
            provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageCapture, analysis)
        }, ContextCompat.getMainExecutor(context))
        onDispose {
            vm.orientation.stop()
            runCatching { future.get().unbindAll() }
        }
    }
    DisposableEffect(Unit) { onDispose { analysisExecutor.shutdown() } }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(50)) { vm.importFromGallery(it) }

    Column(Modifier.fillMaxSize().background(Color.Black)) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            AndroidView({ previewView }, Modifier.fillMaxSize())
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, colors = IconButtonDefaults.iconButtonColors(containerColor = Color(0xCC0F1216), contentColor = Color.White)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                    Box(Modifier.weight(1f))
                    Text(
                        "${state.total} fotos",
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.background(Color(0xCC0F1216), RoundedCornerShape(50)).padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
                state.live?.let { live ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusBadge(if (live.sharp) "Nitidez correcta" else "Imagen borrosa", if (live.sharp) BadgeTone.GOOD else BadgeTone.WARN)
                        StatusBadge(
                            when { live.lumaOk -> "Luz correcta"; live.tooDark -> "Poca luz"; else -> "Demasiada luz" },
                            if (live.lumaOk) BadgeTone.GOOD else BadgeTone.WARN,
                        )
                    }
                }
                val message = state.lastIssues.firstOrNull()?.message ?: state.hint
                if (message != null) {
                    Surface(color = Color(0xE60F1216), shape = MaterialTheme.shapes.medium) {
                        Text(message, color = Color.White, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(14.dp))
                    }
                }
                if (!state.orientationAvailable) {
                    StatusBadge("Sin sensor de orientación: la cobertura no se puede estimar", BadgeTone.WARN)
                }
            }
        }
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("Cobertura estimada", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    Text("${state.coveragePercent} %", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                }
                LinearProgressIndicator(progress = { state.coveragePercent / 100f }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeightBand.entries.forEach { b ->
                        val n = state.perBand[b] ?: 0
                        StatusBadge("${b.label} · $n", if (n > 0) BadgeTone.GOOD else BadgeTone.NEUTRAL, Modifier.weight(1f))
                    }
                }
                Text(
                    if (state.total < CaptureUiState.RECOMMENDED_PHOTOS) "Mínimo ${CaptureUiState.MIN_PHOTOS} fotos. Con ${CaptureUiState.RECOMMENDED_PHOTOS} o más el modelo sale más completo."
                    else "Buena cantidad de fotos. Toca Listo para continuar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (state.rejected > 0) {
                    Text("${state.rejected} fotos descartadas por calidad", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilledIconButton(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.size(52.dp),
                    ) { Icon(Icons.Filled.Add, contentDescription = "Importar fotos de la galería") }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Box(
                            Modifier
                                .size(78.dp)
                                .border(4.dp, MaterialTheme.colorScheme.onBackground, CircleShape)
                                .padding(8.dp),
                        ) {
                            Button(
                                onClick = {
                                    if (state.busy) return@Button
                                    vm.setBusy(true)
                                    val file = vm.newPhotoFile()
                                    imageCapture.takePicture(
                                        ImageCapture.OutputFileOptions.Builder(file).build(),
                                        ContextCompat.getMainExecutor(context),
                                        object : ImageCapture.OnImageSavedCallback {
                                            override fun onImageSaved(output: ImageCapture.OutputFileResults) = vm.onPhotoSaved(file)
                                            override fun onError(exception: ImageCaptureException) = vm.onPhotoFailed()
                                        },
                                    )
                                },
                                enabled = !state.busy,
                                shape = CircleShape,
                                modifier = Modifier.fillMaxSize().semantics { contentDescription = "Tomar foto" },
                            ) {}
                        }
                    }
                    Button(onClick = { onFinish(state.sessionDir) }, enabled = state.canFinish, modifier = Modifier.heightIn(min = 52.dp)) {
                        Text(if (state.canFinish) "Listo" else "${state.total}/${CaptureUiState.MIN_PHOTOS}")
                    }
                }
            }
        }
    }
}
