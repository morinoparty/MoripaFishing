package party.morino.moripafishing.integrations.worldlifecycle.testing

import org.bukkit.WorldCreator
import org.bukkit.generator.BlockPopulator
import org.mockbukkit.mockbukkit.world.WorldMock

/**
 * ポピュレーターの一覧を持つ [WorldMock]。MockBukkit の `WorldMock.getPopulators` は未実装のため補う。
 */
internal class PopulatorWorldMock(
    creator: WorldCreator,
) : WorldMock(creator) {
    private val populators = mutableListOf<BlockPopulator>()

    override fun getPopulators(): MutableList<BlockPopulator> = populators
}
