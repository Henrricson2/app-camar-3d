package com.escaner3d.feature.capture

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.asin
import kotlin.math.atan2

/** Dirección hacia donde apunta la cámara trasera, en grados. */
data class CameraHeading(val azimuthDeg: Float, val pitchDeg: Float)

/**
 * Usa el sensor de vector de rotación para saber hacia dónde apunta la cámara trasera.
 * La cámara mira por el eje −Z del teléfono; se transforma a coordenadas del mundo (X este, Y norte, Z arriba).
 */
class OrientationSource(context: Context) : SensorEventListener {
    private val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val sensor: Sensor? = sm.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
        ?: sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val r = FloatArray(9)

    @Volatile var latest: CameraHeading? = null
        private set

    val available: Boolean get() = sensor != null

    fun start() { sensor?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) } }

    fun stop() = sm.unregisterListener(this)

    override fun onSensorChanged(event: SensorEvent) {
        SensorManager.getRotationMatrixFromVector(r, event.values)
        val dx = -r[2]
        val dy = -r[5]
        val dz = -r[8]
        val pitch = Math.toDegrees(asin(dz.coerceIn(-1f, 1f).toDouble())).toFloat()
        val azimuth = Math.toDegrees(atan2(dx.toDouble(), dy.toDouble())).toFloat()
        latest = CameraHeading(azimuth, pitch)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
