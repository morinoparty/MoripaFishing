package party.morino.moripafishing.integrations.worldlifecycle

import net.kyori.adventure.key.Key
import org.bukkit.Bukkit
import org.bukkit.NamespacedKey
import org.bukkit.World
import org.bukkit.WorldCreator
import org.bukkit.WorldType
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.world.WorldInitEvent
import party.morino.moripafishing.api.config.world.BorderConfig
import party.morino.moripafishing.api.config.world.GenerationLimit
import party.morino.moripafishing.api.core.world.spi.WorldLifecycle
import party.morino.moripafishing.integrations.worldlifecycle.biome.ConstBiomeGenerator
import party.morino.moripafishing.integrations.worldlifecycle.generator.GeneratorRepository
import party.morino.moripafishing.integrations.worldlifecycle.trim.TrimBounds
import party.morino.moripafishing.integrations.worldlifecycle.trim.TrimPopulator
import java.util.logging.Logger

/**
 * [GeneratorRepository] の定義を使って Bukkit ワールドを作成・アンロードする [WorldLifecycle]。
 * [getGeneratorIds] は任意のスレッドから (読み込み済みの不変マップを返すだけ)、それ以外はメインスレッドから呼ばれる。
 *
 * 生成範囲を指定して作成したワールドには、`WorldInitEvent` で [TrimPopulator] を追加する。
 * `WorldInitEvent` はチャンクの生成より前に `Bukkit.createWorld` の中で発火するため、最初のチャンクから削れる。
 *
 * @property repository ジェネレーター定義
 * @property logger ログの出力先
 * @property worldFactory ワールドを作る関数。作成中に `WorldInitEvent` を発火すること (既定: `Bukkit.createWorld`)
 */
internal class BukkitWorldLifecycle(
    private val repository: GeneratorRepository,
    private val logger: Logger,
    private val worldFactory: (WorldCreator) -> World? = Bukkit::createWorld,
) : WorldLifecycle,
    Listener {
    // 作成中のワールドに追加するポピュレーター (ワールドキーの文字列ごと)。NamespacedKey と Key はハッシュが一致しないため文字列で引く
    private val pendingTrims = mutableMapOf<String, TrimPopulator>()

    override fun getGeneratorIds(): Set<String> = repository.ids()

    override fun createWorld(
        worldKey: Key,
        generatorId: String,
        border: BorderConfig?,
        generationLimit: GenerationLimit?,
    ): Boolean {
        val data = repository.get(generatorId)
        if (data == null || Bukkit.getWorld(worldKey) != null) return false
        val creator =
            WorldCreator(NamespacedKey(worldKey.namespace(), worldKey.value()))
                .generator(data.generator)
                .let { c -> data.generatorSetting?.let { c.generatorSettings(it) } ?: c }
                .let { c -> data.type?.let { c.type(WorldType.valueOf(it)) } ?: c }
                .biomeProvider(data.biomeProvider?.let { ConstBiomeGenerator(it) })
        TrimBounds.of(border, generationLimit)?.let { pendingTrims[worldKey.asString()] = TrimPopulator(it) }
        val world =
            try {
                worldFactory(creator)
            } finally {
                pendingTrims.remove(worldKey.asString())
            }
        if (world == null) {
            logger.warning("Failed to create world ${worldKey.asString()}")
        } else {
            logger.info("Created world ${worldKey.asString()} with generator $generatorId")
        }
        return world != null
    }

    @EventHandler
    fun onWorldInit(event: WorldInitEvent) {
        // 既存のポピュレーター (ジェネレーター由来) の後に追加し、装飾まで終えたチャンクを削る
        pendingTrims.remove(event.world.key.asString())?.let { event.world.populators += it }
    }

    override fun unloadWorld(worldKey: Key): Boolean {
        val world = Bukkit.getWorld(worldKey) ?: return false
        return Bukkit.unloadWorld(world, false)
    }
}
