package com.okanm.folio

import android.app.Application
import com.okanm.folio.data.SampleData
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

    override fun onCreate() {
        super.onCreate()
        FocusNotifications.createChannels(this)
        // İlk açılışta örnek içerik (bir kez); sonra kullanıcı Profil'den silebilir.
        appScope.launch {
            sampleData.seedIfNeeded()
            // Nota eklenmeyen içe aktarma dosyalarını temizle.
            runCatching { importCleaner.clean() }
        }
    }
}
