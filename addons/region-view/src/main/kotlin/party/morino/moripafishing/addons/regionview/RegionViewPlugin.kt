package party.morino.moripafishing.addons.regionview

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents
import org.bukkit.plugin.java.JavaPlugin
import party.morino.moripafishing.addons.regionview.command.regionViewCommand
import party.morino.moripafishing.addons.regionview.render.RegionRenderer
import party.morino.moripafishing.api.MoripaFishingAPIProvider

/**
 * MoripaFishing の範囲表示 Addon。
 *
 * 釣りワールドのボーダーと生成範囲 (`generationLimit`) の直方体を、コマンドを実行したプレイヤーにだけ表示する。
 * 辺は PacketEvents で送る光る Block Display、面は近くだけに出す dust パーティクルで描く。
 * コア (`MoripaFishing`) の公開 API (`:api`) と PacketEvents に依存する。
 */
class RegionViewPlugin : JavaPlugin() {
    private var viewer: RegionViewer? = null

    override fun onEnable() {
        val worlds = MoripaFishingAPIProvider.get().getWorldManager()
        val viewer = RegionViewer(worlds, RegionRenderer())
        this.viewer = viewer
        server.pluginManager.registerEvents(viewer, this)
        server.scheduler.runTaskTimer(this, Runnable { viewer.tick() }, TICK_INTERVAL, TICK_INTERVAL)
        lifecycleManager.registerEventHandler(LifecycleEvents.COMMANDS) { event ->
            event.registrar().register(regionViewCommand(worlds, viewer), "Show the region of a fishing world")
        }
    }

    override fun onDisable() {
        viewer?.hideAll()
    }

    private companion object {
        const val TICK_INTERVAL = 10L
    }
}
