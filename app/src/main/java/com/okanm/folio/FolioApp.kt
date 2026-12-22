package com.okanm.folio

import android.app.Application
import com.okanm.folio.data.SampleData
import com.okanm.folio.data.account.AccountStore
import com.okanm.folio.di.AppScope
import com.okanm.folio.docs.ImportCleaner
import com.okanm.folio.focus.FocusNotifications
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class FolioApp : Application() {
    @Inject lateinit var sampleData: SampleData

    @Inject lateinit var importCleaner: ImportCleaner

    @Inject @AppScope
    lateinit var appScope: CoroutineScope

    @Inject lateinit var accounts: AccountStore

    @Inject lateinit var reminders: com.okanm.folio.reminders.ReminderScheduler

    override fun onCreate() {
        super.onCreate()
        FocusNotifications.createChannels(this)
        com.okanm.folio.reminders.ReminderChannels.create(this)
        // İlk açılışta örnek içerik (bir kez); sonra kullanıcı Profil'den silebilir.
        // Oturum kapalıyken (misafir) veri katmanına dokunma.
        if (accounts.dataKey == AccountStore.GUEST) {
            reminders.cancelAll()
            return
        }
        // Vakti gelen görev ve etkinlikler için alarmları kur ve güncel tut.
        reminders.start()
        appScope.launch {
            sampleData.seedIfNeeded()
            // Nota eklenmeyen içe aktarma dosyalarını temizle.
            runCatching { importCleaner.clean() }
        }
    }
}
