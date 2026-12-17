package party.morino.moripafishing.integrations.worldlifecycle.trim

import org.bukkit.Material
import org.bukkit.generator.BlockPopulator
import org.bukkit.generator.LimitedRegion
import org.bukkit.generator.WorldInfo
import java.util.Random

/**
 * 生成し終えたチャンクから [bounds] の外のブロックを空気にするポピュレーター。
 *
 * ジェネレーター自体には手を加えず、ワールドのポピュレーターの最後に追加して使う。
 * Paper はジェネレーターの種類によらず、装飾の段階でワールドのポピュレーターを呼ぶ。
 * そのため Terra のように自分の `ChunkGenerator` かどうかを判定するジェネレーターでも、元の機能を保ったまま削れる。
 *
 * @property bounds 残す範囲
 */
internal class TrimPopulator(
    private val bounds: TrimBounds,
) : BlockPopulator() {
    override fun populate(
        worldInfo: WorldInfo,
        random: Random,
        chunkX: Int,
        chunkZ: Int,
        limitedRegion: LimitedRegion,
    ) {
        val bottom = worldInfo.minHeight
        val top = worldInfo.maxHeight
        for (x in chunkX * CHUNK_SIZE until (chunkX + 1) * CHUNK_SIZE) {
            for (z in chunkZ * CHUNK_SIZE until (chunkZ + 1) * CHUNK_SIZE) {
                bounds.clearRanges(x, z, bottom, top).forEach { limitedRegion.clear(x, z, it) }
            }
        }
    }

    /** 列 (x, z) の [ys] を空気にする。 */
    private fun LimitedRegion.clear(
        x: Int,
        z: Int,
        ys: IntRange,
    ) {
        for (y in ys) {
            if (!getType(x, y, z).isAir) setType(x, y, z, Material.AIR)
        }
    }

    private companion object {
        const val CHUNK_SIZE = 16
    }
}
