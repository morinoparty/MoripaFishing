package party.morino.moripafishing.addons.regionview

import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerChangedWorldEvent
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.event.player.PlayerRespawnEvent
import party.morino.moripafishing.addons.regionview.render.RegionRenderer
import party.morino.moripafishing.addons.regionview.shape.BoxGeometry
import party.morino.moripafishing.addons.regionview.shape.Point
import party.morino.moripafishing.addons.regionview.shape.RegionBox
import party.morino.moripafishing.api.config.world.WorldBinding
import party.morino.moripafishing.api.core.world.FishingWorld
import party.morino.moripafishing.api.core.world.WorldManager
import party.morino.moripafishing.api.model.world.FishingWorldId
import java.util.UUID

/**
 * プレイヤーごとに、どの釣りワールドの範囲を表示しているかを管理する。メインスレッドから使う。
 *
 * クライアントはワールドの移動やリスポーンで偽エンティティを捨てるため、そのときは送り直す。
 * 設定の変更を知らせるイベントは無いため、[tick] で範囲を比べて変わっていれば送り直す。
 *
 * @property worlds 釣りワールドの管理
 * @property renderer 表示の送信
 */
internal class RegionViewer(
    private val worlds: WorldManager,
    private val renderer: RegionRenderer,
) : Listener {
    private val sessions = mutableMapOf<UUID, Session>()

    /**
     * [world] の範囲の表示を切り替える。同じワールドを表示中なら消し、それ以外なら表示する。
     * 表示中の別のワールドの表示は消す。
     */
    fun toggle(
        player: Player,
        world: FishingWorld,
    ): ToggleResult {
        val current = sessions[player.uniqueId]
        hide(player)
        val binding = world.getConfig().world
        val result =
            when {
                current?.worldId == world.getId() -> ToggleResult.HIDDEN
                // 範囲を決められるのは、ボーダーを管理している管理ワールドだけ
                binding !is WorldBinding.Managed || binding.border == null -> ToggleResult.UNAVAILABLE
                else -> ToggleResult.SHOWN
            }
        if (result == ToggleResult.SHOWN) {
            val session = Session(world.getId())
            sessions[player.uniqueId] = session
            refresh(player, session)
        }
        return result
    }

    /** 表示を消す。 */
    fun hide(player: Player) {
        sessions.remove(player.uniqueId)?.let { renderer.destroy(player, it.entityIds) }
    }

    /** すべてのプレイヤーの表示を消す。 */
    fun hideAll() {
        sessions.keys
            .toList()
            .mapNotNull(Bukkit::getPlayer)
            .forEach(::hide)
        sessions.clear()
    }

    /** 範囲の変化と送り直しを確認し、近くの面に dust を出す。 */
    fun tick() {
        sessions.toList().forEach { (uuid, session) ->
            val player = Bukkit.getPlayer(uuid) ?: return@forEach
            refresh(player, session)
            val box = session.box ?: return@forEach
            if (session.sent) {
                val location = player.location
                val viewer = Point(location.x, location.y, location.z)
                renderer.showDust(player, BoxGeometry.facePoints(box, viewer, DUST_RADIUS, DUST_SPACING, DUST_LIMIT))
            }
        }
    }

    @EventHandler
    fun onChangedWorld(event: PlayerChangedWorldEvent) {
        sessions[event.player.uniqueId]?.forget()
    }

    @EventHandler
    fun onRespawn(event: PlayerRespawnEvent) {
        sessions[event.player.uniqueId]?.forget()
    }

    @EventHandler
    fun onQuit(event: PlayerQuitEvent) {
        sessions.remove(event.player.uniqueId)
    }

    /**
     * 表示中のワールドにいれば、範囲が変わったときや未送信のときに辺を送り直す。
     * ワールドが削除された場合や範囲を決められなくなった場合は表示をやめる。
     */
    private fun refresh(
        player: Player,
        session: Session,
    ) {
        val world = worlds.getWorld(session.worldId) ?: return hide(player)
        // 未ロードのワールドはロードされるまで待つ
        val bukkitWorld = Bukkit.getWorld(world.getWorldKey()) ?: return
        val box = RegionBox.of(world.getConfig().world, bukkitWorld.minHeight, bukkitWorld.maxHeight) ?: return hide(player)
        if (player.world != bukkitWorld || session.sent && session.box == box) return
        renderer.destroy(player, session.entityIds)
        session.box = box
        session.entityIds = renderer.spawnEdges(player, BoxGeometry.edges(box))
        session.sent = true
    }

    /**
     * 表示中の状態。
     *
     * @property worldId 表示している釣りワールド
     * @property box 最後に送った範囲
     * @property entityIds 最後に送った偽エンティティの ID
     * @property sent クライアントが偽エンティティを持っているかどうか
     */
    private class Session(
        val worldId: FishingWorldId,
        var box: RegionBox? = null,
        var entityIds: IntArray = IntArray(0),
        var sent: Boolean = false,
    ) {
        /** クライアントが偽エンティティを捨てたときに呼ぶ。次の [tick] で送り直す。 */
        fun forget() {
            entityIds = IntArray(0)
            sent = false
        }
    }

    private companion object {
        const val DUST_RADIUS = 24.0
        const val DUST_SPACING = 2.0
        const val DUST_LIMIT = 400
    }
}
