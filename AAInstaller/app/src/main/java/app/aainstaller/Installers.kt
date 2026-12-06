package app.aainstaller

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.IntentSender
import android.content.pm.PackageInstaller
import android.os.Build
import android.os.IBinder
import android.os.Process
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuBinderWrapper
import rikka.shizuku.SystemServiceHelper
import java.io.File

sealed class InstallResult {
    data object Success : InstallResult()
    data class Failure(val message: String) : InstallResult()
}

const val PLAY_STORE = "com.android.vending"

/**
 * Telepítés PackageInstaller munkamenettel.
 *
 * - Shizukuval: a munkamenetet a shell felhasználó (vagy root) hozza létre, ezért
 *   telepítőként a Play Áruház adható meg (ugyanaz, mint `pm install -i com.android.vending`).
 *   Android 14-től a régi (targetSdk < 23) appok tiltását is megkerüli, ahogy a
 *   `pm install --bypass-low-target-sdk-block`.
 * - Shizuku nélkül: normál telepítés, a telepítő ez az app lesz; ilyenkor az Android Auto
 *   fejlesztői beállításaiban az "Ismeretlen források" opciót kell bekapcsolni.
 */
object Installers {

    private const val INSTALL_REPLACE_EXISTING = 0x00000002
    private const val INSTALL_BYPASS_LOW_TARGET_SDK_BLOCK = 0x01000000

    suspend fun install(context: Context, apk: File, useShizuku: Boolean): InstallResult {
        val appContext = context.applicationContext
        return try {
            val sessionCommit: suspend (PackageInstaller.Session, IntentSender) -> Unit =
                { session, sender -> withContext(Dispatchers.IO) { writeAndCommit(session, apk, sender) } }
            if (useShizuku) {
                val (installer, ipi) = shizukuPackageInstaller(appContext.packageName)
                val params = sessionParams(apk, privileged = true)
                val sessionId = installer.createSession(params)
                val session = shizukuSession(ipi, sessionId)
                awaitResult(appContext) { sender -> sessionCommit(session, sender) }
            } else {
                val installer = appContext.packageManager.packageInstaller
                val params = sessionParams(apk, privileged = false)
                val sessionId = installer.createSession(params)
                val session = installer.openSession(sessionId)
                awaitResult(appContext) { sender -> sessionCommit(session, sender) }
            }
        } catch (e: Throwable) {
            InstallResult.Failure(e.cause?.message ?: e.message ?: e.javaClass.simpleName)
        }
    }

    private fun sessionParams(apk: File, privileged: Boolean): PackageInstaller.SessionParams {
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        params.setSize(apk.length())
        if (privileged) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                params.setInstallerPackageName(PLAY_STORE)
            } else {
                setField(params, "installerPackageName", PLAY_STORE)
            }
            var flags = getIntField(params, "installFlags") or INSTALL_REPLACE_EXISTING
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                flags = flags or INSTALL_BYPASS_LOW_TARGET_SDK_BLOCK
            }
            setField(params, "installFlags", flags)
        }
        return params
    }

    private fun writeAndCommit(session: PackageInstaller.Session, apk: File, sender: IntentSender) {
        try {
            session.openWrite("base.apk", 0, apk.length()).use { out ->
                apk.inputStream().use { it.copyTo(out, 64 * 1024) }
                session.fsync(out)
            }
            session.commit(sender)
        } catch (e: Throwable) {
            session.abandon()
            throw e
        } finally {
            session.close()
        }
    }

    /** Elküldi a munkamenetet, és megvárja a végeredményt egy egyszer használatos broadcast receiverrel. */
    private suspend fun awaitResult(
        context: Context,
        commit: suspend (IntentSender) -> Unit,
    ): InstallResult {
        val result = CompletableDeferred<InstallResult>()
        val action = "${context.packageName}.INSTALL_RESULT.${System.nanoTime()}"
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {
                when (val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -999)) {
                    PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                        // Shizuku nélkül a rendszer megerősítést kér; a végeredmény később jön.
                        @Suppress("DEPRECATION")
                        val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                        if (confirm != null) c.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                    PackageInstaller.STATUS_SUCCESS -> result.complete(InstallResult.Success)
                    else -> result.complete(
                        InstallResult.Failure(describe(status, intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)))
                    )
                }
            }
        }
        ContextCompat.registerReceiver(context, receiver, IntentFilter(action), ContextCompat.RECEIVER_NOT_EXPORTED)
        val pending = PendingIntent.getBroadcast(
            context, action.hashCode(),
            Intent(action).setPackage(context.packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
        )
        return try {
            commit(pending.intentSender)
            result.await()
        } finally {
            runCatching { context.unregisterReceiver(receiver) }
            pending.cancel()
        }
    }

    private fun describe(status: Int, msg: String?): String {
        val base = when (status) {
            PackageInstaller.STATUS_FAILURE_ABORTED -> "Megszakítva"
            PackageInstaller.STATUS_FAILURE_BLOCKED -> "A rendszer letiltotta a telepítést"
            PackageInstaller.STATUS_FAILURE_CONFLICT -> "Ütközés egy már telepített verzióval (más aláírás?)"
            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> "Nem kompatibilis ezzel az eszközzel"
            PackageInstaller.STATUS_FAILURE_INVALID -> "Hibás APK"
            PackageInstaller.STATUS_FAILURE_STORAGE -> "Nincs elég tárhely"
            else -> "Sikertelen telepítés ($status)"
        }
        return if (msg.isNullOrBlank()) base else "$base: $msg"
    }

    // ---- Shizuku: rejtett API-k reflexióval ----

    /** A rendszer PackageInstallerét adja vissza úgy, hogy minden hívás a Shizukun (shell/root) keresztül menjen. */
    @SuppressLint("PrivateApi")
    private fun shizukuPackageInstaller(ownPackage: String): Pair<PackageInstaller, Any> {
        val ipmStub = Class.forName("android.content.pm.IPackageManager\$Stub")
        val ipiClass = Class.forName("android.content.pm.IPackageInstaller")
        val ipiStub = Class.forName("android.content.pm.IPackageInstaller\$Stub")

        val pmBinder = ShizukuBinderWrapper(SystemServiceHelper.getSystemService("package"))
        val ipm = ipmStub.getMethod("asInterface", IBinder::class.java).invoke(null, pmBinder)!!
        val rawIpi = ipm.javaClass.getMethod("getPackageInstaller").invoke(ipm)!!
        val ipiBinder = rawIpi.javaClass.getMethod("asBinder").invoke(rawIpi) as IBinder
        val ipi = ipiStub.getMethod("asInterface", IBinder::class.java)
            .invoke(null, ShizukuBinderWrapper(ipiBinder))!!

        val isRoot = Shizuku.getUid() == 0
        // A hívó csomagnak egyeznie kell a hívó felhasználóval: shellnél com.android.shell.
        val caller = if (isRoot) ownPackage else "com.android.shell"
        val userId = Process.myUid() / 100000

        val installer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PackageInstaller::class.java
                .getDeclaredConstructor(ipiClass, String::class.java, String::class.java, Int::class.javaPrimitiveType)
                .apply { isAccessible = true }
                .newInstance(ipi, caller, null, userId)
        } else {
            PackageInstaller::class.java
                .getDeclaredConstructor(ipiClass, String::class.java, Int::class.javaPrimitiveType)
                .apply { isAccessible = true }
                .newInstance(ipi, caller, userId)
        }
        return installer to ipi
    }

    @SuppressLint("PrivateApi")
    private fun shizukuSession(ipi: Any, sessionId: Int): PackageInstaller.Session {
        val sessionClass = Class.forName("android.content.pm.IPackageInstallerSession")
        val sessionStub = Class.forName("android.content.pm.IPackageInstallerSession\$Stub")
        val raw = ipi.javaClass.getMethod("openSession", Int::class.javaPrimitiveType).invoke(ipi, sessionId)!!
        val binder = raw.javaClass.getMethod("asBinder").invoke(raw) as IBinder
        val wrapped = sessionStub.getMethod("asInterface", IBinder::class.java)
            .invoke(null, ShizukuBinderWrapper(binder))
        return PackageInstaller.Session::class.java
            .getDeclaredConstructor(sessionClass)
            .apply { isAccessible = true }
            .newInstance(wrapped)
    }

    private fun setField(target: Any, name: String, value: Any) {
        target.javaClass.getDeclaredField(name).apply { isAccessible = true }.set(target, value)
    }

    private fun getIntField(target: Any, name: String): Int =
        target.javaClass.getDeclaredField(name).apply { isAccessible = true }.getInt(target)
}
