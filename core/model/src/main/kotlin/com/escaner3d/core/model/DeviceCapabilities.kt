package com.escaner3d.core.model

/** Disponibilidad de ARCore en el dispositivo. */
enum class ArCoreSupport { SUPPORTED_INSTALLED, SUPPORTED_NOT_INSTALLED, UNSUPPORTED, UNKNOWN }

data class CameraInfo(
    val id: String,
    val facing: String,
    val pixelWidth: Int,
    val pixelHeight: Int,
    val focalLengthsMm: List<Float>,
    val hasDepthOutput: Boolean,
    val hasRaw: Boolean,
    val hasManualSensor: Boolean,
) {
    val megapixels: Double get() = pixelWidth.toLong() * pixelHeight / 1_000_000.0
}

data class DeviceCapabilities(
    val manufacturer: String,
    val model: String,
    val androidVersion: String,
    val sdkInt: Int,
    val socModel: String?,
    val abis: List<String>,
    val cpuCores: Int,
    val totalRamBytes: Long,
    val availableRamBytes: Long,
    val isLowRamDevice: Boolean,
    val freeStorageBytes: Long,
    val hasVulkan: Boolean,
    val cameras: List<CameraInfo>,
    val arCore: ArCoreSupport,
    /** null = no se pudo comprobar (ARCore no instalado o error). */
    val depthApi: Boolean?,
) {
    val is64Bit: Boolean get() = abis.any { it == "arm64-v8a" || it == "x86_64" }
}

enum class ReconstructionMode(val label: String) {
    SERVER("Servidor con GPU"),
    ON_DEVICE("En el teléfono"),
}

data class ModeRecommendation(val mode: ReconstructionMode, val localFeasible: Boolean, val reason: String)

object CapabilityAdvisor {
    private const val GIB = 1024L * 1024 * 1024
    const val MIN_RAM_LOCAL = 8 * GIB
    const val MIN_CORES_LOCAL = 8
    const val MIN_FREE_STORAGE = 2 * GIB

    fun recommend(c: DeviceCapabilities): ModeRecommendation {
        val problems = buildList {
            if (!c.is64Bit) add("procesador de 32 bits")
            if (c.totalRamBytes < MIN_RAM_LOCAL) add("menos de 8 GB de RAM")
            if (c.cpuCores < MIN_CORES_LOCAL) add("menos de 8 núcleos")
            if (c.freeStorageBytes < MIN_FREE_STORAGE) add("menos de 2 GB libres")
            if (c.isLowRamDevice) add("equipo de memoria limitada")
        }
        return if (problems.isEmpty()) {
            ModeRecommendation(
                ReconstructionMode.SERVER, localFeasible = true,
                reason = "El modo local es viable en este equipo, pero el servidor da más detalle y es más rápido.",
            )
        } else {
            ModeRecommendation(
                ReconstructionMode.SERVER, localFeasible = false,
                reason = "Modo local no recomendado: " + problems.joinToString(", ") + ".",
            )
        }
    }
}
