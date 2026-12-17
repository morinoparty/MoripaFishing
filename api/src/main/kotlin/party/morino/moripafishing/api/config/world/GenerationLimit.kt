package party.morino.moripafishing.api.config.world

import kotlinx.serialization.Serializable

/**
 * 生成後のチャンクを削る範囲。管理ワールドのチャンクは通常どおり生成したあと、ワールドボーダーの外と
 * [minY]..[maxY] の外のブロックを空気にする。エンティティは取り除かない。
 *
 * @property minY 残す範囲の下端の Y 座標 (含む)
 * @property maxY 残す範囲の上端の Y 座標 (含む)。[minY] 以上であること
 */
@Serializable
data class GenerationLimit(
    val minY: Int,
    val maxY: Int,
) {
    init {
        require(minY <= maxY) { "generation limit minY must not exceed maxY: $minY > $maxY" }
    }
}
