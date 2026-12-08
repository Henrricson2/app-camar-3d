package com.escaner3d.feature.capture

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.escaner3d.core.designsystem.BadgeTone
import com.escaner3d.core.designsystem.SectionCard
import com.escaner3d.core.designsystem.StatusBadge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Resumen al terminar la captura: qué se guardó y cuál es el siguiente paso. */
@Composable
fun ScanSummaryScreen(sessionDir: String, onMorePhotos: () -> Unit, onDone: () -> Unit) {
    var thumbs by remember { mutableStateOf<List<ImageBitmap>>(emptyList()) }
    var count by remember { mutableStateOf(0) }
    LaunchedEffect(sessionDir) {
        val files = File(sessionDir).listFiles { f -> f.extension.equals("jpg", true) }?.sortedBy { it.name }.orEmpty()
        count = files.size
        thumbs = withContext(Dispatchers.IO) {
            files.mapNotNull { f ->
                BitmapFactory.decodeFile(f.absolutePath, BitmapFactory.Options().apply { inSampleSize = 16 })?.asImageBitmap()
            }
        }
    }
    val (level, tone) = when {
        count >= CaptureUiState.RECOMMENDED_PHOTOS -> "Captura completa" to BadgeTone.GOOD
        count >= 10 -> "Captura buena" to BadgeTone.GOOD
        else -> "Captura básica: pocas fotos" to BadgeTone.WARN
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                Text("Fotos guardadas", style = MaterialTheme.typography.headlineMedium)
                StatusBadge("$level · $count fotos", tone)
                Text(
                    "Las fotos están guardadas en tu teléfono, dentro de la app.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SectionCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusBadge("Siguiente paso: en desarrollo", BadgeTone.WARN)
                        Text("Referencia de medida y modelo 3D", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "La versión actual llega hasta aquí. Los próximos módulos usarán estas fotos para dar la escala con el tablero o la regla y construir el modelo 3D.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Button(onClick = onDone, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Terminar y volver al inicio") }
                OutlinedButton(onClick = onMorePhotos, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Tomar más fotos") }
            }
        }
        items(thumbs) { bmp ->
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(MaterialTheme.shapes.small),
            )
        }
    }
}
