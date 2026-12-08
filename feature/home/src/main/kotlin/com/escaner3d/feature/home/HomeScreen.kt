package com.escaner3d.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.escaner3d.core.designsystem.SectionCard

@Composable
fun HomeScreen(
    onNewScan: () -> Unit,
    onImportGallery: () -> Unit,
    onCalibrationBoard: () -> Unit,
    onArMeasure: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Digitaliza y mide objetos reales", style = MaterialTheme.typography.headlineLarge)
            Text(
                "Rodea el objeto con la cámara, coloca una referencia y obtén un modelo 3D con medidas verificables.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Button(
            onClick = onNewScan,
            modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
            shape = MaterialTheme.shapes.large,
            contentPadding = ButtonDefaults.ContentPadding,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(28.dp))
                Spacer(Modifier.size(12.dp))
                Text("Nuevo escaneo 3D", style = MaterialTheme.typography.titleLarge)
            }
        }
        androidx.compose.material3.FilledTonalButton(
            onClick = onArMeasure,
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
            shape = MaterialTheme.shapes.large,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Medir con realidad aumentada", style = MaterialTheme.typography.titleMedium)
                Text("Toca dos puntos y obtén la distancia", style = MaterialTheme.typography.bodySmall)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onCalibrationBoard, modifier = Modifier.weight(1f).heightIn(min = 56.dp)) { Text("Tablero de calibración") }
            OutlinedButton(onClick = onImportGallery, modifier = Modifier.weight(1f).heightIn(min = 56.dp)) { Text("Importar fotos") }
        }
        Text("Recientes", style = MaterialTheme.typography.titleMedium)
        SectionCard {
            Text(
                "Aún no tienes escaneos. Cuando termines el primero aparecerá aquí con sus medidas.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}
