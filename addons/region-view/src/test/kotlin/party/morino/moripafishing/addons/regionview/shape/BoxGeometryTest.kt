package party.morino.moripafishing.addons.regionview.shape

import net.kyori.adventure.key.Key
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import party.morino.moripafishing.api.config.world.BorderConfig
import party.morino.moripafishing.api.config.world.GenerationLimit
import party.morino.moripafishing.api.config.world.WorldBinding
import party.morino.moripafishing.api.model.world.SpawnPoint

class BoxGeometryTest {
    private val spawn = SpawnPoint(0.0, 64.0, 0.0, 0f, 0f)

    private fun managed(
        border: BorderConfig?,
        limit: GenerationLimit?,
    ) = WorldBinding.Managed("void", spawn, border, limit)

    @Test
    fun `the box uses the border and the inclusive generation limit`() {
        val box = RegionBox.of(managed(BorderConfig(10.0, -10.0, 40.0), GenerationLimit(40, 119)), -64, 320)

        assertEquals(RegionBox(-10.0, 30.0, 40.0, 120.0, -30.0, 10.0), box)
    }

    @Test
    fun `the margin widens the box around the border`() {
        val box = RegionBox.of(managed(BorderConfig(0.0, 0.0, 40.0), GenerationLimit(0, 9, 8)), -64, 320)

        assertEquals(RegionBox(-28.0, 28.0, 0.0, 10.0, -28.0, 28.0), box)
    }

    @Test
    fun `without a generation limit the whole world height is used`() {
        val box = RegionBox.of(managed(BorderConfig(0.0, 0.0, 20.0), null), -64, 320)!!

        assertEquals(-64.0, box.minY)
        assertEquals(320.0, box.maxY)
    }

    @Test
    fun `worlds without a border or external worlds have no box`() {
        assertNull(RegionBox.of(managed(null, GenerationLimit(0, 10)), -64, 320))
        assertNull(RegionBox.of(WorldBinding.External(Key.key("minecraft", "overworld")), -64, 320))
    }

    @Test
    fun `edges are split into segments no longer than the segment length`() {
        // 40 x 80 x 40 の箱: X・Z 方向の辺 8 本は 3 分割、Y 方向の辺 4 本は 5 分割
        val segments = BoxGeometry.edges(RegionBox(0.0, 40.0, 0.0, 80.0, 0.0, 40.0))

        assertEquals(8 * 3 + 4 * 5, segments.size)
        assertTrue(segments.all { maxOf(it.size.x, it.size.y, it.size.z) <= BoxGeometry.SEGMENT_LENGTH })
        // X 方向の辺の長さの合計は 4 本 × 40
        assertEquals(4 * 40.0, segments.filter { it.size.x > BoxGeometry.THICKNESS }.sumOf { it.size.x }, 1e-9)
    }

    @Test
    fun `face points stay near the viewer and on the faces`() {
        val box = RegionBox(0.0, 100.0, 0.0, 100.0, 0.0, 100.0)
        val viewer = Point(2.0, 50.0, 50.0)

        val points = BoxGeometry.facePoints(box, viewer, 8.0, 2.0, 1000)

        assertTrue(points.isNotEmpty())
        // 近いのは西の面 (x = 0) だけ
        assertTrue(points.all { it.x == 0.0 })
        assertEquals(10, BoxGeometry.facePoints(box, viewer, 8.0, 2.0, 10).size)
    }
}
