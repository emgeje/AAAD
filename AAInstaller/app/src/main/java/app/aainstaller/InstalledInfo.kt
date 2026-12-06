package app.aainstaller

import android.content.Context
import android.os.Build

data class InstalledInfo(val versionName: String?, val installer: String?)

object Installed {
    fun info(context: Context, packageName: String?): InstalledInfo? {
        if (packageName == null) return null
        val pm = context.packageManager
        val pi = runCatching { pm.getPackageInfo(packageName, 0) }.getOrNull() ?: return null
        val installer = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                pm.getInstallSourceInfo(packageName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                pm.getInstallerPackageName(packageName)
            }
        }.getOrNull()
        return InstalledInfo(pi.versionName, installer)
    }

    fun installerLabel(context: Context, installer: String?): String = when (installer) {
        null -> context.getString(R.string.installer_unknown)
        PLAY_STORE -> context.getString(R.string.installer_play)
        context.packageName -> context.getString(R.string.installer_self)
        else -> installer
    }
}
