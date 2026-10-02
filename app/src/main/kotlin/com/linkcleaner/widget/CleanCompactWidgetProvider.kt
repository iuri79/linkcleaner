package com.linkcleaner.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context

/**
 * Home screen widget, 1x1: the app icon alone, for people who just want the tap. The outcome of
 * the clean is reported as a toast instead of a label.
 */
class CleanCompactWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        for (widgetId in appWidgetIds) {
            appWidgetManager.updateAppWidget(widgetId, Widgets.compactViews(context))
        }
    }
}