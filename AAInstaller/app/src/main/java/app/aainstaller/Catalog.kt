package app.aainstaller

/**
 * Az elérhető appok. Csak olyan forrás szerepel itt, amely a fejlesztő saját GitHub repója.
 * Új app felvételéhez elég ide egy új sort írni (és a csomagnevet a manifest <queries> listájába).
 */
data class CatalogApp(
    val name: String,
    val description: String,
    /** GitHub repó "tulajdonos/név" formában; mindig a legutóbbi kiadás töltődik le. */
    val repo: String,
    /** Csomagnév a telepítettség kijelzéséhez; null, ha nem ismert. */
    val packageName: String?,
    /** Az APK nevének (kis/nagybetűtől függetlenül) tartalmaznia kell mindegyiket. */
    val include: List<String> = emptyList(),
    /** Az APK neve egyiket sem tartalmazhatja. */
    val exclude: List<String> = emptyList(),
    val note: String? = null,
)

object Catalog {
    val apps = listOf(
        CatalogApp(
            name = "Fermata Auto",
            description = "Médialejátszó (zene, videó, IPTV) Android Autóhoz.",
            repo = "AndreyPavlenko/Fermata",
            packageName = "me.aap.fermata.auto.dear.google.why",
            exclude = listOf("control"),
        ),
        CatalogApp(
            name = "Fermata Control",
            description = "Kiegészítő a Fermata Autóhoz (érintéses vezérlés, billentyűzet).",
            repo = "AndreyPavlenko/Fermata",
            packageName = null,
            include = listOf("control"),
        ),
        CatalogApp(
            name = "Performance Monitor",
            description = "Motor- és járműadatok kijelzése (főleg VAG/MQB autókhoz).",
            repo = "jilleb/mqb-pm",
            packageName = "com.mqbcoding.stats",
        ),
        CatalogApp(
            name = "VAG kiegészítő",
            description = "Adatforrás a Performance Monitorhoz VAG autóknál.",
            repo = "martoreto/aauto-vex-vag",
            packageName = null,
        ),
        CatalogApp(
            name = "AATorque",
            description = "Torque Pro adatok (OBD2) kijelzése Android Autón.",
            repo = "agronick/aa-torque",
            packageName = "com.aatorque.stats",
        ),
        CatalogApp(
            name = "Nav2Contacts",
            description = "Navigáció a névjegyekben tárolt címekre.",
            repo = "frankkienl/Nav2Contacts",
            packageName = "nl.frankkie.nav2contacts",
        ),
        CatalogApp(
            name = "Widgets for Android Auto",
            description = "Egy tetszőleges Android widget megjelenítése az autóban.",
            repo = "ns130291/widgets-for-auto",
            packageName = "de.nsvb.android.auto.w4a",
        ),
        CatalogApp(
            name = "AA Browser",
            description = "Webböngésző Android Autóhoz (csak álló helyzetben használd).",
            repo = "kododake/AABrowser",
            packageName = "com.kododake.aabrowser",
            note = "Android 15 vagy újabb kell hozzá.",
        ),
        CatalogApp(
            name = "CarStream",
            description = "YouTube lejátszó Android Autóhoz.",
            repo = "thekirankumar/carstream-android-auto",
            packageName = null,
            note = "Régi app; lehet, hogy az Android Auto letiltja vagy nem működik.",
        ),
    )
}
