package party.morino.moripafishing.integrations.worldedit

import net.kyori.adventure.key.Key
import org.bukkit.NamespacedKey
import org.bukkit.WorldCreator
import org.mockbukkit.mockbukkit.ServerMock
import party.morino.moripafishing.api.config.world.FishingWorldConfig
import party.morino.moripafishing.api.config.world.GenerationLimit
import party.morino.moripafishing.api.config.world.WorldBinding
import party.morino.moripafishing.api.core.world.FishingWorld
import party.morino.moripafishing.api.core.world.WorldManager
import party.morino.moripafishing.api.model.world.FishingWorldId
import party.morino.moripafishing.api.model.world.WeatherType

/** 定義をメモリーに持ち、[server] に Bukkit ワールドを作る [WorldManager]。 */
internal class FakeWorldManager(
    private val server: ServerMock,
    private val generators: Set<String> = setOf("void"),
    private val creatable: Boolean = true,
) : WorldManager {
    val configs = mutableMapOf<FishingWorldId, FishingWorldConfig>()

    override fun getDefaultWorldId(): FishingWorldId = error("not used")

    override fun getWorlds(): List<FishingWorld> = configs.keys.mapNotNull(::getWorld)

    override fun getWorld(id: FishingWorldId): FishingWorld? {
        if (id !in configs) return null
        return object : FishingWorld {
            override fun getId(): FishingWorldId = id

            override fun getWorldKey(): Key = keyOf(id)

            override fun getConfig(): FishingWorldConfig = configs.getValue(id)

            override fun getWeather(): WeatherType = error("not used")
        }
    }

    override fun getWorldByKey(worldKey: Key): FishingWorld? = error("not used")

    override fun getGeneratorIds(): Set<String> = generators

    override fun createWorld(
        id: FishingWorldId,
        generatorId: String,
        generationLimit: GenerationLimit?,
    ): Boolean {
        if (!creatable) return false
        configs[id] = FishingWorldConfig(id = id, name = emptyMap(), world = WorldBinding.Managed(generator = generatorId))
        server.createWorld(WorldCreator(keyOf(id)))
        return true
    }

    override fun deleteWorld(id: FishingWorldId): Boolean = error("not used")

    override fun updateWorldConfig(config: FishingWorldConfig): Boolean {
        configs[config.id] = config
        return true
    }

    override fun reload() = error("not used")

    private fun keyOf(id: FishingWorldId) = NamespacedKey("moripafishing", id.value)
}
