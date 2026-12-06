# Az AAAD által letöltött appok forrásai

A lista az AAAD forráskódjából és git történetéből készült (főleg a régi `MainActivity.java` alapján, utoljára a `f8f4d24` commitban látható).
Az elérhetőséget nem ellenőriztem: a linkek egy része régi lehet.

## GitHub repók (az app mindig a `releases/latest` kiadást tölti le)

| App | Repó | API végpont, amit az AAAD hív | Melyik fájlt választja |
|---|---|---|---|
| Fermata Auto (+ Fermata Control) | https://github.com/AndreyPavlenko/Fermata | `https://api.github.com/repos/AndreyPavlenko/Fermata/releases/latest` | a név tartalmazza: `arm64` (arm64-v8a eszközre) vagy `arm.apk` (armeabi-v7a), illetve `control` a Fermata Controlhoz |
| Performance Monitor (VAG/MQB) | https://github.com/jilleb/mqb-pm | `https://api.github.com/repos/jilleb/mqb-pm/releases/latest` | minden `apk` nevű asset |
| VAG kiterjesztés a Performance Monitorhoz | https://github.com/martoreto/aauto-vex-vag | `https://api.github.com/repos/martoreto/aauto-vex-vag/releases/latest` | minden `apk` nevű asset |
| AATorque | https://github.com/agronick/aa-torque | `https://api.github.com/repos/agronick/aa-torque/releases/latest` | `.apk` végű asset |
| Nav2Contacts | https://github.com/frankkienl/Nav2Contacts | `https://api.github.com/repos/frankkienl/Nav2Contacts/releases/latest` | `apk` nevű asset |
| (maga az AAAD, frissítés-ellenőrzés) | https://github.com/shmykelsa/AAAD | `https://api.github.com/repos/shmykelsa/AAAD/releases/latest` | – |

## Közvetlen linkek

| App | Link | Megjegyzés |
|---|---|---|
| Screen2Auto 3.7 | https://firebasestorage.googleapis.com/v0/b/appsforaa-1b443.appspot.com/o/s2a%2F3.7.apk?alt=media&token=658e85c3-22bc-44d3-be98-7a847c5b26e8 | Az AAAD saját Firebase tárhelye. A 2.1-ben már nincs benne (a `ee31617` commitban került ki). |
| Screen2Auto (hivatalos oldal) | https://inceptive.ru/blog/20/screen2auto-dublirovanie-ekrana-smartfona-v-android-auto-na-gu | Újabb verziókban az AAAD erre az oldalra küldi a felhasználót, és elkapja a `https://inceptive.ru/projects/s2a/download/...` letöltési linket (lásd a manifest intent-filterét). A letöltéskor `Referer: https://inceptive.ru` fejlécet küld. |

## Ami nincs a repóban

Ezek a linkek a build idején a `local.properties` fájlból kerülnek a `BuildConfig`-ba, ezért a forrásban nem látszanak:

| App | `local.properties` kulcs |
|---|---|
| CarStream 2.0.5 / 2.0.4 / 2.0.2 | `CARSTREAM205_LINK`, `CARSTREAM204_LINK`, `CARSTREAM202_LINK` |
| AA Mirror Plus | `AAMP_LINK` |
| AAMirror | `AAMIRROR_LINK` |
| Widgets for Android Auto | `AAWIDGETS_LINK` |
| AAStream | `AASTREAM_LINK` |
| AA Passenger | `AAPASSENGER_LINK` |
| A 2.1-es app-katalógus (pl. AA Browser) | `APP_CATALOG_URL` |

## Nyilvános források a hiányzó appokhoz (webes keresésből, NEM az AAAD kódjából)

Ezeket 2026-12-06-án kerestem ki. Nem biztos, hogy pontosan ugyanazt az APK-t adják, mint az AAAD (a csomagnév eltérhet).

| App | Forrás | Megbízhatóság |
|---|---|---|
| CarStream | https://github.com/thekirankumar/carstream-android-auto/releases | A fejlesztő (Kiran Kumar) repója. Az AAAD a 2.0.2 / 2.0.4 / 2.0.5 verziót kínálta, ezek lehet, hogy módosított buildek. |
| AAMirror (slashmax) | https://github.com/slashmax/AAMirror | Az eredeti fejlesztő repója (a csomagneve `com.github.slashmax.aamirror`). |
| Widgets for Android Auto | https://github.com/ns130291/widgets-for-auto (kiadások: `/releases`) | A fejlesztő repója. A README szerint a régi app ID-t a Google letiltotta, a 0.2.3-as vagy újabb verzió kell. |
| AA Browser | https://github.com/kododake/AABrowser/releases | A fejlesztő repója, Android 15+ kell hozzá. |
| AAStream | https://github.com/aahacks/AAStream | Bizonytalan: a README szerint rootot igényel, és nem egyértelmű, hogy ez-e az az AAStream, amit az AAAD az Annexhack-tól kínál. |
| AA Mirror Plus | – | Nem találtam hivatalos forrást (Annexhack). |
| AA Passenger (martoreto) | – | Nem találtam hivatalos repót. A `martoreto` GitHub-profilon érdemes kézzel megnézni. |

Vigyázat: az `aaadapp.netlify.app` és hasonló oldalak NEM az AAAD hivatalos oldalai, és APK-tükröző oldalakról (APKPure, FileHippo stb.) sem érdemes letölteni.

## Csomagnevek (a manifest `<queries>` listájából)

| Csomagnév | App |
|---|---|
| `maps.jaoloonda.android` | CarStream |
| `me.aap.fermata.auto.dear.google.why` | Fermata Auto |
| `android.loandamaps.it`, `maps.kiao2client.android`, `maps.mobilejiohubclient.android`, `maps.mobilejiohub.android` | tükröző appok (Screen2Auto, AAMirror, AA Mirror Plus, AAStream) |
| `com.github.martoreto.aaremote` | AA Passenger |
| `de.nsvb.android.auto.w4a` | Widgets for Android Auto |
| `nl.frankkie.nav2contacts` | Nav2Contacts |
| `com.mqbcoding.stats` | Performance Monitor |
| `com.aatorque.stats` | AATorque |
| `com.kododake.aabrowser` | AA Browser |
