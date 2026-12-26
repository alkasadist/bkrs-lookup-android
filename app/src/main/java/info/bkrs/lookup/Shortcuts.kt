package info.bkrs.lookup

import android.app.*
import android.appwidget.*
import android.content.*
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.RemoteViews

const val SEARCH = "info.bkrs.lookup.SEARCH"
const val CAMERA = "info.bkrs.lookup.CAMERA"

private fun Context.lookup(action: String = SEARCH) =
    Intent(this, MainActivity::class.java).setAction(action)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)

private fun Context.openLookup(action: String = SEARCH) = PendingIntent.getActivity(
    this, 0, lookup(action), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
)

abstract class Widget(private val layout: Int) : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val views = RemoteViews(context.packageName, layout)
        views.setOnClickPendingIntent(R.id.open, context.openLookup())
        if (layout == R.layout.search) {
            views.setOnClickPendingIntent(R.id.camera, context.openLookup(CAMERA))
        }
        manager.updateAppWidget(ids, views)
    }
}

class CompactWidget : Widget(R.layout.compact)
class SearchWidget : Widget(R.layout.search)

class LookupTile : TileService() {
    override fun onStartListening() {
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            updateTile()
        }
    }

    // The PendingIntent overload is available only on Android 14+.
    @android.annotation.SuppressLint("StartActivityAndCollapseDeprecated")
    @Suppress("DEPRECATION")
    override fun onClick() {
        if (Build.VERSION.SDK_INT >= 34) startActivityAndCollapse(openLookup())
        else startActivityAndCollapse(lookup())
    }
}

object ShortcutNotification {
    const val CHANNEL = "lookup"
    private const val ID = 1

    fun enabled(context: Context) =
        context.getSharedPreferences("settings", 0).getBoolean("notification", true)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences("settings", 0).edit().putBoolean("notification", enabled).apply()
        refresh(context)
    }

    fun refresh(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Быстрый поиск", NotificationManager.IMPORTANCE_LOW)
        )
        if (!enabled(context) || !manager.areNotificationsEnabled()) {
            manager.cancel(ID)
            return
        }
        val notification = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.book)
            .setContentTitle("BKRS Lookup")
            .setContentText("Нажмите, чтобы найти слово")
            .setContentIntent(context.openLookup())
            .setOngoing(true).setShowWhen(false).setOnlyAlertOnce(true)
            .build()
        manager.notify(ID, notification)
    }
}

class RestoreNotification : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            ShortcutNotification.refresh(context)
        }
    }
}
