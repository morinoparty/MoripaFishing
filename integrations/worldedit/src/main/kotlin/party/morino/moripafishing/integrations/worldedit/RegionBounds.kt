package party.morino.moripafishing.integrations.worldedit

import party.morino.moripafishing.api.config.world.BorderConfig

/**
 * ブロック座標の直方体。両端のブロックを含む。
 */
internal data class RegionBounds(
    val minX: Int,
    val minY: Int,
    val minZ: Int,
    val maxX: Int,
    val maxY: Int,
    val maxZ: Int,
) {
    private val width = maxX - minX + 1
    private val length = maxZ - minZ + 1

    /** 含まれるブロックの数。 */
    val volume: Long = width.toLong() * (maxY - minY + 1) * length

    /** 水平方向を囲む最小の正方形のボーダー。バニラのボーダーは正方形だけなので、長い辺に合わせる。 */
    fun enclosingBorder(): BorderConfig =
        BorderConfig(
            centerX = minX + width / 2.0,
            centerZ = minZ + length / 2.0,
            size = maxOf(width, length).toDouble(),
        )

    /** ブロック列 (x, z) が水平方向の範囲に入っているかどうか。 */
    fun containsColumn(
        x: Int,
        z: Int,
    ): Boolean = x in minX..maxX && z in minZ..maxZ

    /** 範囲をチャンクの列ごとに分ける。 */
    fun splitByChunk(): List<RegionBounds> =
        split(minX, maxX).flatMap { xs ->
            split(minZ, maxZ).map { zs -> copy(minX = xs.first, maxX = xs.last, minZ = zs.first, maxZ = zs.last) }
        }

    /** 範囲をチャンクセクションの高さごとに、下から順に分ける。 */
    fun splitBySection(): List<RegionBounds> = split(minY, maxY).map { copy(minY = it.first, maxY = it.last) }

    /** [min]..[max] を 16 の倍数の境界で分ける。 */
    private fun split(
        min: Int,
        max: Int,
    ): List<IntRange> =
        ((min shr CHUNK_SHIFT)..(max shr CHUNK_SHIFT)).map { chunk ->
            val start = chunk shl CHUNK_SHIFT
            maxOf(min, start)..minOf(max, start + CHUNK_LAST)
        }

    private companion object {
        const val CHUNK_SHIFT = 4
        const val CHUNK_LAST = 15
    }
}
