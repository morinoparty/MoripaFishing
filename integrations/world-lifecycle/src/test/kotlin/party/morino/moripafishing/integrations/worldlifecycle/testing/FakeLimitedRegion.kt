package party.morino.moripafishing.integrations.worldlifecycle.testing

import org.bukkit.Material
import org.bukkit.generator.LimitedRegion
import java.lang.reflect.Proxy

/**
 * ブロックの種類だけを保持する [LimitedRegion]。`getType(x, y, z)` と `setType(x, y, z, Material)` 以外は使えない。
 * [LimitedRegion] はメソッドが多いため、必要なものだけを [Proxy] で実装する。
 *
 * @param fill 何も置いていない座標の種類
 */
internal class FakeLimitedRegion(
    private val fill: Material,
) {
    private val placed = mutableMapOf<Triple<Int, Int, Int>, Material>()

    /** `setType` が呼ばれた回数 */
    var setCount = 0
        private set

    val region: LimitedRegion =
        Proxy.newProxyInstance(LimitedRegion::class.java.classLoader, arrayOf(LimitedRegion::class.java)) { _, method, args ->
            val types = method.parameterTypes.toList()
            when {
                method.name == "getType" && types == listOf(Int::class.java, Int::class.java, Int::class.java) ->
                    typeAt(args[0] as Int, args[1] as Int, args[2] as Int)
                method.name == "setType" && types == listOf(Int::class.java, Int::class.java, Int::class.java, Material::class.java) -> {
                    placed[Triple(args[0] as Int, args[1] as Int, args[2] as Int)] = args[3] as Material
                    setCount++
                    null
                }
                else -> throw UnsupportedOperationException("FakeLimitedRegion does not support ${method.name}")
            }
        } as LimitedRegion

    /** 座標のブロックの種類。 */
    fun typeAt(
        x: Int,
        y: Int,
        z: Int,
    ): Material = placed[Triple(x, y, z)] ?: fill
}
