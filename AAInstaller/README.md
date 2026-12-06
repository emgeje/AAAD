# AA Telepítő

Egyszerű Android app, amely a fejlesztők saját GitHub repóiból letölti a legfrissebb Android Auto appokat,
és **Shizukuval úgy telepíti őket, mintha a Play Áruházból jöttek volna** (`com.android.vending` a telepítő).
Így az Android Auto megjeleníti őket.

Licenc, fizetés, fiók és szerver nincs benne; minden letöltés közvetlenül a GitHubról jön.

## Appok

| App | Forrás |
|---|---|
| Fermata Auto, Fermata Control | https://github.com/AndreyPavlenko/Fermata |
| Performance Monitor | https://github.com/jilleb/mqb-pm |
| VAG kiegészítő | https://github.com/martoreto/aauto-vex-vag |
| AATorque | https://github.com/agronick/aa-torque |
| Nav2Contacts | https://github.com/frankkienl/Nav2Contacts |
| Widgets for Android Auto | https://github.com/ns130291/widgets-for-auto |
| AA Browser | https://github.com/kododake/AABrowser |
| CarStream | https://github.com/thekirankumar/carstream-android-auto |

Új app felvétele: egy új bejegyzés a `Catalog.kt`-ben, és a csomagnév a manifest `<queries>` listájába.
Ha egy kiadásban több APK is van, az app az eszköz architektúrája szerint választ; ha így is több marad, megkérdezi.

## Telepítési módok

- **Shizukuval (ajánlott):** a telepítést a shell felhasználó végzi, ugyanúgy, mint az
  `adb install -i com.android.vending`. Android 14-től a régi (targetSdk < 23) appok tiltását is megkerüli
  (`--bypass-low-target-sdk-block`).
  1. Telepítsd a [Shizukut](https://shizuku.rikka.app/download/), és indítsd el (vezeték nélküli hibakereséssel vagy roottal).
  2. Az AA Telepítőben nyomd meg a „Shizuku engedély kérése” gombot.
- **Shizuku nélkül:** normál telepítés, a telepítő maga az app lesz. Ilyenkor az Android Auto fejlesztői
  beállításaiban be kell kapcsolni az „Ismeretlen források” opciót.

Minden app mellett látszik, hogy telepítve van-e, és mi a telepítője („Play Áruház”, ha a trükk sikerült).

## Fordítás

JDK 17+ és Android SDK (platform 35) kell. A `local.properties`-ben add meg az SDK helyét (`sdk.dir=...`), majd:

```
./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # unit tesztek
```

Release buildhez saját aláíró kulcsot kell beállítani.

## Megjegyzések

- A Shizukus telepítés rejtett rendszer API-kat használ reflexióval (`PackageInstaller` belső konstruktorai);
  ezek Android-verziónként változhatnak.
- Az appokat harmadik fél fejleszti; működésükért és az Android Auto viselkedéséért ez az app nem felel.
  Vezetés közben ne használj videós vagy böngésző appot.
