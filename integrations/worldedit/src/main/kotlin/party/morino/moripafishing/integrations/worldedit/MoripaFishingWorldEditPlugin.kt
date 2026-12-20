package party.morino.moripafishing.integrations.worldedit

import com.charleskorn.kaml.Yaml
import com.charleskorn.kaml.YamlConfiguration
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents
import org.bukkit.plugin.java.JavaPlugin
import party.morino.moripafishing.api.MoripaFishingAPIProvider
import java.io.File

/**
 * MoripaFishing の WorldEdit Integration プラグイン。
 *
 * WorldEdit で選択した範囲だけを残した釣りワールドを作る `/regionworld create` を提供する。
 * コア (`MoripaFishing`) と WorldEdit に依存し、ワールドの作成には WorldLifecycle Integration が必要。
 */
open class MoripaFishingWorldEditPlugin : JavaPlugin() {
    // 未知キーを無視する寛容な YAML
    private val yaml = Yaml(configuration = YamlConfiguration(strictMode = false))
    private val copier = RegionCopier(this)

    override fun onEnable() {
        val config = loadConfig()
        lifecycleManager.registerEventHandler(LifecycleEvents.COMMANDS) { event ->
            val worlds = MoripaFishingAPIProvider.get().getWorldManager()
            val creator = RegionWorldCreator(worlds, WorldEditSelectionReader(), copier, config)
            event.registrar().register(regionWorldCommand(creator), "Create a fishing world from a WorldEdit selection")
        }
    }

    override fun onDisable() {
        if (copier.isRunning) logger.warning("The server stopped while copying a selection. The new fishing world is incomplete.")
        copier.cancel()
    }

    private fun loadConfig(): RegionWorldConfig {
        dataFolder.mkdirs()
        val file = File(dataFolder, "config.yml")
        if (!file.exists()) file.writeText(yaml.encodeToString(RegionWorldConfig.serializer(), RegionWorldConfig()))
        return runCatching { yaml.decodeFromString(RegionWorldConfig.serializer(), file.readText()) }
            .getOrElse { error ->
                logger.warning("Failed to parse config.yml (${error.message}); falling back to defaults.")
                RegionWorldConfig()
            }
    }
}
