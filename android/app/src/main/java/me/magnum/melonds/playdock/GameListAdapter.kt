package me.magnum.melonds.playdock

import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.RippleDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.magnum.melonds.R

internal data class GameListItem(val game: LibraryGame, val favorite: Boolean, val blockedReason: String?)

internal class GameListAdapter(
    private val scope: CoroutineScope,
    private val artworkLoader: GameArtwork,
    private val onPlay: (LibraryGame) -> Unit,
    private val onDetails: (LibraryGame) -> Unit,
) : RecyclerView.Adapter<GameListAdapter.Holder>() {
    private var items = emptyList<GameListItem>()
    private var preview: MutableList<GameListItem>? = null
    private var update: Job? = null
    private var deferredUpdate: (() -> Unit)? = null

    val canDrag: Boolean get() = itemCount > 1 && update?.isActive != true

    init {
        stateRestorationPolicy = StateRestorationPolicy.PREVENT_WHEN_EMPTY
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(LinearLayout(parent.context))
    override fun getItemCount() = (preview ?: items).size
    fun positionOf(id: String) = (preview ?: items).indexOfFirst { it.game.id == id }
    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind((preview ?: items)[position])
    override fun onViewRecycled(holder: Holder) = holder.recycle()

    fun submitList(next: List<GameListItem>, onCommit: () -> Unit = {}) {
        if (preview != null) {
            deferredUpdate = { submitList(next, onCommit) }
            return
        }
        update?.cancel()
        if (items == next) {
            onCommit()
            return
        }
        val previous = items
        if (previous.isEmpty() || next.isEmpty()) {
            items = next
            if (previous.isEmpty()) notifyItemRangeInserted(0, next.size)
            else notifyItemRangeRemoved(0, previous.size)
            onCommit()
            return
        }
        update = scope.launch {
            val diff = withContext(Dispatchers.Default) {
                DiffUtil.calculateDiff(object : DiffUtil.Callback() {
                    override fun getOldListSize() = previous.size
                    override fun getNewListSize() = next.size
                    override fun areItemsTheSame(old: Int, new: Int) = previous[old].game.id == next[new].game.id
                    override fun areContentsTheSame(old: Int, new: Int) = previous[old] == next[new]
                })
            }
            items = next
            diff.dispatchUpdatesTo(this@GameListAdapter)
            onCommit()
        }
    }

    fun beginDrag() {
        preview = items.toMutableList()
    }

    fun moveGame(from: Int, to: Int): Boolean {
        val moved = preview ?: return false
        if (from !in moved.indices || to !in moved.indices || from == to) return false
        moved.add(to, moved.removeAt(from))
        notifyItemMoved(from, to)
        return true
    }

    fun finishDrag(): List<LibraryGame>? {
        val moved = preview ?: return null
        val changed = items != moved
        items = moved
        preview = null
        val pending = deferredUpdate
        deferredUpdate = null
        if (changed) return items.map { it.game }
        pending?.invoke()
        return null
    }

    inner class Holder(private val row: LinearLayout) : RecyclerView.ViewHolder(row) {
        private val context = row.context
        private val artwork = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            setPadding(context.dp(8), context.dp(8), context.dp(8), context.dp(8))
            background = context.roundedBackground(0xff27374b.toInt(), 12)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        private val title = context.libraryLabel("", 17, true).apply {
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
        }
        private val meta = context.libraryLabel("", 13).apply { maxLines = 1; ellipsize = TextUtils.TruncateAt.END }
        private val play = context.libraryIconButton(R.drawable.ic_play_dock_play, tint = 0xffa1edf2.toInt(),
            fill = 0xff213b49.toInt(), surfaceInset = 9)
        private val more = context.libraryIconButton(R.drawable.ic_play_dock_more, tint = 0xffb2c3da.toInt())
        private var iconJob: Job? = null

        init {
            with(context) {
                row.orientation = LinearLayout.HORIZONTAL
                row.gravity = Gravity.CENTER_VERTICAL
                row.background = RippleDrawable(ColorStateList.valueOf(0x289deaf2), roundedBackground(0xff1b2534.toInt(), 16), null)
                row.isFocusable = true
                row.layoutParams = RecyclerView.LayoutParams(-1, -2).apply {
                    setMargins(dp(7), dp(6), dp(7), dp(6))
                }
                row.setPadding(dp(14), dp(12), dp(8), dp(12))
                row.addView(artwork, LinearLayout.LayoutParams(dp(64), dp(64)).apply { marginEnd = dp(14) })
                row.addView(LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    addView(title)
                    addView(meta, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(3) })
                }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(8) })
                row.addView(play, LinearLayout.LayoutParams(dp(48), dp(48)))
                row.addView(more, LinearLayout.LayoutParams(dp(48), dp(48)))
            }
        }

        fun bind(item: GameListItem) {
            val game = item.game
            val canPlay = item.blockedReason == null
            title.text = if (item.favorite) "★  ${game.name}" else game.name
            meta.visibility = if (canPlay) View.GONE else View.VISIBLE
            meta.text = item.blockedReason
            play.visibility = if (canPlay) View.VISIBLE else View.GONE
            play.contentDescription = "${game.name} 실행"
            play.setOnClickListener { onPlay(game) }
            more.contentDescription = "${game.name} 옵션"
            more.setOnClickListener { onDetails(game) }
            row.setOnClickListener { if (canPlay) onPlay(game) else onDetails(game) }
            loadIcon(game)
        }

        fun recycle() {
            iconJob?.cancel()
            iconJob = null
        }

        private fun loadIcon(game: LibraryGame) {
            recycle()
            artwork.setImageResource(R.drawable.ic_play_dock_cartridge)
            if (!artworkLoader.supports(game)) return
            iconJob = scope.launch {
                artworkLoader.load(game)?.let { showIcon(it, pixelArt = game.type == SystemType.DS) }
            }
        }

        private fun showIcon(bitmap: Bitmap, pixelArt: Boolean) {
            artwork.setImageDrawable(BitmapDrawable(context.resources, bitmap).apply { isFilterBitmap = !pixelArt })
        }
    }

}
