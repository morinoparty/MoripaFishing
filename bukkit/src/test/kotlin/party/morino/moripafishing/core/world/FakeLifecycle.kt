package party.morino.moripafishing.core.world

import net.kyori.adventure.key.Key
import org.bukkit.event.world.WorldLoadEvent
import org.mockbukkit.mockbukkit.ServerMock
import party.morino.moripafishing.api.config.world.BorderConfig
import party.morino.moripafishing.api.config.world.GenerationLimit
import party.morino.moripafishing.api.core.world.spi.WorldLifecycle

/** MockBukkit 上でワールドを作成・アンロードする [WorldLifecycle]。 */
internal class FakeLifecycle(
    private val server: ServerMock,
    private val generators: Set<String> = setOf("void", "normal"),
) : WorldLifecycle {
    val created = mutableListOf<Pair<Key, String>>()

    /** 作成時に受け取ったボーダーと生成範囲 (ワールドキーごと)。 */
    val trims = mutableMapOf<Key, Pair<BorderConfig?, GenerationLimit?>>()
    var failCreate = false
    var failUnload = false

    override fun getGeneratorIds(): Set<String> = generators

    override fun createWorld(
        worldKey: Key,
        generatorId: String,
        border: BorderConfig?,
        generationLimit: GenerationLimit?,
    ): Boolean {
        if (failCreate || generatorId !in generators || server.getWorld(worldKey) != null) return false
        created += worldKey to generatorId
        trims[worldKey] = border to generationLimit
        val world = mockWorld(worldKey)
        server.addWorld(world)
        server.pluginManager.callEvent(WorldLoadEvent(world))
        return true
    }

    override fun unloadWorld(worldKey: Key): Boolean {
        val world = server.getWorld(worldKey)
        return !failUnload && world != null && server.unloadWorld(world, false)
    }
}
