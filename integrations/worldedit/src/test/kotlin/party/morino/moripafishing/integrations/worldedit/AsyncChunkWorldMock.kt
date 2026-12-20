package party.morino.moripafishing.integrations.worldedit

import org.bukkit.Chunk
import org.bukkit.WorldCreator
import org.bukkit.plugin.Plugin
import org.mockbukkit.mockbukkit.world.WorldMock
import java.util.concurrent.CompletableFuture

/** MockBukkit が実装していない `getChunkAtAsync` (すぐに完了する) とチャンクのチケットを補う [WorldMock]。 */
internal class AsyncChunkWorldMock(
    name: String,
) : WorldMock(WorldCreator(name)) {
    /** 解放されていないチケットの座標。 */
    val tickets = mutableSetOf<Pair<Int, Int>>()

    override fun getChunkAtAsync(
        x: Int,
        z: Int,
        gen: Boolean,
        urgent: Boolean,
    ): CompletableFuture<Chunk> = CompletableFuture.completedFuture(getChunkAt(x, z))

    override fun addPluginChunkTicket(
        x: Int,
        z: Int,
        plugin: Plugin,
    ): Boolean = tickets.add(x to z)

    override fun removePluginChunkTicket(
        x: Int,
        z: Int,
        plugin: Plugin,
    ): Boolean = tickets.remove(x to z)
}
