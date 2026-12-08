package me.magnum.melonds.playdock

import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView

internal class GameCardDrag(
    private val adapter: GameListAdapter,
    private val canReorder: () -> Boolean,
    private val onReordered: (List<LibraryGame>) -> Unit,
) : ItemTouchHelper.Callback() {
    private var dragged: RecyclerView.ViewHolder? = null

    override fun getMovementFlags(grid: RecyclerView, holder: RecyclerView.ViewHolder): Int {
        if (!canReorder() || !adapter.canDrag) return 0
        return makeMovementFlags(ItemTouchHelper.UP or ItemTouchHelper.DOWN or ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT, 0)
    }

    override fun onSelectedChanged(holder: RecyclerView.ViewHolder?, actionState: Int) {
        super.onSelectedChanged(holder, actionState)
        if (actionState == ItemTouchHelper.ACTION_STATE_DRAG && holder != null) {
            dragged = holder
            adapter.beginDrag()
            holder.itemView.animate().scaleX(1.035f).scaleY(1.035f).alpha(.92f).setDuration(100).start()
        }
    }

    override fun onMove(grid: RecyclerView, holder: RecyclerView.ViewHolder, target: RecyclerView.ViewHolder): Boolean =
        adapter.moveGame(holder.bindingAdapterPosition, target.bindingAdapterPosition)

    override fun chooseDropTarget(
        selected: RecyclerView.ViewHolder,
        dropTargets: MutableList<RecyclerView.ViewHolder>,
        curX: Int,
        curY: Int,
    ): RecyclerView.ViewHolder? {
        val centerX = curX + selected.itemView.width / 2
        val centerY = curY + selected.itemView.height / 2
        return dropTargets.firstOrNull { target ->
            centerX in target.itemView.left until target.itemView.right &&
                centerY in target.itemView.top until target.itemView.bottom
        }
    }

    override fun onSwiped(holder: RecyclerView.ViewHolder, direction: Int) = Unit

    override fun clearView(grid: RecyclerView, holder: RecyclerView.ViewHolder) {
        super.clearView(grid, holder)
        if (dragged !== holder) return
        dragged = null
        holder.itemView.animate().cancel()
        holder.itemView.scaleX = 1f
        holder.itemView.scaleY = 1f
        holder.itemView.alpha = 1f
        grid.post { adapter.finishDrag()?.let(onReordered) }
    }
}
