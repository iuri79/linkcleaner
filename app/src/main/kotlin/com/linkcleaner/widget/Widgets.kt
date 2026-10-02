package com.linkcleaner.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.Toast
import com.linkcleaner.CleanClipboardActivity
import com.linkcleaner.R
import com.linkcleaner.clipboard.CleanOutcome

/**
 * Shared plumbing for both widget sizes: the views they are made of, and how they report the
 * outcome of a clean.
 */
object Widgets {

    fun largeViews(context: Context, status: String): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_clean).apply {
            setTextViewText(R.id.widget_status, status)
            setOnClickPendingIntent(R.id.widget_root, cleanPendingIntent(context))
        }

    fun compactViews(context: Context): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_clean_compact).apply {
            setOnClickPendingIntent(R.id.widget_root, cleanPendingIntent(context))
        }

    /** Puts every placed widget back to idle. */
    fun resetAll(context: Context) = updateAll(context, context.getString(R.string.widget_label))

    /** Reports [outcome] as a toast and on the 2x2 widget. */
    fun report(context: Context, outcome: CleanOutcome) {
        val message: String
        val status: String
        when (outcome) {
            is CleanOutcome.Cleaned -> {
                val links = outcome.sanitizedLinks
                message = context.resources.getQuantityString(R.plurals.cleaned_links, links, links)
                status = context.getString(R.string.widget_status_cleaned)
            }

            CleanOutcome.AlreadyClean -> {
                message = context.getString(R.string.snackbar_nothing_to_clean)
                status = context.getString(R.string.widget_status_nothing_to_clean)
            }

            CleanOutcome.Empty -> {
                message = context.getString(R.string.snackbar_clipboard_empty)
                status = context.getString(R.string.widget_status_clipboard_empty)
            }

            CleanOutcome.Denied -> {
                message = context.getString(R.string.snackbar_clipboard_denied)
                status = context.getString(R.string.widget_status_clipboard_denied)
            }
        }
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        updateAll(context, status)
    }

    private fun updateAll(context: Context, status: String) {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val largeIds = appWidgetManager.getAppWidgetIds(
            ComponentName(context, CleanWidgetProvider::class.java)
        )
        for (widgetId in largeIds) {
            appWidgetManager.updateAppWidget(widgetId, largeViews(context, status))
        }

        val compactIds = appWidgetManager.getAppWidgetIds(
            ComponentName(context, CleanCompactWidgetProvider::class.java)
        )
        for (widgetId in compactIds) {
            appWidgetManager.updateAppWidget(widgetId, compactViews(context))
        }
    }

    private fun cleanPendingIntent(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            0,
            Intent(context, CleanClipboardActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
}