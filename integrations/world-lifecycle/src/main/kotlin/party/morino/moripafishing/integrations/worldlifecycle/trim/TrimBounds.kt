package party.morino.moripafishing.integrations.worldlifecycle.trim

import party.morino.moripafishing.api.config.world.BorderConfig
import party.morino.moripafishing.api.config.world.GenerationLimit

/**
 * 生成後のチャンクに残すブロックの範囲。ボーダーの正方形と重なる列の、[minY]..[maxY] のブロックだけを残す。
 * 生成スレッドから参照されるため不変にする。
 *
 * @property minX 残す範囲の西端の X 座標
 * @property maxX 残す範囲の東端の X 座標
 * @property minZ 残す範囲の北端の Z 座標
 * @property maxZ 残す範囲の南端の Z 座標
 * @property minY 残す範囲の下端の Y 座標 (含む)
 * @property maxY 残す範囲の上端の Y 座標 (含む)
 */
internal data class TrimBounds(
    val minX: Double,
    val maxX: Double,
    val minZ: Double,
    val maxZ: Double,
    val minY: Int,
    val maxY: Int,
) {
    /** ブロック列 (x, z) が範囲と重なるかどうか。ボーダーにかかる列は残す。 */
    fun keepsColumn(
        x: Int,
        z: Int,
    ): Boolean = x + 1 > minX && x < maxX && z + 1 > minZ && z < maxZ

    /**
     * 列 (x, z) のうち空気にする Y の範囲。ワールドの高さ [bottom] 以上 [top] 未満に収めて返す。
     */
    fun clearRanges(
        x: Int,
        z: Int,
        bottom: Int,
        top: Int,
    ): List<IntRange> {
        if (!keepsColumn(x, z)) return listOf(bottom until top)
        val below = bottom until minOf(minY, top)
        // maxY + 1 が Int の上限を超えないよう、ワールドの上端以上なら上側は削らない
        val above = if (maxY >= top - 1) IntRange.EMPTY else maxOf(maxY + 1, bottom) until top
        return listOf(below, above).filterNot { it.isEmpty() }
    }

    companion object {
        /**
         * ボーダーを余白だけ広げた範囲と生成範囲から作る。[limit] が `null` の場合は削らないため `null`。
         * [border] が `null` の場合は水平方向には削らない。
         */
        fun of(
            border: BorderConfig?,
            limit: GenerationLimit?,
        ): TrimBounds? {
            if (limit == null) return null
            // ボーダーの外側に margin だけ地形を残す。ボーダーが無い場合は水平方向に削らない
            val half = border?.let { it.size / 2 + limit.margin } ?: Double.POSITIVE_INFINITY
            val centerX = border?.centerX ?: 0.0
            val centerZ = border?.centerZ ?: 0.0
            return TrimBounds(
                minX = centerX - half,
                maxX = centerX + half,
                minZ = centerZ - half,
                maxZ = centerZ + half,
                minY = limit.minY,
                maxY = limit.maxY,
            )
        }
    }
}
