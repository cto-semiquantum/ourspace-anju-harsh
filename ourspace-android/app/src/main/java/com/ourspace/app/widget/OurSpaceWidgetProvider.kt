package com.ourspace.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import com.ourspace.app.R

class OurSpaceWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val prefs = context.getSharedPreferences("ourspace_widget", Context.MODE_PRIVATE)
        val title = prefs.getString("latest_title", "ANJU × HARSH ♡") ?: "ANJU × HARSH ♡"
        val subtitle = prefs.getString("latest_subtitle", "Open app to share a memory") ?: "Open app to share a memory"

        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_ourspace).apply {
                setTextViewText(R.id.widget_title, title)
                setTextViewText(R.id.widget_subtitle, subtitle)
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    companion object {
        fun updateLatestMemory(context: Context, uploaderName: String, caption: String) {
            val prefs = context.getSharedPreferences("ourspace_widget", Context.MODE_PRIVATE)
            prefs.edit()
                .putString("latest_title", "ANJU × HARSH ♡ • $uploaderName")
                .putString("latest_subtitle", caption.ifBlank { "Shared a new memory ❤️" })
                .apply()

            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, OurSpaceWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                OurSpaceWidgetProvider().onUpdate(context, manager, ids)
            }
        }
    }
}
