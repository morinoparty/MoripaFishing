package party.morino.moripafishing.integrations.worldedit

import org.bukkit.World

/** コピーを求められた範囲を記録する [Selection]。[failure] を指定すると代わりに例外を投げる。 */
internal class FakeSelection(
    override val world: World,
    override val bounds: RegionBounds,
    private val failure: Exception? = null,
) : Selection {
    val copied = mutableListOf<RegionBounds>()

    override fun copy(
        part: RegionBounds,
        target: World,
    ) {
        failure?.let { throw it }
        copied += part
    }
}
