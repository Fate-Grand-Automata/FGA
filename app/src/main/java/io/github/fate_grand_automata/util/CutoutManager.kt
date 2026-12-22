package io.github.fate_grand_automata.util

import android.app.Activity
import android.os.Build
import android.view.Surface
import io.github.fate_grand_automata.prefs.core.GameAreaMode
import io.github.fate_grand_automata.prefs.core.PrefsCore
import io.github.lib_automata.Region
import io.github.lib_automata.Size
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CutoutManager @Inject constructor(private val display: DisplayHelper, private val prefsCore: PrefsCore) {
    private data class Cutout(val L: Int = 0, val T: Int = 0, val R: Int = 0, val B: Int = 0) {
        companion object {
            val NoCutouts = Cutout()
        }
    }

    private var cutoutFound = false
    private var cutoutValue = Cutout.NoCutouts

    fun applyCutout(activity: Activity) {
        if (cutoutFound) {
            return
        }

        // Android P added support for display cutouts
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            cutoutFound = true
            return
        }

        val displayCutout = activity.window.decorView.rootWindowInsets.displayCutout
        if (displayCutout == null) {
            cutoutFound = true
            return
        }

        val cutout = Cutout(
            displayCutout.safeInsetLeft,
            displayCutout.safeInsetTop,
            displayCutout.safeInsetRight,
            displayCutout.safeInsetBottom,
        )

        // Check if there is a cutout
        if (cutout != Cutout.NoCutouts) {
            val rotation = display.rotation

            // Store the cutout for Portrait orientation of device
            val (l, t, r, b) = cutout
            cutoutValue = when (rotation) {
                Surface.ROTATION_90 -> Cutout(b, l, t, r)
                Surface.ROTATION_180 -> Cutout(r, b, l, t)
                Surface.ROTATION_270 -> Cutout(t, r, b, l)
                else -> cutout
            }
        }

        cutoutFound = true
        Timber.d("Detected display cutout: $cutoutValue")
    }

    private fun getScreenSize(): Size {
        val metrics = display.metrics

        return Size(metrics.widthPixels, metrics.heightPixels)
    }

    fun getCutoutAppliedRegion(): Region {
        val (w, h) = getScreenSize()

        return when (prefsCore.gameAreaMode.get()) {
            GameAreaMode.Default -> Region(0, 0, w, h)

            GameAreaMode.Duo -> Region(192, 0, 2400, h)

            GameAreaMode.Custom -> {
                val l = prefsCore.gameOffsetLeft.get()
                val t = prefsCore.gameOffsetTop.get()
                val r = prefsCore.gameOffsetRight.get()
                val b = prefsCore.gameOffsetBottom.get()

                // if the camera is on the right, use the right offset as x
                val x = if (display.rotation == Surface.ROTATION_270) r else l
                val width = w - l - r
                val height = h - t - b

                if (width <= 0 || height <= 0) {
                    Timber.w("Custom game area offsets are larger than the screen, using the full screen")
                    Region(0, 0, w, h)
                } else {
                    Region(x, t, width, height)
                }
            }
        }
    }
}
