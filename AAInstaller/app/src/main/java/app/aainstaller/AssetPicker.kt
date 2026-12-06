package app.aainstaller

import android.os.Build

/** Kiválasztja a kiadásból az eszközhöz illő APK(-ka)t. Ha több is marad, a felhasználó választ. */
object AssetPicker {

    fun candidates(
        app: CatalogApp,
        assets: List<ReleaseAsset>,
        deviceAbis: List<String> = Build.SUPPORTED_ABIS.toList(),
    ): List<ReleaseAsset> {
        val apks = assets.filter { a ->
            val n = a.name.lowercase()
            n.endsWith(".apk") &&
                app.include.all { n.contains(it.lowercase()) } &&
                app.exclude.none { n.contains(it.lowercase()) }
        }
        // Más architektúrára készült APK-k kiszűrése, majd a legjobban illők megtartása.
        val usable = apks.filter { abiOf(it.name).let { abi -> abi == null || abi in deviceAbis } }
        if (usable.size <= 1) return usable
        val scored = usable.map { it to score(it.name, deviceAbis) }
        val best = scored.maxOf { it.second }
        return scored.filter { it.second == best }.map { it.first }
    }

    private fun score(name: String, deviceAbis: List<String>): Int {
        val abi = abiOf(name) ?: return if (name.lowercase().contains("universal")) 60 else 50
        return 100 - deviceAbis.indexOf(abi) * 10
    }

    internal fun abiOf(name: String): String? {
        val n = name.lowercase()
        return when {
            Regex("arm64|aarch64|v8a").containsMatchIn(n) -> "arm64-v8a"
            Regex("x86_64|x64").containsMatchIn(n) -> "x86_64"
            Regex("armeabi|armv7|v7a|(^|[^a-z])arm([^a-z0-9]|$)").containsMatchIn(n) -> "armeabi-v7a"
            n.contains("x86") -> "x86"
            else -> null
        }
    }
}
