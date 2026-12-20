package party.morino.moripafishing.integrations.worldedit

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import party.morino.moripafishing.api.config.world.BorderConfig

class RegionBoundsTest {
    @Test
    fun `the border is the smallest square around the longer side`() {
        assertEquals(BorderConfig(5.0, 2.5, 10.0), RegionBounds(0, 0, 0, 9, 5, 4).enclosingBorder())
        assertEquals(BorderConfig(-9.5, 0.5, 1.0), RegionBounds(-10, 0, 0, -10, 0, 0).enclosingBorder())
    }

    @Test
    fun `the volume includes both ends and does not overflow`() {
        assertEquals(24L, RegionBounds(0, 0, 0, 1, 2, 3).volume)
        assertEquals(3_840_000_000_000L, RegionBounds(0, -64, 0, 99_999, 319, 99_999).volume)
    }

    @Test
    fun `splits on chunk borders including negative coordinates`() {
        val columns = RegionBounds(-17, 0, 3, 16, 0, 4).splitByChunk()
        assertEquals(listOf(-17..-17, -16..-1, 0..15, 16..16), columns.map { it.minX..it.maxX })
        assertTrue(columns.all { it.minZ == 3 && it.maxZ == 4 })
        val sections = RegionBounds(0, -20, 0, 0, 5, 0).splitBySection()
        assertEquals(listOf(-20..-17, -16..-1, 0..5), sections.map { it.minY..it.maxY })
    }

    @Test
    fun `splitting keeps every block exactly once`() {
        val bounds = RegionBounds(-30, -64, 7, 41, 100, 55)
        val parts = bounds.splitByChunk().flatMap { it.splitBySection() }
        assertEquals(bounds.volume, parts.sumOf { it.volume })
        assertEquals(parts.size, parts.toSet().size)
    }

    @Test
    fun `a column is contained up to both ends`() {
        val bounds = RegionBounds(-1, 0, 2, 3, 0, 4)
        assertTrue(bounds.containsColumn(-1, 4) && bounds.containsColumn(3, 2))
        assertFalse(bounds.containsColumn(4, 2) || bounds.containsColumn(0, 1))
    }
}
