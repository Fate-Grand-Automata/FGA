package io.github.fate_grand_automata.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import kotlin.math.abs

@Suppress("DEPRECATION")
private fun matchesWidgetSize(bounds: Rect, options: Bundle, density: Float): Boolean {
    fun matches(width: Float, height: Float): Boolean {
        if (width <= 0 || height <= 0 || bounds.isEmpty) return false
        if (abs(bounds.width() - width * density) <= density &&
            abs(bounds.height() - height * density) <= density
        ) {
            return true
        }
        val hostScale = bounds.width() / width
        if (abs(hostScale - density) > density * 0.1f) return false
        return abs(bounds.height() - height * hostScale) <= hostScale
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val sizes = options.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES)
        if (!sizes.isNullOrEmpty()) return sizes.any { matches(it.width, it.height) }
    }
    return matches(
        options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH).toFloat(),
        options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT).toFloat(),
    ) || matches(
        options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).toFloat(),
        options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).toFloat(),
    )
}

internal fun isLoadingServiceWidget(context: Context, intent: Intent): Boolean {
    if (intent.action != Intent.ACTION_MAIN || !intent.hasCategory(Intent.CATEGORY_LAUNCHER)) return false
    val bounds = intent.sourceBounds ?: return false
    if (intent.`package` != null || intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return false
    val launcherFlags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
    if (intent.flags and launcherFlags != launcherFlags) return false
    val receiver = ComponentName(context, ServiceWidget::class.java)
    val manager = AppWidgetManager.getInstance(context)
    val ids = manager.getAppWidgetIds(receiver)
    val density = context.resources.displayMetrics.density
    return ids.any { matchesWidgetSize(bounds, manager.getAppWidgetOptions(it), density) }
}
