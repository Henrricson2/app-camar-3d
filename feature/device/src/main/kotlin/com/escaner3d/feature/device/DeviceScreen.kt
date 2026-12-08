package com.escaner3d.feature.device

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.escaner3d.core.designsystem.BadgeTone
import com.escaner3d.core.designsystem.InfoRow
import com.escaner3d.core.designsystem.SectionCard
import com.escaner3d.core.designsystem.StatusBadge
import com.escaner3d.core.designsystem.ThemeMode
import com.escaner3d.core.model.ArCoreSupport
import com.escaner3d.core.model.DeviceCapabilities
import com.escaner3d.core.model.ModeRecommendation
import java.util.Locale

@Composable
fun DeviceScreen(
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
    vm: DeviceViewModel = viewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Dispositivo y ajustes", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(horizontal = 8.dp))
        when (val s = state) {
            DeviceUiState.Loading -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            is DeviceUiState.Error -> Text("No se pudo leer el dispositivo: ${s.message}", color = MaterialTheme.colorScheme.error)
            is DeviceUiState.Ready -> Capabilities(s.caps, s.recommendation)
        }
        OutlinedButton(onClick = vm::refresh, modifier = Modifier.fillMaxWidth()) { Text("Volver a detectar") }

        SectionTitle("Tema")
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            val options = listOf(ThemeMode.SYSTEM to "Sistema", ThemeMode.LIGHT to "Claro", ThemeMode.DARK to "Oscuro")
            options.forEachIndexed { i, (mode, label) ->
                SegmentedButton(
                    selected = themeMode == mode,
                    onClick = { onThemeChange(mode) },
                    shape = SegmentedButtonDefaults.itemShape(i, options.size),
                ) { Text(label) }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) =
    Text(text.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp, top = 8.dp))

private fun gb(bytes: Long) = String.format(Locale.forLanguageTag("es-CO"), "%.1f GB", bytes / 1024.0 / 1024.0 / 1024.0)

@Composable
private fun Capabilities(c: DeviceCapabilities, rec: ModeRecommendation) {
    SectionCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            StatusBadge(if (rec.localFeasible) "Modo local posible" else "Usar servidor", if (rec.localFeasible) BadgeTone.GOOD else BadgeTone.WARN)
            Text("Recomendado: ${rec.mode.label}", style = MaterialTheme.typography.titleMedium)
            Text(rec.reason, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    SectionTitle("Equipo")
    SectionCard {
        InfoRow("Modelo", "${c.manufacturer} ${c.model}")
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        InfoRow("Android", "${c.androidVersion} (API ${c.sdkInt})")
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        InfoRow("Procesador", listOfNotNull(c.socModel, "${c.cpuCores} núcleos").joinToString(" · "))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        InfoRow("Arquitectura", c.abis.firstOrNull() ?: "?")
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        InfoRow("RAM", "${gb(c.totalRamBytes)} (libre ${gb(c.availableRamBytes)})")
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        InfoRow("Almacenamiento libre", gb(c.freeStorageBytes))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        InfoRow("Vulkan", if (c.hasVulkan) "Sí" else "No", if (c.hasVulkan) BadgeTone.GOOD else BadgeTone.WARN)
    }
    SectionTitle("Realidad aumentada")
    SectionCard {
        val (arText, arTone) = when (c.arCore) {
            ArCoreSupport.SUPPORTED_INSTALLED -> "Compatible e instalado" to BadgeTone.GOOD
            ArCoreSupport.SUPPORTED_NOT_INSTALLED -> "Compatible, falta instalar" to BadgeTone.WARN
            ArCoreSupport.UNSUPPORTED -> "No compatible" to BadgeTone.WARN
            ArCoreSupport.UNKNOWN -> "No se pudo comprobar" to BadgeTone.WARN
        }
        InfoRow("ARCore", arText, arTone)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        val (dText, dTone) = when (c.depthApi) {
            true -> "Disponible" to BadgeTone.GOOD
            false -> "No disponible" to BadgeTone.WARN
            null -> "Requiere ARCore" to BadgeTone.NEUTRAL
        }
        InfoRow("Depth API", dText, dTone)
    }
    SectionTitle("Cámaras")
    SectionCard {
        c.cameras.forEachIndexed { i, cam ->
            if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            val extras = listOfNotNull(
                cam.focalLengthsMm.firstOrNull()?.let { String.format(Locale.forLanguageTag("es-CO"), "%.1f mm", it) },
                "RAW".takeIf { cam.hasRaw },
                "manual".takeIf { cam.hasManualSensor },
                "profundidad".takeIf { cam.hasDepthOutput },
            ).joinToString(" · ")
            InfoRow(
                "${cam.facing} (id ${cam.id})",
                String.format(Locale.forLanguageTag("es-CO"), "%.1f MP", cam.megapixels) + if (extras.isNotEmpty()) " · $extras" else "",
            )
        }
        if (c.cameras.isEmpty()) InfoRow("Cámaras", "No se detectaron")
    }
}
