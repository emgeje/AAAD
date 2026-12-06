package app.aainstaller

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext

object Downloader {

    /** Letölti a fájlt; a [progress] 0..100 közötti értéket kap (-1, ha a méret ismeretlen). */
    suspend fun download(url: String, target: File, progress: (Int) -> Unit) = withContext(Dispatchers.IO) {
        target.parentFile?.mkdirs()
        val tmp = File(target.path + ".part")
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 15_000
            conn.readTimeout = 30_000
            conn.instanceFollowRedirects = true
            conn.setRequestProperty("User-Agent", "AAInstaller")
            if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                throw IOException("Letöltési hiba (${conn.responseCode})")
            }
            val total = conn.contentLengthLong
            conn.inputStream.use { input ->
                tmp.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    var done = 0L
                    var last = -2
                    while (true) {
                        coroutineContext.ensureActive()
                        val r = input.read(buf)
                        if (r < 0) break
                        out.write(buf, 0, r)
                        done += r
                        val p = if (total > 0) (done * 100 / total).toInt() else -1
                        if (p != last) {
                            last = p
                            withContext(Dispatchers.Main) { progress(p) }
                        }
                    }
                }
            }
            if (!tmp.renameTo(target)) throw IOException("Nem sikerült menteni: ${target.name}")
        } finally {
            conn.disconnect()
            tmp.delete()
        }
    }
}
