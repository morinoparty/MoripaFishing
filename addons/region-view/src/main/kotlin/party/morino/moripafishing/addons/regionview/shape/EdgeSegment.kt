package party.morino.moripafishing.addons.regionview.shape

/**
 * 辺の一部を描く細長い直方体。Block Display を [origin] に置き、[size] に拡大して表す。
 *
 * @property origin 直方体の最小の角
 * @property size 各軸の大きさ
 */
internal data class EdgeSegment(
    val origin: Point,
    val size: Point,
)
