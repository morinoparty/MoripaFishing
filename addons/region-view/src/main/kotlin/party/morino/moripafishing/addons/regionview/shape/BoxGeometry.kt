package party.morino.moripafishing.addons.regionview.shape

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.min

/**
 * [RegionBox] を表示用の形に分解する。
 */
internal object BoxGeometry {
    /** 辺の太さ (ブロック) */
    const val THICKNESS = 0.06

    /**
     * 辺を分割する長さ (ブロック)。クライアントは読み込んでいないチャンクのエンティティを描かないため、
     * 1 本の辺を短く分け、それぞれを近くのチャンクに置く。
     */
    const val SEGMENT_LENGTH = 16.0

    /** 12 本の辺を [SEGMENT_LENGTH] 以下に分けた直方体の一覧。 */
    fun edges(box: RegionBox): List<EdgeSegment> {
        val xs = listOf(box.minX, box.maxX)
        val ys = listOf(box.minY, box.maxY)
        val zs = listOf(box.minZ, box.maxZ)
        val alongX = ys.flatMap { y -> zs.map { z -> Point(box.minX, y, z) } }.flatMap { split(it, Axis.X, box.maxX - box.minX) }
        val alongY = xs.flatMap { x -> zs.map { z -> Point(x, box.minY, z) } }.flatMap { split(it, Axis.Y, box.maxY - box.minY) }
        val alongZ = xs.flatMap { x -> ys.map { y -> Point(x, y, box.minZ) } }.flatMap { split(it, Axis.Z, box.maxZ - box.minZ) }
        return alongX + alongY + alongZ
    }

    /**
     * [viewer] から [radius] 以内にある、面上の格子点 ([spacing] 間隔)。多すぎる場合は [limit] 個までにする。
     */
    fun facePoints(
        box: RegionBox,
        viewer: Point,
        radius: Double,
        spacing: Double,
        limit: Int,
    ): List<Point> {
        val points = mutableListOf<Point>()
        // X 一定の面 (西・東)
        for (x in listOf(box.minX, box.maxX).filter { abs(it - viewer.x) <= radius }) {
            grid(box.minY, box.maxY, viewer.y, radius, spacing) { y ->
                grid(box.minZ, box.maxZ, viewer.z, radius, spacing) { z -> points += Point(x, y, z) }
            }
        }
        // Z 一定の面 (北・南)
        for (z in listOf(box.minZ, box.maxZ).filter { abs(it - viewer.z) <= radius }) {
            grid(box.minX, box.maxX, viewer.x, radius, spacing) { x ->
                grid(box.minY, box.maxY, viewer.y, radius, spacing) { y -> points += Point(x, y, z) }
            }
        }
        // Y 一定の面 (底面・上面)
        for (y in listOf(box.minY, box.maxY).filter { abs(it - viewer.y) <= radius }) {
            grid(box.minX, box.maxX, viewer.x, radius, spacing) { x ->
                grid(box.minZ, box.maxZ, viewer.z, radius, spacing) { z -> points += Point(x, y, z) }
            }
        }
        val radiusSquared = radius * radius
        return points
            .asSequence()
            .filter { distanceSquared(it, viewer) <= radiusSquared }
            .sortedBy { distanceSquared(it, viewer) }
            .take(limit)
            .toList()
    }

    private fun split(
        start: Point,
        axis: Axis,
        length: Double,
    ): List<EdgeSegment> {
        val half = THICKNESS / 2
        val count = maxOf(1, ceil(length / SEGMENT_LENGTH).toInt())
        return (0 until count).map { i ->
            val offset = i * SEGMENT_LENGTH
            val piece = min(SEGMENT_LENGTH, length - offset)
            when (axis) {
                Axis.X -> EdgeSegment(Point(start.x + offset, start.y - half, start.z - half), Point(piece, THICKNESS, THICKNESS))
                Axis.Y -> EdgeSegment(Point(start.x - half, start.y + offset, start.z - half), Point(THICKNESS, piece, THICKNESS))
                Axis.Z -> EdgeSegment(Point(start.x - half, start.y - half, start.z + offset), Point(THICKNESS, THICKNESS, piece))
            }
        }
    }

    /** [min]..[max] のうち [center] から [radius] 以内の、[spacing] の倍数の座標を順に渡す。 */
    private inline fun grid(
        min: Double,
        max: Double,
        center: Double,
        radius: Double,
        spacing: Double,
        action: (Double) -> Unit,
    ) {
        val from = maxOf(min, center - radius)
        val to = minOf(max, center + radius)
        var value = ceil(from / spacing) * spacing
        while (value <= to) {
            action(value)
            value += spacing
        }
    }

    private fun distanceSquared(
        a: Point,
        b: Point,
    ): Double {
        val dx = a.x - b.x
        val dy = a.y - b.y
        val dz = a.z - b.z
        return dx * dx + dy * dy + dz * dz
    }

    private enum class Axis { X, Y, Z }
}
