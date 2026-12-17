package party.morino.moripafishing.api.config.world

import kotlinx.serialization.Serializable

/**
 * 生成後のチャンクを削る範囲。管理ワールドのチャンクは通常どおり生成したあと、ワールドボーダーを [margin] だけ
 * 広げた正方形の外と、[minY]..[maxY] の外のブロックを空気にする。エンティティは取り除かない。
 *
 * @property minY 残す範囲の下端の Y 座標 (含む)
 * @property maxY 残す範囲の上端の Y 座標 (含む)。[minY] 以上であること
 * @property margin ボーダーの外側に地形を残す幅 (ブロック)。0 以上であること。ボーダーの際で地形が途切れて見えないようにする
 */
@Serializable
data class GenerationLimit(
    val minY: Int,
    val maxY: Int,
    val margin: Int = 0,
) {
    init {
        require(minY <= maxY) { "generation limit minY must not exceed maxY: $minY > $maxY" }
        require(margin >= 0) { "generation limit margin must not be negative: $margin" }
    }
}
