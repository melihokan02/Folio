package com.okanm.folio.docs

import android.content.Context
import com.okanm.folio.data.local.FolioDatabase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * İçe aktarılan belgelerin görselleri `files/imports/<belge>/` altında tutulur.
 * Yalnızca görüntülenip nota eklenmeyen (ya da notu silinen) belgelerin klasörleri
 * hiçbir not bloğunca kullanılmaz; uygulama açılışında bunlar silinir.
 * Son bir saat içinde oluşturulan klasörlere dokunulmaz (o an açık bir okuyucu olabilir).
 */
@Singleton
class ImportCleaner @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: FolioDatabase,
    private val accounts: com.okanm.folio.data.account.AccountStore,
) {
    suspend fun clean(now: Long = System.currentTimeMillis()): Int = withContext(Dispatchers.IO) {
        val root = accounts.importsDir()
        val dirs = root.listFiles { f -> f.isDirectory } ?: return@withContext 0
        val used = db.notes().observeAll().first()
            .flatMap { n -> n.blocks.mapNotNull { it.src } }
            .mapNotNull { src -> File(src).parentFile?.absolutePath }
            .toSet()
        unusedDirs(dirs.map { it.absolutePath to it.lastModified() }, used, now)
            .count { File(it).deleteRecursively() }
    }

    companion object {
        private const val GraceMs = 60 * 60 * 1000L

        /** Saf seçim mantığı (birim testli): kullanılmayan ve bekleme süresi geçmiş klasörler. */
        fun unusedDirs(dirs: List<Pair<String, Long>>, used: Set<String>, now: Long): List<String> =
            dirs.filter { (path, modified) -> path !in used && now - modified > GraceMs }.map { it.first }
    }
}
