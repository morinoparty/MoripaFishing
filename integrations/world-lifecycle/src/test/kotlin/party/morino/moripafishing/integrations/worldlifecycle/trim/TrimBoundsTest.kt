package party.morino.moripafishing.integrations.worldlifecycle.trim

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import party.morino.moripafishing.api.config.world.BorderConfig
import party.morino.moripafishing.api.config.world.GenerationLimit

class TrimBoundsTest {
    // オーバーワールドの高さ (-64 以上 320 未満)
    private val bottom = -64
    private val top = 320

    @Test
    fun `no generation limit means no trimming`() {
        assertNull(TrimBounds.of(BorderConfig(0.0, 0.0, 100.0), null))
    }

    @Test
    fun `columns overlapping the border are kept`() {
        // ボーダーは X・Z とも -5.5..4.5
        val bounds = TrimBounds.of(BorderConfig(-0.5, -0.5, 10.0), GenerationLimit(0, 10, 0))!!

        assertTrue(bounds.keepsColumn(-6, -6))
        assertTrue(bounds.keepsColumn(4, 4))
        assertFalse(bounds.keepsColumn(-7, 0))
        assertFalse(bounds.keepsColumn(5, 0))
        assertFalse(bounds.keepsColumn(0, 5))
    }

    @Test
    fun `the margin keeps terrain outside the border`() {
        // ボーダーは X・Z とも -5..5、余白 3 で -8..8 まで残す
        val bounds = TrimBounds.of(BorderConfig(0.0, 0.0, 10.0), GenerationLimit(0, 10, 3))!!

        assertTrue(bounds.keepsColumn(-8, 7))
        assertFalse(bounds.keepsColumn(-9, 0))
        assertFalse(bounds.keepsColumn(8, 0))
    }

    @Test
    fun `a column outside the border is cleared entirely`() {
        val bounds = TrimBounds.of(BorderConfig(0.0, 0.0, 10.0), GenerationLimit(40, 120, 0))!!

        assertEquals(listOf(bottom until top), bounds.clearRanges(100, 0, bottom, top))
    }

    @Test
    fun `a column inside the border keeps the inclusive Y range`() {
        val bounds = TrimBounds.of(BorderConfig(0.0, 0.0, 10.0), GenerationLimit(40, 120, 0))!!

        assertEquals(listOf(bottom until 40, 121 until top), bounds.clearRanges(0, 0, bottom, top))
    }

    @Test
    fun `a Y range covering the world height clears nothing`() {
        val bounds = TrimBounds.of(null, GenerationLimit(Int.MIN_VALUE, Int.MAX_VALUE, 0))!!

        assertEquals(emptyList<IntRange>(), bounds.clearRanges(0, 0, bottom, top))
    }

    @Test
    fun `a Y range above the world clears the whole column`() {
        val bounds = TrimBounds.of(null, GenerationLimit(400, 500, 0))!!

        assertEquals(listOf(bottom until top), bounds.clearRanges(0, 0, bottom, top))
    }

    @Test
    fun `without a border every column is kept`() {
        val bounds = TrimBounds.of(null, GenerationLimit(0, 0, 0))!!

        assertTrue(bounds.keepsColumn(Int.MIN_VALUE, Int.MAX_VALUE))
    }
}
