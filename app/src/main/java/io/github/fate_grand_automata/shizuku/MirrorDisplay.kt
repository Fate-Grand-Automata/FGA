package io.github.fate_grand_automata.shizuku

import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.os.Build
import android.os.IBinder
import android.util.Log
import android.view.Display
import android.view.Surface
import android.view.SurfaceControl
import java.lang.reflect.Method

/**
 * Mirrors the default display into a [Surface] through hidden APIs that the shell user may call.
 *
 * Runs in [ShizukuUserService]'s process. Which API works depends on the Android version, so
 * [create] tries them in the same order as scrcpy.
 */
class MirrorDisplay private constructor(private val onRelease: () -> Unit) {
    fun release() = onRelease()

    companion object {
        /** Timber isn't set up in the Shizuku process, so it logs to logcat directly. */
        const val LOG_TAG = "FGA-Shizuku"

        private const val DISPLAY_NAME = "FGA"

        /**
         * Starts mirroring into [surface], scaled to [width] x [height].
         *
         * @throws Exception if no mirroring API works on this Android version
         */
        fun create(surface: Surface, width: Int, height: Int): MirrorDisplay = try {
            val display = createWithDisplayManager(surface, width, height)
            Log.i(LOG_TAG, "Mirroring the screen with DisplayManager")

            MirrorDisplay(display::release)
        } catch (e: Exception) {
            Log.w(LOG_TAG, "DisplayManager mirroring failed, trying SurfaceControl", e)

            val token = createWithSurfaceControl(surface, width, height)
            Log.i(LOG_TAG, "Mirroring the screen with SurfaceControl")

            MirrorDisplay { destroyDisplay(token) }
        }

        private fun createWithDisplayManager(surface: Surface, width: Int, height: Int): VirtualDisplay {
            val createVirtualDisplay = DisplayManager::class.java.getMethod(
                "createVirtualDisplay",
                String::class.java,
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                Surface::class.java,
            )

            // Hidden static method; the 4th argument is the display to mirror
            return createVirtualDisplay.invoke(
                null,
                DISPLAY_NAME,
                width,
                height,
                Display.DEFAULT_DISPLAY,
                surface,
            ) as VirtualDisplay
        }

        private fun createWithSurfaceControl(surface: Surface, width: Int, height: Int): IBinder {
            val displayInfo = defaultDisplayInfo()
            fun intField(name: String) = displayInfo.javaClass.getDeclaredField(name).getInt(displayInfo)

            val screen = Rect(0, 0, intField("logicalWidth"), intField("logicalHeight"))
            val layerStack = intField("layerStack")

            // Since Android 12, the shell user may no longer create secure displays
            val secure = Build.VERSION.SDK_INT < Build.VERSION_CODES.S

            val token = surfaceControlMethod("createDisplay", String::class.java, Boolean::class.javaPrimitiveType)
                .invoke(null, DISPLAY_NAME, secure) as IBinder

            try {
                surfaceControlMethod("openTransaction").invoke(null)
                try {
                    surfaceControlMethod("setDisplaySurface", IBinder::class.java, Surface::class.java)
                        .invoke(null, token, surface)

                    surfaceControlMethod(
                        "setDisplayProjection",
                        IBinder::class.java,
                        Int::class.javaPrimitiveType,
                        Rect::class.java,
                        Rect::class.java,
                    ).invoke(null, token, 0, screen, Rect(0, 0, width, height))

                    surfaceControlMethod("setDisplayLayerStack", IBinder::class.java, Int::class.javaPrimitiveType)
                        .invoke(null, token, layerStack)
                } finally {
                    surfaceControlMethod("closeTransaction").invoke(null)
                }
            } catch (e: Throwable) {
                // Otherwise the half-set-up display lives on until the Shizuku process exits
                runCatching { destroyDisplay(token) }
                    .onFailure { e.addSuppressed(it) }
                throw e
            }

            return token
        }

        private fun destroyDisplay(token: IBinder) {
            surfaceControlMethod("destroyDisplay", IBinder::class.java).invoke(null, token)
        }

        /**
         * The hidden `DisplayInfo` of the default display, which has its size and layer stack.
         */
        private fun defaultDisplayInfo(): Any {
            val displayManagerGlobal = Class.forName("android.hardware.display.DisplayManagerGlobal")
            val instance = displayManagerGlobal.getMethod("getInstance").invoke(null)

            return displayManagerGlobal.getMethod("getDisplayInfo", Int::class.javaPrimitiveType)
                .invoke(instance, Display.DEFAULT_DISPLAY)!!
        }

        private fun surfaceControlMethod(name: String, vararg parameterTypes: Class<*>?): Method =
            SurfaceControl::class.java.getMethod(name, *parameterTypes)
    }
}
