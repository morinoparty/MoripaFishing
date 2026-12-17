package party.morino.moripafishing.integrations.worldlifecycle.testing

import org.bukkit.generator.WorldInfo
import java.lang.reflect.Proxy

/**
 * 高さだけを持つ [WorldInfo]。`getMinHeight` と `getMaxHeight` 以外は使えない。
 */
internal object FakeWorldInfo {
    fun of(
        minHeight: Int,
        maxHeight: Int,
    ): WorldInfo =
        Proxy.newProxyInstance(WorldInfo::class.java.classLoader, arrayOf(WorldInfo::class.java)) { _, method, _ ->
            when (method.name) {
                "getMinHeight" -> minHeight
                "getMaxHeight" -> maxHeight
                else -> throw UnsupportedOperationException("FakeWorldInfo does not support ${method.name}")
            }
        } as WorldInfo
}
