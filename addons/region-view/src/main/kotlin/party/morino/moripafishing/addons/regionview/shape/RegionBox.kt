package party.morino.moripafishing.addons.regionview.shape

import party.morino.moripafishing.api.config.world.WorldBinding

/**
 * 表示する直方体。各面の座標をブロックの境界で持つ ([maxY] は残すブロックの上面)。
 *
 * @property minX 西の面の X 座標
 * @property maxX 東の面の X 座標
 * @property minY 底面の Y 座標
 * @property maxY 上面の Y 座標
 * @property minZ 北の面の Z 座標
 * @property maxZ 南の面の Z 座標
 */
internal data class RegionBox(
    val minX: Double,
    val maxX: Double,
    val minY: Double,
    val maxY: Double,
    val minZ: Double,
    val maxZ: Double,
) {
    companion object {
        /**
         * 管理ワールドで生成後に残る範囲 (ボーダーを生成範囲の余白だけ広げた正方形と Y 範囲) から作る。
         * ボーダーが無い管理ワールドと外部ワールドは範囲を決められないため `null`。
         * 生成範囲が無い場合はボーダーそのものと、ワールドの高さ全体 ([worldMinY] 以上 [worldMaxY] 未満) を使う。
         */
        fun of(
            binding: WorldBinding,
            worldMinY: Int,
            worldMaxY: Int,
        ): RegionBox? {
            val managed = binding as? WorldBinding.Managed ?: return null
            val border = managed.border ?: return null
            val limit = managed.generationLimit
            val half = border.size / 2 + (limit?.margin ?: 0)
            return RegionBox(
                minX = border.centerX - half,
                maxX = border.centerX + half,
                minY = (limit?.minY ?: worldMinY).toDouble(),
                maxY = (limit?.maxY?.plus(1) ?: worldMaxY).toDouble(),
                minZ = border.centerZ - half,
                maxZ = border.centerZ + half,
            )
        }
    }
}
