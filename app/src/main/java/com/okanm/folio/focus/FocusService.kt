package com.okanm.folio.focus

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.okanm.folio.MainActivity
import com.okanm.folio.R
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Zamanlayıcı çalışırken uygulamayı ayakta tutan ön plan servisi.
 * Geri sayımlı kalıcı bildirim gösterir; zamanlayıcı durunca kendini kapatır.
 */
@AndroidEntryPoint
class FocusService : LifecycleService() {
    @Inject lateinit var timer: FocusTimer

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_TOGGLE -> timer.toggle()
            ACTION_STOP -> timer.reset()
        }
        val s = timer.state.value
        ServiceCompat.startForeground(
            this, FocusNotifications.ONGOING_ID, FocusNotifications.ongoing(this, s),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0,
        )
        if (!observing) {
            observing = true
            lifecycleScope.launch {
                timer.state.collect { st ->
                    if (!st.running && st.pausedLeftSec == st.totalSec) {
                        // Sıfırlandı ya da süre doldu: servis kapanır.
                        ServiceCompat.stopForeground(this@FocusService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    } else {
                        FocusNotifications.notify(this@FocusService, FocusNotifications.ONGOING_ID, FocusNotifications.ongoing(this@FocusService, st))
                    }
                }
            }
        }
        return START_NOT_STICKY
    }

    private var observing = false

    companion object {
        const val ACTION_TOGGLE = "com.okanm.folio.focus.TOGGLE"
        const val ACTION_STOP = "com.okanm.folio.focus.STOP"
    }
}

object FocusNotifications {
    const val ONGOING_ID = 41
    private const val DONE_ID = 42
    private const val CH_TIMER = "focus_timer"
    private const val CH_DONE = "focus_done"

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CH_TIMER, "Odak zamanlayıcısı", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Çalışan pomodoro sayacı"
                setShowBadge(false)
            },
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_DONE, "Oturum bitişi", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Odak ve mola süresi dolduğunda"
            },
        )
    }

    private fun openApp(context: Context) = PendingIntent.getActivity(
        context, 0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra(MainActivity.EXTRA_TAB, "focus"),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun serviceAction(context: Context, action: String, code: Int) = PendingIntent.getService(
        context, code, Intent(context, FocusService::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    fun ongoing(context: Context, s: TimerState) = NotificationCompat.Builder(context, CH_TIMER)
        .setSmallIcon(R.drawable.ic_stat_focus)
        .setContentTitle(if (s.mode == FocusMode.Focus) "Odaklanıyorsun" else s.mode.label)
        .setContentText(
            if (s.running) "Bitişe kalan süre" else "Duraklatıldı · %02d:%02d kaldı".format(s.pausedLeftSec / 60, s.pausedLeftSec % 60),
        )
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setSilent(true)
        .setCategory(NotificationCompat.CATEGORY_PROGRESS)
        .setContentIntent(openApp(context))
        .apply {
            s.endAt?.let {
                setWhen(it)
                setUsesChronometer(true)
                setChronometerCountDown(true)
                setShowWhen(true)
            } ?: setShowWhen(false)
        }
        .addAction(0, if (s.running) "Duraklat" else "Devam et", serviceAction(context, FocusService.ACTION_TOGGLE, 1))
        .addAction(0, "Durdur", serviceAction(context, FocusService.ACTION_STOP, 2))
        .build()

    fun finished(context: Context, title: String, text: String) {
        notify(
            context, DONE_ID,
            NotificationCompat.Builder(context, CH_DONE)
                .setSmallIcon(R.drawable.ic_stat_focus)
                .setContentTitle(title)
                .setContentText(text)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setContentIntent(openApp(context))
                .build(),
        )
    }

    fun notify(context: Context, id: Int, n: android.app.Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        NotificationManagerCompat.from(context).notify(id, n)
    }
}
