package io.github.fate_grand_automata.ui.highlight

import android.app.Service
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import dagger.hilt.android.scopes.ServiceScoped
import io.github.fate_grand_automata.prefs.core.PrefsCore
import io.github.fate_grand_automata.util.overlayType
import io.github.lib_automata.HighlightColor
import io.github.lib_automata.Region
import timber.log.Timber
import javax.inject.Inject

@ServiceScoped
class HighlightManager @Inject constructor(private val service: Service, private val prefsCore: PrefsCore) {
    private val regionsToHighlight = mutableMapOf<Region, HighlightColor>()
    private val windowManager = service.getSystemService(WindowManager::class.java)
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var highlightView: HighlightView? = null

    private val highlightLayoutParams = WindowManager.LayoutParams().apply {
        type = overlayType
        format = PixelFormat.TRANSLUCENT
        flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        width = WindowManager.LayoutParams.MATCH_PARENT
        height = WindowManager.LayoutParams.MATCH_PARENT

        // Android 12+ blocks touches to other apps under a full-screen overlay that is more opaque than this
        alpha = 0.8f

        // Regions are in screen coordinates, so the window has to start at the screen's corner
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            fitInsetsTypes = 0
        }
    }

    /**
     * Only attaches the overlay in debug mode.
     *
     * The pref is read here rather than watched, so toggling debug mode while the service
     * runs only takes effect after a restart.
     */
    fun show() {
        if (!prefsCore.debugMode.get() || highlightView != null) return

        val view = HighlightView(service, regionsToHighlight)

        try {
            windowManager.addView(view, highlightLayoutParams)
        } catch (e: Exception) {
            // Some OEM ROMs reject overlays for their own reasons. Debug highlights aren't worth a crash.
            Timber.w(e, "Failed to add the highlight overlay")
            return
        }

        highlightView = view
    }

    fun hide() {
        val view = highlightView ?: return
        highlightView = null

        runCatching { windowManager.removeView(view) }
            .onFailure { Timber.w(it, "Failed to remove the highlight overlay") }
    }

    /*
     * The map is kept up to date while the overlay is hidden too, since a highlight can end while
     * it is: a region left in the map would show up again the next time the overlay is shown.
     * HighlightView reads the map while drawing, so it is only changed on the main thread.
     */
    fun add(region: Region, color: HighlightColor) {
        mainHandler.post {
            regionsToHighlight[region] = color
            highlightView?.invalidate()
        }
    }

    fun remove(region: Region) {
        mainHandler.post {
            regionsToHighlight.remove(region)
            highlightView?.invalidate()
        }
    }
}
