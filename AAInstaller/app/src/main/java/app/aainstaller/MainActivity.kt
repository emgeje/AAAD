package app.aainstaller

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import app.aainstaller.databinding.ActivityMainBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import rikka.shizuku.Shizuku
import java.io.File
import kotlin.coroutines.resume

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var adapter: AppAdapter

    private val binderReceived = Shizuku.OnBinderReceivedListener { runOnUiThread { updateMode() } }
    private val binderDead = Shizuku.OnBinderDeadListener { runOnUiThread { updateMode() } }
    private val permissionResult = Shizuku.OnRequestPermissionResultListener { _, _ ->
        runOnUiThread { updateMode() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = AppAdapter(Catalog.apps, ::install)
        binding.list.layoutManager = LinearLayoutManager(this)
        binding.list.adapter = adapter

        binding.shizukuButton.setOnClickListener { onShizukuButton() }

        Shizuku.addBinderReceivedListenerSticky(binderReceived)
        Shizuku.addBinderDeadListener(binderDead)
        Shizuku.addRequestPermissionResultListener(permissionResult)
    }

    override fun onResume() {
        super.onResume()
        updateMode()
        adapter.refreshAll()
    }

    override fun onDestroy() {
        Shizuku.removeBinderReceivedListener(binderReceived)
        Shizuku.removeBinderDeadListener(binderDead)
        Shizuku.removeRequestPermissionResultListener(permissionResult)
        super.onDestroy()
    }

    private fun updateMode() {
        val status = ShizukuState.status(this)
        val (text, button) = when (status) {
            ShizukuStatus.READY -> R.string.mode_shizuku to null
            ShizukuStatus.NO_PERMISSION -> R.string.mode_no_permission to R.string.btn_grant
            ShizukuStatus.NOT_RUNNING -> R.string.mode_not_running to R.string.btn_open_shizuku
            ShizukuStatus.NOT_INSTALLED -> R.string.mode_not_installed to R.string.btn_get_shizuku
        }
        binding.modeTitle.setText(
            if (status == ShizukuStatus.READY) R.string.mode_title_play else R.string.mode_title_normal
        )
        binding.modeText.setText(text)
        binding.shizukuButton.visibility = if (button == null) android.view.View.GONE else android.view.View.VISIBLE
        button?.let { binding.shizukuButton.setText(it) }
    }

    private fun onShizukuButton() {
        when (ShizukuState.status(this)) {
            ShizukuStatus.NO_PERMISSION -> Shizuku.requestPermission(REQUEST_SHIZUKU)
            ShizukuStatus.NOT_RUNNING -> packageManager
                .getLaunchIntentForPackage(ShizukuState.SHIZUKU_PACKAGE)?.let { startActivity(it) }
            ShizukuStatus.NOT_INSTALLED -> startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/download/"))
            )
            ShizukuStatus.READY -> Unit
        }
    }

    private fun install(app: CatalogApp) {
        val useShizuku = ShizukuState.status(this) == ShizukuStatus.READY
        if (!useShizuku && !packageManager.canRequestPackageInstalls()) {
            MaterialAlertDialogBuilder(this)
                .setTitle(R.string.unknown_sources_title)
                .setMessage(R.string.unknown_sources_text)
                .setPositiveButton(R.string.open_settings) { _, _ ->
                    startActivity(
                        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName"))
                    )
                }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
            return
        }

        lifecycleScope.launch {
            var apk: File? = null
            try {
                adapter.update(app, ItemState(busy = true, message = getString(R.string.state_fetching)))
                val release = GitHubReleases.latest(app.repo)
                val candidates = AssetPicker.candidates(app, release.assets)
                val asset = when (candidates.size) {
                    0 -> throw IllegalStateException(getString(R.string.no_apk, release.tag))
                    1 -> candidates.first()
                    else -> chooseAsset(app, candidates) ?: run {
                        adapter.update(app, ItemState())
                        return@launch
                    }
                }

                val file = File(cacheDir, "apk/${asset.name}")
                apk = file
                Downloader.download(asset.url, file) { p ->
                    adapter.update(
                        app,
                        ItemState(true, p, getString(R.string.state_downloading, asset.name, release.tag)),
                    )
                }

                val archive = packageManager.getPackageArchiveInfo(file.path, 0)
                adapter.update(app, ItemState(busy = true, message = getString(R.string.state_installing)))
                val msg = when (val result = Installers.install(this@MainActivity, file, useShizuku)) {
                    InstallResult.Success -> getString(
                        R.string.done,
                        archive?.versionName ?: release.tag,
                        getString(if (useShizuku) R.string.installer_play else R.string.installer_self),
                    )
                    is InstallResult.Failure -> getString(R.string.failed, result.message)
                }
                adapter.update(app, ItemState(message = msg))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                adapter.update(app, ItemState(message = getString(R.string.failed, e.message ?: e.toString())))
            } finally {
                apk?.delete()
            }
        }
    }

    private suspend fun chooseAsset(app: CatalogApp, assets: List<ReleaseAsset>): ReleaseAsset? =
        suspendCancellableCoroutine { cont ->
            val dialog = MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.choose_apk, app.name))
                .setItems(assets.map { it.name }.toTypedArray()) { _, i -> if (cont.isActive) cont.resume(assets[i]) }
                .setOnCancelListener { if (cont.isActive) cont.resume(null) }
                .show()
            cont.invokeOnCancellation { dialog.dismiss() }
        }

    companion object {
        private const val REQUEST_SHIZUKU = 1001
    }
}
