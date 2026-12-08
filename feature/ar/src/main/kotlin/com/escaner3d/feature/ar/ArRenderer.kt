package com.escaner3d.feature.ar

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.google.ar.core.DepthPoint
import com.google.ar.core.Frame
import com.google.ar.core.Plane
import com.google.ar.core.Point
import com.google.ar.core.Session
import com.google.ar.core.TrackingFailureReason
import com.google.ar.core.TrackingState
import java.util.concurrent.atomic.AtomicBoolean
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

/** Punto 3D en el mundo de ARCore (metros) y su distancia a la cámara al marcarlo. */
data class WorldPoint(val x: Float, val y: Float, val z: Float, val cameraDistanceM: Float, val source: String)

data class ArSnapshot(
    val tracking: Boolean,
    val failure: TrackingFailureReason = TrackingFailureReason.NONE,
    val viewProj: FloatArray = FloatArray(16),
    val width: Int = 0,
    val height: Int = 0,
    /** Hay una superficie bajo la mira central. */
    val centerHit: Boolean = false,
    val planes: Int = 0,
)

/** Recibe los resultados del hilo de OpenGL. */
interface ArListener {
    fun onSnapshot(s: ArSnapshot)
    fun onPointAdded(p: WorldPoint?)
    fun onFrame(frame: Frame) {}
}

internal class ArRenderer(
    private val sessionProvider: () -> Session?,
    private val rotationProvider: () -> Int,
    private val listener: ArListener,
) : GLSurfaceView.Renderer {
    private val background = BackgroundRenderer()
    private var width = 0
    private var height = 0
    private var geometryDirty = true
    private var textureBound: Session? = null
    val addPointRequested = AtomicBoolean(false)
    private val proj = FloatArray(16)
    private val view = FloatArray(16)
    private var frameCount = 0L

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0f, 0f, 0f, 1f)
        background.create()
        textureBound = null
    }

    override fun onSurfaceChanged(gl: GL10?, w: Int, h: Int) {
        width = w
        height = h
        geometryDirty = true
        GLES20.glViewport(0, 0, w, h)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        val session = sessionProvider() ?: return
        if (textureBound !== session) {
            session.setCameraTextureName(background.textureId)
            textureBound = session
            geometryDirty = true
        }
        if (geometryDirty && width > 0) {
            session.setDisplayGeometry(rotationProvider(), width, height)
            geometryDirty = false
        }
        val frame = try { session.update() } catch (e: Exception) { return }
        background.draw(frame)
        val camera = frame.camera
        val tracking = camera.trackingState == TrackingState.TRACKING
        if (!tracking) {
            if (addPointRequested.getAndSet(false)) listener.onPointAdded(null)
            listener.onSnapshot(ArSnapshot(false, camera.trackingFailureReason, width = width, height = height))
            return
        }
        listener.onFrame(frame)
        camera.getProjectionMatrix(proj, 0, 0.05f, 100f)
        camera.getViewMatrix(view, 0)
        val vp = FloatArray(16)
        Matrix.multiplyMM(vp, 0, proj, 0, view, 0)

        val hit = bestCenterHit(frame)
        if (addPointRequested.getAndSet(false)) listener.onPointAdded(hit)
        if (frameCount++ % 2 == 0L) {
            val planes = session.getAllTrackables(Plane::class.java).count { it.trackingState == TrackingState.TRACKING }
            listener.onSnapshot(ArSnapshot(true, TrackingFailureReason.NONE, vp, width, height, hit != null, planes))
        }
    }

    private fun bestCenterHit(frame: Frame): WorldPoint? {
        if (width == 0) return null
        val hits = frame.hitTest(width / 2f, height / 2f)
        for (h in hits) {
            val t = h.trackable
            val source = when {
                t is Plane && t.isPoseInPolygon(h.hitPose) -> "superficie"
                t is DepthPoint -> "profundidad"
                t is Point && t.orientationMode == Point.OrientationMode.ESTIMATED_SURFACE_NORMAL -> "punto"
                else -> null
            } ?: continue
            val p = h.hitPose
            return WorldPoint(p.tx(), p.ty(), p.tz(), h.distance, source)
        }
        return null
    }
}
