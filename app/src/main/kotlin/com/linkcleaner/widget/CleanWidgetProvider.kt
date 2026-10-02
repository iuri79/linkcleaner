package com.linkcleaner.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import com.linkcleaner.R

/**
 * Home screen widget, 2x2: the app icon plus the outcome of the last clean. A single tap cleans the
 * clipboard without showing the app.
 */
class CleanWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val status = context.getString(R.string.widget_label)
        for (widgetId in appWidgetIds) {
            appWidgetManager.updateAppWidget(widgetId, Widgets.largeViews(context, status))
        }
    }
}