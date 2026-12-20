package party.morino.moripafishing.integrations.worldedit

import org.bukkit.World

/**
 * プレイヤーが選択した範囲。読み取った時点の内容で、後から選択を変えても影響を受けない。
 */
internal interface Selection {
    /** 選択したワールド。 */
    val world: World

    /** 選択範囲を囲む直方体。 */
    val bounds: RegionBounds

    /**
     * [part] のうち選択範囲に含まれるブロック・バイオーム・ブロックエンティティを、[target] の同じ座標へコピーする。
     * コピー元とコピー先のチャンクをロードした状態で、メインスレッドから呼ぶ。
     */
    fun copy(
        part: RegionBounds,
        target: World,
    )
}
