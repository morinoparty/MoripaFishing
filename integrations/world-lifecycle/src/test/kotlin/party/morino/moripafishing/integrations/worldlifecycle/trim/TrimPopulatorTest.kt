package party.morino.moripafishing.integrations.worldlifecycle.trim

import org.bukkit.Material
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockbukkit.mockbukkit.MockBukkitExtension
import party.morino.moripafishing.api.config.world.BorderConfig
import party.morino.moripafishing.api.config.world.GenerationLimit
import party.morino.moripafishing.integrations.worldlifecycle.testing.FakeLimitedRegion
import party.morino.moripafishing.integrations.worldlifecycle.testing.FakeWorldInfo
import java.util.Random

@ExtendWith(MockBukkitExtension::class)
class TrimPopulatorTest {
    // 高さ 0 以上 16 未満の小さなワールド
    private val worldInfo = FakeWorldInfo.of(0, 16)

    private fun populate(
        limit: GenerationLimit,
        chunkX: Int,
        chunkZ: Int,
        fill: Material = Material.STONE,
    ): FakeLimitedRegion {
        val region = FakeLimitedRegion(fill)
        // ボーダーは X・Z とも -8..8 (チャンク -1..0 の範囲)
        TrimPopulator(TrimBounds.of(BorderConfig(0.0, 0.0, 16.0), limit)!!)
            .populate(worldInfo, Random(0), chunkX, chunkZ, region.region)
        return region
    }

    @Test
    fun `blocks inside the range are kept and blocks outside the Y range are cleared`() {
        val region = populate(GenerationLimit(4, 10, 0), 0, 0)

        assertEquals(Material.STONE, region.typeAt(0, 4, 0))
        assertEquals(Material.STONE, region.typeAt(7, 10, 7))
        assertEquals(Material.AIR, region.typeAt(0, 3, 0))
        assertEquals(Material.AIR, region.typeAt(0, 11, 0))
        assertEquals(Material.AIR, region.typeAt(0, 15, 0))
    }

    @Test
    fun `columns outside the border are cleared over the whole height`() {
        val region = populate(GenerationLimit(4, 10, 0), 0, 0)

        assertEquals(Material.AIR, region.typeAt(8, 6, 0))
        assertEquals(Material.AIR, region.typeAt(15, 0, 15))
        assertEquals(Material.AIR, region.typeAt(0, 6, 8))
    }

    @Test
    fun `the margin keeps columns outside the border`() {
        val region = populate(GenerationLimit(4, 10, 4), 0, 0)

        assertEquals(Material.STONE, region.typeAt(11, 6, 0))
        assertEquals(Material.AIR, region.typeAt(12, 6, 0))
    }

    @Test
    fun `a chunk far outside the border is emptied`() {
        val region = populate(GenerationLimit(0, 15, 0), 5, -5)

        assertEquals(Material.AIR, region.typeAt(80, 0, -80))
        assertEquals(Material.AIR, region.typeAt(95, 15, -65))
        assertEquals(16 * 16 * 16, region.setCount)
    }

    @Test
    fun `air is not set again`() {
        val region = populate(GenerationLimit(4, 10, 0), 5, 5, fill = Material.AIR)

        assertEquals(0, region.setCount)
    }
}
