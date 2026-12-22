package com.okanm.folio.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationChannelGroup
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.okanm.folio.MainActivity
import com.okanm.folio.R
import com.okanm.folio.data.AgendaRepository
import com.okanm.folio.data.TaskRepository
import com.okanm.folio.data.TimeProvider
import com.okanm.folio.data.account.AccountStore
import com.okanm.folio.di.AppScope
import com.okanm.folio.domain.model.Kind
import com.okanm.folio.domain.model.Priority
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/*
 * Ajanda hatırlatıcıları.
 *
 * Her kategori (Ders, Çalışma, Kişisel, Teslim) bir bildirim grubu, her öncelik
 * (Yüksek, Orta, Düşük) o grupta ayrı bir kanal: kullanıcı sistem ayarlarından
 * örn. "Kişisel · Düşük" bildirimlerini tek başına susturabilir.
 *
 *  Yüksek: 15 dk önce bir ön uyarı + vaktinde; sesli, titreşimli, ekranda belirir.
 *  Orta:   vaktinde; sesli.
 *  Düşük:  vaktinde; sessiz, yalnızca bildirim çekmecesinde.
 *  Ajanda etkinlikleri (dersler vb.) 10 dk önce kategorisinin "Orta" kanalından gelir.
 */

/** Bir hatırlatmanın kimliği ve içeriği; alarmın içinde taşınır. */
data class Reminder(
    val key: String,
    val itemId: String,
    val isTask: Boolean,
    val title: String,
    val kind: Kind,
    val priority: Priority,
    val at: Long,
    val startAt: Long,
    val leadMin: Int,
    val durationMin: Int,
)

object ReminderChannels {
    fun id(kind: Kind, p: Priority) = "rem_${kind.name.lowercase()}_${p.name.lowercase()}"
    private fun group(kind: Kind) = "rem_${kind.name.lowercase()}"

    /** Kategori rengi (bildirim vurgusu ve LED). */
    fun color(kind: Kind): Int = when (kind) {
        Kind.Lecture -> 0xFF8B6CD9.toInt()
        Kind.Study -> 0xFF1E8A6E.toInt()
        Kind.Personal -> 0xFFE0507A.toInt()
        Kind.Deadline -> 0xFFD99A26.toInt()
    }

    /** Kategoriye özgü titreşim ritmi: her türü telefona bakmadan ayırt etmek için. */
    private fun vibration(kind: Kind, p: Priority): LongArray {
        val base = when (kind) {
            Kind.Lecture -> longArrayOf(0, 180, 120, 180)
            Kind.Study -> longArrayOf(0, 300)
            Kind.Personal -> longArrayOf(0, 90, 90, 90, 90, 90)
            Kind.Deadline -> longArrayOf(0, 500, 150, 500)
        }
        return if (p == Priority.High) base + longArrayOf(250) + base.drop(1) else base
    }

    fun create(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        Kind.entries.forEach { kind ->
            nm.createNotificationChannelGroup(NotificationChannelGroup(group(kind), "Ajanda · ${kind.label}"))
            Priority.entries.forEach { p ->
                val importance = when (p) {
                    Priority.High -> NotificationManager.IMPORTANCE_HIGH
                    Priority.Medium -> NotificationManager.IMPORTANCE_DEFAULT
                    Priority.Low -> NotificationManager.IMPORTANCE_LOW
                }
                nm.createNotificationChannel(
                    NotificationChannel(id(kind, p), "${kind.label} · ${p.label} öncelik", importance).apply {
                        group = group(kind)
                        description = when (p) {
                            Priority.High -> "15 dk önce ön uyarı ve vaktinde; sesli ve ekranda"
                            Priority.Medium -> "Vakti geldiğinde sesli hatırlatma"
                            Priority.Low -> "Vakti geldiğinde sessiz hatırlatma"
                        }
                        enableLights(true)
                        lightColor = color(kind)
                        if (p != Priority.Low) {
                            enableVibration(true)
                            vibrationPattern = vibration(kind, p)
                            setSound(
                                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT).build(),
                            )
                        } else {
                            enableVibration(false)
                            setSound(null, null)
                        }
                    },
                )
            }
        }
    }
}

/** Görev/etkinlik listesinden kurulacak hatırlatmaları hesaplar (saf; birim testli). */
object ReminderPlan {
    const val HighLeadMin = 15
    const val EventLeadMin = 10

    data class Item(
        val id: String, val isTask: Boolean, val title: String, val kind: Kind, val priority: Priority?,
        val date: LocalDate, val startMin: Int, val durationMin: Int,
    )

    fun build(items: List<Item>, now: Long, zone: ZoneId, horizonDays: Long = 14): List<Reminder> {
        val limit = now + horizonDays * 86_400_000L
        return items.flatMap { item ->
            val start = item.date.atStartOfDay(zone).plusMinutes(item.startMin.toLong()).toInstant().toEpochMilli()
            val p = item.priority ?: Priority.Medium
            val leads = when {
                !item.isTask -> listOf(EventLeadMin)
                p == Priority.High -> listOf(HighLeadMin, 0)
                else -> listOf(0)
            }
            leads.map { lead ->
                Reminder(
                    key = "${if (item.isTask) "t" else "e"}:${item.id}:$lead",
                    itemId = item.id, isTask = item.isTask, title = item.title, kind = item.kind,
                    priority = if (item.isTask) p else Priority.Medium,
                    at = start - lead * 60_000L, startAt = start, leadMin = lead, durationMin = item.durationMin,
                )
            }
        }.filter { it.at > now && it.at <= limit }
    }
}

/**
 * Hatırlatmaları güncel tutar: görevler ya da etkinlikler değiştikçe alarmları
 * yeniden kurar, artık geçerli olmayanları (silinen, tamamlanan, başka hesabınkiler) iptal eder.
 */
@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val tasks: TaskRepository,
    private val agenda: AgendaRepository,
    private val time: TimeProvider,
    @AppScope private val scope: CoroutineScope,
) {
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val prefs = context.getSharedPreferences("folio_reminders", Context.MODE_PRIVATE)
    private var started = false

    @OptIn(FlowPreview::class)
    fun start() {
        if (started) return
        started = true
        val today = time.today()
        scope.launch {
            combine(tasks.tasks, agenda.events(today.minusDays(1), today.plusDays(15))) { t, e ->
                t.filter { !it.done && it.isScheduled }.map {
                    ReminderPlan.Item(it.id, true, it.title, it.kind, it.priority, it.date!!, it.startMin!!, it.mins)
                } + e.map {
                    ReminderPlan.Item(it.id, false, it.title, it.kind, null, it.date, it.startMin, it.endMin - it.startMin)
                }
            }.debounce(400).collect { items ->
                sync(ReminderPlan.build(items, System.currentTimeMillis(), ZoneId.systemDefault()))
            }
        }
    }

    /** Oturum kapanınca: bu cihazdaki tüm hatırlatmaları kaldırır. */
    fun cancelAll() = sync(emptyList())

    @Synchronized
    private fun sync(wanted: List<Reminder>) {
        val old = prefs.getStringSet(K_KEYS, emptySet()).orEmpty()
        val keep = wanted.map { it.key }.toSet()
        (old - keep).forEach { alarms.cancel(pending(context, it, null)) }
        wanted.forEach { set(it) }
        prefs.edit().putStringSet(K_KEYS, keep).apply()
    }

    private fun set(r: Reminder) {
        val pi = pending(context, r.key, r)
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()
        if (exact) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, r.at, pi)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, r.at, pi)
        }
    }

    /** Bildirimdeki "10 dk ertele": aynı hatırlatmayı 10 dk sonraya kurar. */
    fun snooze(r: Reminder, mins: Int = 10) {
        val again = r.copy(key = r.key + ":z", at = System.currentTimeMillis() + mins * 60_000L, leadMin = 0)
        set(again)
    }

    companion object {
        private const val K_KEYS = "keys"
        const val ACTION_FIRE = "com.okanm.folio.reminder.FIRE"
        const val ACTION_DONE = "com.okanm.folio.reminder.DONE"
        const val ACTION_SNOOZE = "com.okanm.folio.reminder.SNOOZE"

        fun pending(context: Context, key: String, r: Reminder?, action: String = ACTION_FIRE): PendingIntent {
            val intent = Intent(context, ReminderReceiver::class.java)
                .setAction(action)
                .setData(Uri.parse("folio://reminder/${Uri.encode(key)}"))
            r?.let { intent.putExtras(it.toBundle()) }
            return PendingIntent.getBroadcast(
                context, (action + key).hashCode(), intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        }
    }
}

private fun Reminder.toBundle() = android.os.Bundle().apply {
    putString("key", key); putString("id", itemId); putBoolean("task", isTask); putString("title", title)
    putString("kind", kind.name); putString("prio", priority.name); putLong("at", at); putLong("start", startAt)
    putInt("lead", leadMin); putInt("dur", durationMin)
}

private fun Intent.toReminder(): Reminder? {
    val key = getStringExtra("key") ?: return null
    return Reminder(
        key, getStringExtra("id") ?: return null, getBooleanExtra("task", true), getStringExtra("title").orEmpty(),
        runCatching { Kind.valueOf(getStringExtra("kind")!!) }.getOrDefault(Kind.Study),
        runCatching { Priority.valueOf(getStringExtra("prio")!!) }.getOrDefault(Priority.Medium),
        getLongExtra("at", 0), getLongExtra("start", 0), getIntExtra("lead", 0), getIntExtra("dur", 0),
    )
}

/** Alarm çalınca bildirimi gösterir; "Tamamlandı" ve "Ertele" düğmelerini işler. */
@AndroidEntryPoint
class ReminderReceiver : BroadcastReceiver() {
    @Inject lateinit var tasks: TaskRepository
    @Inject lateinit var scheduler: ReminderScheduler
    @Inject lateinit var accounts: AccountStore
    @Inject @AppScope lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED,
            -> {
                // Uygulama süreci açıldı; FolioApp zamanlayıcıyı başlatıp alarmları yeniden kurar.
                return
            }
        }
        // Oturum kapalıysa hatırlatma yok.
        if (accounts.dataKey == AccountStore.GUEST || accounts.activeId.value == null) return
        val r = intent.toReminder() ?: return
        val nm = NotificationManagerCompat.from(context)
        val notifId = r.itemId.hashCode()
        when (intent.action) {
            ReminderScheduler.ACTION_DONE -> {
                nm.cancel(notifId)
                val pending = goAsync()
                scope.launch {
                    runCatching { tasks.update(r.itemId) { it.copy(done = true) } }
                    pending.finish()
                }
            }
            ReminderScheduler.ACTION_SNOOZE -> {
                nm.cancel(notifId)
                scheduler.snooze(r)
            }
            else -> show(context, r, notifId)
        }
    }

    private fun show(context: Context, r: Reminder, id: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val zone = ZoneId.systemDefault()
        val start = Instant.ofEpochMilli(r.startAt).atZone(zone).toLocalTime()
        val end = start.plusMinutes(r.durationMin.toLong())
        val span = "%02d:%02d".format(start.hour, start.minute) +
            if (r.durationMin > 0) "–%02d:%02d".format(end.hour, end.minute) else ""

        val title = when {
            !r.isTask -> "${r.kind.label} · ${r.leadMin} dk sonra"
            r.leadMin > 0 -> "${r.kind.label} · ${r.leadMin} dk kaldı"
            r.priority == Priority.High -> "${r.kind.label} · şimdi, öncelikli"
            else -> "${r.kind.label} · vakti geldi"
        }
        val text = when {
            !r.isTask -> "${r.title} · $span"
            r.kind == Kind.Deadline -> "${r.title} · teslim $span"
            r.leadMin > 0 -> "${r.title} · $span başlıyor"
            else -> "${r.title} · $span"
        }
        val sub = when (r.priority) {
            Priority.High -> "Yüksek öncelik"
            Priority.Medium -> "Orta öncelik"
            Priority.Low -> "Düşük öncelik"
        }
        val open = PendingIntent.getActivity(
            context, id,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra(MainActivity.EXTRA_TAB, "agenda"),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val b = NotificationCompat.Builder(context, ReminderChannels.id(r.kind, r.priority))
            .setSmallIcon(R.drawable.ic_stat_task)
            .setColor(ReminderChannels.color(r.kind))
            .setContentTitle(title)
            .setContentText(text)
            .setSubText(if (r.isTask) sub else "Etkinlik")
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setWhen(r.startAt)
            .setShowWhen(true)
            .setAutoCancel(true)
            .setContentIntent(open)
            .setCategory(if (r.kind == Kind.Deadline || r.priority == Priority.High) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_REMINDER)
            .setPriority(
                when (r.priority) {
                    Priority.High -> NotificationCompat.PRIORITY_HIGH
                    Priority.Medium -> NotificationCompat.PRIORITY_DEFAULT
                    Priority.Low -> NotificationCompat.PRIORITY_LOW
                },
            )
            .setGroup("folio_${r.kind.name}")
        if (r.isTask) {
            b.addAction(0, "Tamamlandı", ReminderScheduler.pending(context, r.key, r, ReminderScheduler.ACTION_DONE))
        }
        b.addAction(0, "10 dk ertele", ReminderScheduler.pending(context, r.key, r, ReminderScheduler.ACTION_SNOOZE))
        NotificationManagerCompat.from(context).notify(id, b.build())
    }
}
