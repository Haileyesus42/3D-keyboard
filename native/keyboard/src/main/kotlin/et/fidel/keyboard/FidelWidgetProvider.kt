package et.fidel.keyboard

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import et.fidel.engine.EthiopianCalendar
import et.fidel.engine.EthiopianDateFormat
import et.fidel.engine.EthiopianDateFormatter
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class FidelWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { updateWidget(context, appWidgetManager, it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> updateAll(context)
        }
    }

    private fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, FidelWidgetProvider::class.java))
        ids.forEach { updateWidget(context, manager, it) }
    }

    private fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
        val today = EthiopianCalendar.today()
        val views = RemoteViews(context.packageName, R.layout.widget_fidel)
        views.setTextViewText(
            R.id.widget_ethiopian_date,
            "${EthiopianDateFormatter.short(today, EthiopianDateFormat.GEEZ_NUMERALS)} · ${today.weekdayName()}",
        )
        views.setTextViewText(
            R.id.widget_gregorian_date,
            LocalDate.now().format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)),
        )
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
        if (launch != null) {
            val pending = PendingIntent.getActivity(
                context,
                0,
                launch,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, pending)
        }
        manager.updateAppWidget(widgetId, views)
    }
}
