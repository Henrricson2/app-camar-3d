package com.escaner3d.feature.ar

import android.Manifest
import android.content.pm.PackageManager
import android.opengl.Matrix
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.escaner3d.core.designsystem.BadgeTone
import com.escaner3d.core.designsystem.StatusBadge
import com.escaner3d.core.model.LengthUnit
import com.escaner3d.core.model.Measurement
import com.google.ar.core.TrackingFailureReason

private val Accent = Color(0xFF4FD1C5)

@Composable
fun ArMeasureScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(Unit) { if (!granted) permission.launch(Manifest.permission.CAMERA) }
    if (!granted) {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)) {
            Text("Permiso de cámara", style = MaterialTheme.typography.headlineMedium)
            Text("Para medir con realidad aumentada la app necesita la cámara.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = { permission.launch(Manifest.permission.CAMERA) }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("Permitir cámara") }
            FilledTonalButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Volver") }
        }
        return
    }
    MeasureContent(onBack)
}

private fun failureText(f: TrackingFailureReason): String = when (f) {
    TrackingFailureReason.INSUFFICIENT_LIGHT -> "Poca luz. Busca un lugar más iluminado."
    TrackingFailureReason.EXCESSIVE_MOTION -> "Mueve el teléfono más despacio."
    TrackingFailureReason.INSUFFICIENT_FEATURES -> "Apunta a una zona con más textura o detalles."
    TrackingFailureReason.CAMERA_UNAVAILABLE -> "La cámara no está disponible."
    else -> "Mueve el teléfono lentamente para reconocer el entorno."
}

@Composable
private fun MeasureContent(onBack: () -> Unit) {
    val main = remember { Handler(Looper.getMainLooper()) }
    var snapshot by remember { mutableStateOf(ArSnapshot(false)) }
    var error by remember { mutableStateOf<String?>(null) }
    var depth by remember { mutableStateOf<Boolean?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val points = remember { mutableStateListOf<WorldPoint>() }
    var unit by remember { mutableStateOf(LengthUnit.MILLIMETER) }
    var arHandle by remember { mutableStateOf<ArHandle?>(null) }

    val listener = remember {
        object : ArListener {
            override fun onSnapshot(s: ArSnapshot) { main.post { snapshot = s } }
            override fun onPointAdded(p: WorldPoint?) {
                main.post {
                    if (p == null) message = "No hay una superficie reconocida bajo la mira. Acércate o mueve el teléfono."
                    else { points.add(p); message = null }
                }
            }
        }
    }

    val measurements = points.chunked(2).filter { it.size == 2 }.mapIndexed { i, (a, b) ->
        Measurement.arDistance(
            "Medida ${i + 1}",
            doubleArrayOf(a.x.toDouble(), a.y.toDouble(), a.z.toDouble()),
            doubleArrayOf(b.x.toDouble(), b.y.toDouble(), b.z.toDouble()),
            a.cameraDistanceM.toDouble(), b.cameraDistanceM.toDouble(),
        )
    }

    Column(Modifier.fillMaxSize().background(Color.Black)) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            val handle = ArSessionHost(listener, onError = { main.post { error = it } }, onDepth = { main.post { depth = it } }, modifier = Modifier.fillMaxSize())
            if (arHandle !== handle) arHandle = handle
            Canvas(Modifier.fillMaxSize()) {
                val vp = snapshot.viewProj
                fun project(p: WorldPoint): Offset? {
                    if (!snapshot.tracking) return null
                    val v = floatArrayOf(p.x, p.y, p.z, 1f)
                    val out = FloatArray(4)
                    Matrix.multiplyMV(out, 0, vp, 0, v, 0)
                    if (out[3] <= 0f) return null
                    return Offset((out[0] / out[3] + 1f) / 2f * size.width, (1f - out[1] / out[3]) / 2f * size.height)
                }
                val screen = points.map { project(it) }
                screen.chunked(2).forEach { pair ->
                    val a = pair.getOrNull(0)
                    val b = pair.getOrNull(1)
                    if (a != null && b != null) drawLine(Accent, a, b, strokeWidth = 6f)
                }
                screen.forEach { o -> if (o != null) { drawCircle(Color.White, 16f, o); drawCircle(Accent, 11f, o) } }
                val c = Offset(size.width / 2, size.height / 2)
                drawCircle(if (snapshot.centerHit) Accent else Color.White, 28f, c, style = Stroke(4f))
                drawCircle(if (snapshot.centerHit) Accent else Color.White, 4f, c)
            }
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = onBack, colors = IconButtonDefaults.iconButtonColors(containerColor = Color(0xCC0F1216), contentColor = Color.White)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                    depth?.let { StatusBadge(if (it) "Profundidad activa" else "Sin Depth API", if (it) BadgeTone.GOOD else BadgeTone.NEUTRAL) }
                }
                val info = error ?: message ?: when {
                    !snapshot.tracking -> failureText(snapshot.failure)
                    !snapshot.centerHit -> "Apunta la mira a una superficie del objeto."
                    points.size % 2 == 1 -> "Ahora apunta al segundo punto y toca Añadir punto."
                    else -> "Apunta la mira al primer punto y toca Añadir punto."
                }
                Surface(color = Color(0xE60F1216), shape = MaterialTheme.shapes.medium) {
                    Text(info, color = Color.White, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(14.dp))
                }
            }
        }
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                measurements.lastOrNull()?.let { m ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(unit.format(m.valueMm), style = MaterialTheme.typography.headlineMedium)
                            Text("± " + unit.format(m.uncertaintyMm95) + " (95 %)", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusBadge(m.status.label, BadgeTone.WARN)
                    }
                    Text(
                        "Escala de los sensores del teléfono, sin referencia física. Para una medida validada usa el tablero de calibración.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (measurements.size > 1) {
                    Column(Modifier.background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(14.dp))) {
                        measurements.dropLast(1).asReversed().take(3).forEachIndexed { i, m ->
                            if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
                                Text(m.label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(unit.format(m.valueMm) + " ± " + unit.format(m.uncertaintyMm95))
                            }
                        }
                    }
                }
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    LengthUnit.entries.forEachIndexed { i, u ->
                        SegmentedButton(selected = unit == u, onClick = { unit = u }, shape = SegmentedButtonDefaults.itemShape(i, LengthUnit.entries.size)) { Text(u.symbol) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { if (points.isNotEmpty()) points.removeAt(points.lastIndex) },
                        enabled = points.isNotEmpty(),
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                    ) { Text("Deshacer") }
                    Button(
                        onClick = { error = null; arHandle?.requestPoint() },
                        enabled = snapshot.tracking && error == null,
                        modifier = Modifier.weight(1.4f).heightIn(min = 52.dp),
                    ) { Text("Añadir punto") }
                }
            }
        }
    }
}
