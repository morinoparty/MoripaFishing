package party.morino.moripafishing.integrations.worldedit

import com.sk89q.worldedit.WorldEdit
import com.sk89q.worldedit.bukkit.BukkitAdapter
import com.sk89q.worldedit.function.mask.RegionMask
import com.sk89q.worldedit.function.operation.ForwardExtentCopy
import com.sk89q.worldedit.function.operation.Operations
import com.sk89q.worldedit.math.BlockVector3
import com.sk89q.worldedit.regions.CuboidRegion
import com.sk89q.worldedit.regions.Region
import com.sk89q.worldedit.util.SideEffect
import com.sk89q.worldedit.util.SideEffectSet
import org.bukkit.World

/**
 * WorldEdit の選択範囲。直方体以外の選択では、形に含まれるブロックだけをコピーする。
 *
 * @property world 選択したワールド
 * @property region 選択範囲の複製
 */
internal class WorldEditSelection(
    override val world: World,
    private val region: Region,
) : Selection {
    override val bounds: RegionBounds =
        region.minimumPoint.let { min ->
            val max = region.maximumPoint
            RegionBounds(min.x(), min.y(), min.z(), max.x(), max.y(), max.z())
        }

    override fun copy(
        part: RegionBounds,
        target: World,
    ) {
        val source = BukkitAdapter.adapt(world)
        val from = BlockVector3.at(part.minX, part.minY, part.minZ)
        val cuboid = CuboidRegion(source, from, BlockVector3.at(part.maxX, part.maxY, part.maxZ))
        WorldEdit
            .getInstance()
            .newEditSessionBuilder()
            .world(BukkitAdapter.adapt(target))
            .maxBlocks(UNLIMITED)
            .build()
            .use { session ->
                session.isTrackingHistory = false
                session.sideEffectApplier = SIDE_EFFECTS
                val copy = ForwardExtentCopy(source, cuboid, session, from)
                copy.sourceMask = RegionMask(region)
                copy.isCopyingBiomes = true
                copy.isCopyingEntities = false
                Operations.complete(copy)
            }
    }

    private companion object {
        const val UNLIMITED = -1

        // 分割の境目で水が流れたり松明が外れたりしないよう、隣接ブロックの更新は行わない
        val SIDE_EFFECTS: SideEffectSet =
            listOf(SideEffect.LIGHTING, SideEffect.NETWORK, SideEffect.POI_UPDATE)
                .fold(SideEffectSet.none()) { effects, effect -> effects.with(effect, SideEffect.State.ON) }
    }
}
