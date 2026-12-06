package app.aainstaller

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import app.aainstaller.databinding.ItemAppBinding

data class ItemState(val busy: Boolean = false, val progress: Int = -1, val message: String? = null)

class AppAdapter(
    private val apps: List<CatalogApp>,
    private val onInstall: (CatalogApp) -> Unit,
) : RecyclerView.Adapter<AppAdapter.Holder>() {

    private val states = mutableMapOf<CatalogApp, ItemState>()

    fun update(app: CatalogApp, state: ItemState) {
        states[app] = state
        notifyItemChanged(apps.indexOf(app))
    }

    fun refreshAll() = notifyItemRangeChanged(0, apps.size)

    override fun getItemCount() = apps.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(ItemAppBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val app = apps[position]
        val state = states[app] ?: ItemState()
        val b = holder.binding
        val ctx = b.root.context

        b.name.text = app.name
        b.description.text = app.description
        b.repo.text = "github.com/${app.repo}"
        b.note.visibility = if (app.note != null) View.VISIBLE else View.GONE
        b.note.text = app.note

        val info = Installed.info(ctx, app.packageName)
        b.installed.text = when {
            app.packageName == null -> ctx.getString(R.string.installed_unknown)
            info == null -> ctx.getString(R.string.not_installed)
            else -> ctx.getString(
                R.string.installed_format,
                info.versionName ?: "?",
                Installed.installerLabel(ctx, info.installer),
            )
        }
        b.install.text = ctx.getString(if (info == null) R.string.install else R.string.reinstall)
        b.install.isEnabled = !state.busy
        b.install.setOnClickListener { onInstall(app) }

        b.progress.visibility = if (state.busy) View.VISIBLE else View.GONE
        b.progress.isIndeterminate = state.progress < 0
        if (state.progress >= 0) b.progress.setProgressCompat(state.progress, true)
        b.status.visibility = if (state.message != null) View.VISIBLE else View.GONE
        b.status.text = state.message
    }

    class Holder(val binding: ItemAppBinding) : RecyclerView.ViewHolder(binding.root)
}
