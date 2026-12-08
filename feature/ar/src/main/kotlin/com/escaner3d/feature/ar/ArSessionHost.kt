package com.escaner3d.feature.ar

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.opengl.GLSurfaceView
import android.os.Build
import android.view.Surface
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.ar.core.ArCoreApk
import com.google.ar.core.Config
import com.google.ar.core.Session
import com.google.ar.core.exceptions.CameraNotAvailableException
import com.google.ar.core.exceptions.UnavailableApkTooOldException
import com.google.ar.core.exceptions.UnavailableArcoreNotInstalledException
import com.google.ar.core.exceptions.UnavailableDeviceNotCompatibleException
import com.google.ar.core.exceptions.UnavailableSdkTooOldException
import com.google.ar.core.exceptions.UnavailableUserDeclinedInstallationException
import java.util.concurrent.atomic.AtomicReference

fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

/**
 * Crea y gestiona la sesión de ARCore ligada al ciclo de vida de la pantalla y dibuja la cámara.
 * [onError] recibe un mensaje en español si ARCore no se puede usar.
 */
@Composable
fun ArSessionHost(
    listener: ArListener,
    onError: (String) -> Unit,
    onDepth: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
): ArHandle {
    val context = LocalContext.current
    val activity = remember { context.findActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val sessionRef = remember { AtomicReference<Session?>(null) }
    val handle = remember { ArHandle() }
    val glView = remember {
        GLSurfaceView(context).apply {
            preserveEGLContextOnPause = true
            setEGLContextClientVersion(2)
            setEGLConfigChooser(8, 8, 8, 8, 16, 0)
            val renderer = ArRenderer({ sessionRef.get() }, { displayRotation(context) }, listener)
            handle.renderer = renderer
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
            setWillNotDraw(false)
        }
    }
    DisposableEffect(lifecycleOwner) {
        var installRequested = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    if (activity == null) { onError("No se pudo iniciar la cámara AR."); return@LifecycleEventObserver }
                    if (sessionRef.get() == null) {
                        try {
                            if (ArCoreApk.getInstance().requestInstall(activity, !installRequested) == ArCoreApk.InstallStatus.INSTALL_REQUESTED) {
                                installRequested = true
                                return@LifecycleEventObserver
                            }
                            val s = Session(activity)
                            val depth = s.isDepthModeSupported(Config.DepthMode.AUTOMATIC)
                            s.configure(
                                Config(s).apply {
                                    focusMode = Config.FocusMode.AUTO
                                    planeFindingMode = Config.PlaneFindingMode.HORIZONTAL_AND_VERTICAL
                                    updateMode = Config.UpdateMode.LATEST_CAMERA_IMAGE
                                    depthMode = if (depth) Config.DepthMode.AUTOMATIC else Config.DepthMode.DISABLED
                                },
                            )
                            onDepth(depth)
                            sessionRef.set(s)
                        } catch (e: Exception) {
                            onError(
                                when (e) {
                                    is UnavailableArcoreNotInstalledException, is UnavailableUserDeclinedInstallationException ->
                                        "Instala \"Servicios de Google Play para RA\" desde Play Store para usar esta función."
                                    is UnavailableApkTooOldException -> "Actualiza \"Servicios de Google Play para RA\" desde Play Store."
                                    is UnavailableSdkTooOldException -> "Esta versión de la app necesita actualizarse."
                                    is UnavailableDeviceNotCompatibleException -> "Tu teléfono no es compatible con ARCore. Usa el escaneo por fotos."
                                    else -> "No se pudo iniciar ARCore: ${e.message ?: e.javaClass.simpleName}"
                                },
                            )
                            return@LifecycleEventObserver
                        }
                    }
                    try {
                        sessionRef.get()?.resume()
                        glView.onResume()
                    } catch (e: CameraNotAvailableException) {
                        onError("La cámara está ocupada por otra app. Ciérrala e inténtalo de nuevo.")
                        sessionRef.getAndSet(null)?.close()
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    glView.onPause()
                    sessionRef.get()?.pause()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glView.onPause()
            sessionRef.getAndSet(null)?.let { it.pause(); it.close() }
        }
    }
    AndroidView({ glView }, modifier)
    return handle
}

class ArHandle {
    internal var renderer: ArRenderer? = null

    /** Pide marcar el punto bajo la mira central en el siguiente cuadro. */
    fun requestPoint() { renderer?.addPointRequested?.set(true) }
}

@Suppress("DEPRECATION")
private fun displayRotation(context: Context): Int =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        context.findActivity()?.display?.rotation ?: Surface.ROTATION_0
    } else {
        (context.getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.rotation
    }
