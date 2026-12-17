package party.morino.moripafishing.addons.regionview.render

import com.github.retrooper.packetevents.PacketEvents
import com.github.retrooper.packetevents.protocol.entity.data.EntityData
import com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes
import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes
import com.github.retrooper.packetevents.protocol.world.states.WrappedBlockState
import com.github.retrooper.packetevents.util.Vector3d
import com.github.retrooper.packetevents.util.Vector3f
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDestroyEntities
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityMetadata
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSpawnEntity
import io.github.retrooper.packetevents.util.SpigotReflectionUtil
import org.bukkit.Color
import org.bukkit.Particle
import org.bukkit.entity.Player
import party.morino.moripafishing.addons.regionview.shape.EdgeSegment
import party.morino.moripafishing.addons.regionview.shape.Point
import java.util.Optional
import java.util.UUID

/**
 * PacketEvents で、指定したプレイヤーにだけ見える表示を送る。サーバーにはエンティティを作らない。
 */
internal class RegionRenderer {
    private val blockState = WrappedBlockState.getByString(EDGE_BLOCK).globalId
    private val dust = Particle.DustOptions(Color.fromRGB(DUST_COLOR), DUST_SIZE)

    /**
     * 辺を光る Block Display として出す。
     *
     * @return 出したエンティティの ID。[destroy] で消すときに使う
     */
    fun spawnEdges(
        player: Player,
        segments: List<EdgeSegment>,
    ): IntArray {
        val manager = PacketEvents.getAPI().playerManager
        return segments
            .map { segment ->
                val id = SpigotReflectionUtil.generateEntityId()
                val origin = segment.origin
                manager.sendPacket(
                    player,
                    WrapperPlayServerSpawnEntity(
                        id,
                        Optional.of(UUID.randomUUID()),
                        EntityTypes.BLOCK_DISPLAY,
                        Vector3d(origin.x, origin.y, origin.z),
                        0f,
                        0f,
                        0f,
                        0,
                        Optional.empty(),
                    ),
                )
                manager.sendPacket(player, WrapperPlayServerEntityMetadata(id, metadata(segment.size)))
                id
            }.toIntArray()
    }

    /** [spawnEdges] で出したエンティティを消す。 */
    fun destroy(
        player: Player,
        ids: IntArray,
    ) {
        if (ids.isNotEmpty()) PacketEvents.getAPI().playerManager.sendPacket(player, WrapperPlayServerDestroyEntities(*ids))
    }

    /** 面の格子点に dust パーティクルを出す。遠くからも見えるよう `force` で送る。 */
    fun showDust(
        player: Player,
        points: List<Point>,
    ) {
        points.forEach { player.spawnParticle(Particle.DUST, it.x, it.y, it.z, 1, 0.0, 0.0, 0.0, 0.0, dust, true) }
    }

    private fun metadata(size: Point): List<EntityData<*>> =
        listOf(
            EntityData(DisplayMetadata.SHARED_FLAGS, EntityDataTypes.BYTE, DisplayMetadata.GLOWING_FLAG),
            EntityData(DisplayMetadata.SCALE, EntityDataTypes.VECTOR3F, Vector3f(size.x.toFloat(), size.y.toFloat(), size.z.toFloat())),
            EntityData(DisplayMetadata.BRIGHTNESS_OVERRIDE, EntityDataTypes.INT, FULL_BRIGHTNESS),
            EntityData(DisplayMetadata.VIEW_RANGE, EntityDataTypes.FLOAT, VIEW_RANGE),
            EntityData(DisplayMetadata.GLOW_COLOR_OVERRIDE, EntityDataTypes.INT, GLOW_COLOR),
            EntityData(DisplayMetadata.BLOCK_STATE, EntityDataTypes.BLOCK_STATE, blockState),
        )

    private companion object {
        const val EDGE_BLOCK = "minecraft:light_blue_concrete"
        const val GLOW_COLOR = 0x55FFFF
        const val DUST_COLOR = 0x55FFFF
        const val DUST_SIZE = 1.0f

        // ブロック光・空の光とも 15
        const val FULL_BRIGHTNESS = (15 shl 4) or (15 shl 20)

        // 既定 (1.0) の 4 倍 (およそ 256 ブロック) まで描く
        const val VIEW_RANGE = 4.0f
    }
}
