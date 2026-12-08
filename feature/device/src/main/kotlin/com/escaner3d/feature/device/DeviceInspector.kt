package com.escaner3d.feature.device

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.StatFs
import com.escaner3d.core.model.ArCoreSupport
import com.escaner3d.core.model.CameraInfo
import com.escaner3d.core.model.DeviceCapabilities
import com.google.ar.core.ArCoreApk
import com.google.ar.core.Config
import com.google.ar.core.Session
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Lee las capacidades reales del teléfono. No requiere permisos de cámara. */
class DeviceInspector(private val context: Context) {

    suspend fun inspect(): DeviceCapabilities = withContext(Dispatchers.Default) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mem = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        val stat = StatFs(context.filesDir.absolutePath)
        val arCore = arCoreSupport()
        DeviceCapabilities(
            manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
            model = Build.MODEL,
            androidVersion = Build.VERSION.RELEASE,
            sdkInt = Build.VERSION.SDK_INT,
            socModel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Build.SOC_MODEL.takeIf { it.isNotBlank() && it != Build.UNKNOWN } else null,
            abis = Build.SUPPORTED_ABIS.toList(),
            cpuCores = Runtime.getRuntime().availableProcessors(),
            totalRamBytes = mem.totalMem,
            availableRamBytes = mem.availMem,
            isLowRamDevice = am.isLowRamDevice,
            freeStorageBytes = stat.availableBytes,
            hasVulkan = context.packageManager.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL),
            cameras = cameras(),
            arCore = arCore,
            depthApi = if (arCore == ArCoreSupport.SUPPORTED_INSTALLED) depthSupported() else null,
        )
    }

    private fun cameras(): List<CameraInfo> {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        return cm.cameraIdList.mapNotNull { id ->
            runCatching {
                val c = cm.getCameraCharacteristics(id)
                val caps = c.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)?.toSet().orEmpty()
                val size = c.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE)
                CameraInfo(
                    id = id,
                    facing = when (c.get(CameraCharacteristics.LENS_FACING)) {
                        CameraCharacteristics.LENS_FACING_BACK -> "Trasera"
                        CameraCharacteristics.LENS_FACING_FRONT -> "Frontal"
                        else -> "Externa"
                    },
                    pixelWidth = size?.width ?: 0,
                    pixelHeight = size?.height ?: 0,
                    focalLengthsMm = c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)?.toList().orEmpty(),
                    hasDepthOutput = CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_DEPTH_OUTPUT in caps,
                    hasRaw = CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_RAW in caps,
                    hasManualSensor = CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR in caps,
                )
            }.getOrNull()
        }
    }

    /** ARCore puede responder "UNKNOWN_CHECKING" mientras consulta; se reintenta unos segundos. */
    private suspend fun arCoreSupport(): ArCoreSupport {
        repeat(10) {
            val a = runCatching { ArCoreApk.getInstance().checkAvailability(context) }.getOrNull()
                ?: return ArCoreSupport.UNKNOWN
            if (!a.isTransient) {
                return when (a) {
                    ArCoreApk.Availability.SUPPORTED_INSTALLED -> ArCoreSupport.SUPPORTED_INSTALLED
                    ArCoreApk.Availability.SUPPORTED_APK_TOO_OLD,
                    ArCoreApk.Availability.SUPPORTED_NOT_INSTALLED -> ArCoreSupport.SUPPORTED_NOT_INSTALLED
                    else -> ArCoreSupport.UNSUPPORTED
                }
            }
            delay(300)
        }
        return ArCoreSupport.UNKNOWN
    }

    private suspend fun depthSupported(): Boolean? = withContext(Dispatchers.Main) {
        runCatching {
            val session = Session(context)
            try { session.isDepthModeSupported(Config.DepthMode.AUTOMATIC) } finally { session.close() }
        }.getOrNull()
    }
}
