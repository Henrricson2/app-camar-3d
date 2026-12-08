package com.escaner3d.feature.capture

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.escaner3d.core.model.capture.CoverageTracker
import com.escaner3d.core.model.capture.HeightBand
import com.escaner3d.core.model.capture.ImageQuality
import com.escaner3d.core.model.capture.QualityGate
import com.escaner3d.core.model.capture.QualityIssue
import com.escaner3d.core.model.capture.QualityThresholds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class LiveQuality(val sharp: Boolean, val lumaOk: Boolean, val tooDark: Boolean)

data class CaptureUiState(
    val sessionDir: String,
    val accepted: Int = 0,
    val imported: Int = 0,
    val rejected: Int = 0,
    val coveragePercent: Int = 0,
    val perBand: Map<HeightBand, Int> = HeightBand.entries.associateWith { 0 },
    val hint: String? = "Coloca el objeto en el centro y empieza a rodearlo a su altura.",
    val lastIssues: List<QualityIssue> = emptyList(),
    val live: LiveQuality? = null,
    val busy: Boolean = false,
    val orientationAvailable: Boolean = true,
) {
    val total: Int get() = accepted + imported
    val canFinish: Boolean get() = total >= MIN_PHOTOS

    companion object {
        const val MIN_PHOTOS = 4
        const val RECOMMENDED_PHOTOS = 20
    }
}

class CaptureViewModel(app: Application) : AndroidViewModel(app) {
    private val thresholds = QualityThresholds()
    private val gate = QualityGate(thresholds)
    private val coverage = CoverageTracker()
    val orientation = OrientationSource(app)

    private val dir = File(app.filesDir, "scans/scan_${System.currentTimeMillis()}").apply { mkdirs() }
    private var counter = 0

    private val _state = MutableStateFlow(CaptureUiState(sessionDir = dir.absolutePath, orientationAvailable = orientation.available))
    val state: StateFlow<CaptureUiState> = _state

    fun newPhotoFile(): File = File(dir, "IMG_%03d.jpg".format(++counter))

    /** Métricas en vivo del visor (sin duplicados, solo nitidez y luz). */
    fun onLiveFrame(frame: LumaFrame) {
        val sharp = ImageQuality.laplacianVariance(frame.data, frame.width, frame.height)
        val luma = ImageQuality.meanLuma(frame.data, frame.width, frame.height)
        val live = LiveQuality(
            sharp = sharp >= thresholds.minSharpness,
            lumaOk = luma in thresholds.minLuma..thresholds.maxLuma,
            tooDark = luma < thresholds.minLuma,
        )
        if (live != _state.value.live) _state.update { it.copy(live = live) }
    }

    fun setBusy(b: Boolean) = _state.update { it.copy(busy = b) }

    /** Evalúa una foto recién tomada; si no pasa el control, se borra. */
    fun onPhotoSaved(file: File) {
        val heading = orientation.latest
        viewModelScope.launch {
            val report = withContext(Dispatchers.Default) {
                lumaFromFile(file)?.let { gate.evaluate(it.data, it.width, it.height) }
            }
            if (report == null || !report.accepted) {
                file.delete()
                _state.update { it.copy(rejected = it.rejected + 1, lastIssues = report?.issues ?: emptyList(), busy = false) }
                return@launch
            }
            gate.accept(report)
            heading?.let { coverage.add(it.azimuthDeg, it.pitchDeg) }
            refreshCoverage { it.copy(accepted = it.accepted + 1, lastIssues = emptyList(), busy = false) }
        }
    }

    fun onPhotoFailed() = _state.update { it.copy(busy = false) }

    /** Copia fotos de la galería a la sesión y las pasa por el mismo control de calidad. */
    fun importFromGallery(uris: List<Uri>) {
        if (uris.isEmpty()) return
        setBusy(true)
        viewModelScope.launch {
            var ok = 0
            var bad = 0
            val issues = mutableSetOf<QualityIssue>()
            withContext(Dispatchers.IO) {
                val resolver = getApplication<Application>().contentResolver
                for (uri in uris) {
                    val f = newPhotoFile()
                    val copied = runCatching {
                        resolver.openInputStream(uri)?.use { input -> f.outputStream().use { input.copyTo(it) } } != null
                    }.getOrDefault(false)
                    val report = if (copied) lumaFromFile(f)?.let { gate.evaluate(it.data, it.width, it.height) } else null
                    if (report != null && report.accepted) { gate.accept(report); ok++ } else {
                        f.delete(); bad++; report?.issues?.let(issues::addAll)
                    }
                }
            }
            _state.update {
                it.copy(
                    imported = it.imported + ok, rejected = it.rejected + bad, lastIssues = issues.toList(), busy = false,
                    hint = if (ok > 0) "Importadas $ok fotos. Las fotos de galería no cuentan en la cobertura por ángulos." else it.hint,
                )
            }
        }
    }

    private fun refreshCoverage(change: (CaptureUiState) -> CaptureUiState) {
        _state.update {
            change(it).copy(
                coveragePercent = coverage.percent(),
                perBand = HeightBand.entries.associateWith(coverage::photosIn),
                hint = coverage.nextHint() ?: "Cobertura suficiente. Puedes continuar o añadir detalles.",
            )
        }
    }
}
