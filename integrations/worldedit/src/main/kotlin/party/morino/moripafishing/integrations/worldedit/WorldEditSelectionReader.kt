package party.morino.moripafishing.integrations.worldedit

import com.sk89q.worldedit.IncompleteRegionException
import com.sk89q.worldedit.WorldEdit
import com.sk89q.worldedit.bukkit.BukkitAdapter
import org.bukkit.entity.Player

/** WorldEdit のセッションから選択範囲を読み取る。 */
internal class WorldEditSelectionReader : SelectionReader {
    override fun read(player: Player): Selection? {
        val session = WorldEdit.getInstance().sessionManager.get(BukkitAdapter.adapt(player))
        val world = session.selectionWorld ?: return null
        return try {
            WorldEditSelection(BukkitAdapter.adapt(world), session.getSelection(world).clone())
        } catch (_: IncompleteRegionException) {
            null
        }
    }
}
