package app.aainstaller

import org.junit.Assert.assertEquals
import org.junit.Test

class AssetPickerTest {

    private fun asset(name: String) = ReleaseAsset(name, "https://example.invalid/$name", 1)
    private val app = CatalogApp("Teszt", "", "a/b", null)

    @Test
    fun abiDetection() {
        assertEquals("arm64-v8a", AssetPicker.abiOf("fermata-auto-arm64-1.0.apk"))
        assertEquals("armeabi-v7a", AssetPicker.abiOf("fermata-auto-arm.apk"))
        assertEquals("armeabi-v7a", AssetPicker.abiOf("app-armeabi-v7a-release.apk"))
        assertEquals("x86_64", AssetPicker.abiOf("app-x86_64.apk"))
        assertEquals("x86", AssetPicker.abiOf("app-x86.apk"))
        assertEquals(null, AssetPicker.abiOf("app-release.apk"))
        assertEquals(null, AssetPicker.abiOf("smartcharger.apk"))
    }

    @Test
    fun picksDeviceAbiAndSkipsOthers() {
        val assets = listOf(
            asset("x-arm64.apk"), asset("x-arm.apk"), asset("x-x86_64.apk"), asset("notes.txt"),
        )
        val picked = AssetPicker.candidates(app, assets, listOf("arm64-v8a", "armeabi-v7a", "armeabi"))
        assertEquals(listOf("x-arm64.apk"), picked.map { it.name })

        val arm32 = AssetPicker.candidates(app, assets, listOf("armeabi-v7a", "armeabi"))
        assertEquals(listOf("x-arm.apk"), arm32.map { it.name })
    }

    @Test
    fun includeAndExcludeFilters() {
        val assets = listOf(asset("fermata-auto-arm64.apk"), asset("fermata-control.apk"))
        val abis = listOf("arm64-v8a")
        val auto = AssetPicker.candidates(app.copy(exclude = listOf("control")), assets, abis)
        assertEquals(listOf("fermata-auto-arm64.apk"), auto.map { it.name })
        val control = AssetPicker.candidates(app.copy(include = listOf("control")), assets, abis)
        assertEquals(listOf("fermata-control.apk"), control.map { it.name })
    }

    @Test
    fun ambiguousLeftForUser() {
        val assets = listOf(asset("one.apk"), asset("two.apk"))
        assertEquals(2, AssetPicker.candidates(app, assets, listOf("arm64-v8a")).size)
    }
}
