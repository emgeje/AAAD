package app.aainstaller

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseAsset(val name: String, val url: String, val size: Long)
data class Release(val tag: String, val assets: List<ReleaseAsset>)

object GitHubReleases {

    suspend fun latest(repo: String): Release = withContext(Dispatchers.IO) {
        val conn = URL("https://api.github.com/repos/$repo/releases/latest")
            .openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 15_000
            conn.readTimeout = 20_000
            conn.setRequestProperty("Accept", "application/vnd.github+json")
            conn.setRequestProperty("User-Agent", "AAInstaller")
            val code = conn.responseCode
            if (code == 403 || code == 429) throw IOException("GitHub lekérési korlát elérve, próbáld később")
            if (code != HttpURLConnection.HTTP_OK) throw IOException("GitHub hiba ($code): $repo")
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val arr = json.optJSONArray("assets")
            val assets = (0 until (arr?.length() ?: 0)).map { i ->
                val a = arr!!.getJSONObject(i)
                ReleaseAsset(a.getString("name"), a.getString("browser_download_url"), a.optLong("size"))
            }
            Release(json.optString("tag_name", "?"), assets)
        } finally {
            conn.disconnect()
        }
    }
}
