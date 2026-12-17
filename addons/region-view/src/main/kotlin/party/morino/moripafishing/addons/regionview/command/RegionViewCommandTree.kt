package party.morino.moripafishing.addons.regionview.command

import com.mojang.brigadier.Command
import com.mojang.brigadier.arguments.StringArgumentType
import com.mojang.brigadier.tree.LiteralCommandNode
import io.papermc.paper.command.brigadier.CommandSourceStack
import io.papermc.paper.command.brigadier.Commands
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder
import org.bukkit.entity.Player
import party.morino.moripafishing.addons.regionview.RegionViewPermissions
import party.morino.moripafishing.addons.regionview.RegionViewer
import party.morino.moripafishing.addons.regionview.ToggleResult
import party.morino.moripafishing.api.core.world.WorldManager
import party.morino.moripafishing.api.model.world.FishingWorldId

/**
 * `/regionview` コマンドのツリーを作る。
 *
 * - `/regionview <world>`: 釣りワールドの範囲 (ボーダーと生成範囲) の表示を切り替える
 * - `/regionview off`: 表示を消す
 */
internal fun regionViewCommand(
    worlds: WorldManager,
    viewer: RegionViewer,
): LiteralCommandNode<CommandSourceStack> =
    Commands
        .literal("regionview")
        .requires { it.sender.hasPermission(RegionViewPermissions.USE) && it.executor is Player }
        .then(
            Commands.literal("off").executes { context ->
                val player = context.source.executor as Player
                viewer.hide(player)
                player.sendRichMessage("<gray>Region view hidden.")
                Command.SINGLE_SUCCESS
            },
        ).then(
            Commands
                .argument("world", StringArgumentType.word())
                .suggests { _, builder ->
                    worlds
                        .getWorlds()
                        .map { it.getId().value }
                        .filter { it.startsWith(builder.remainingLowerCase) }
                        .forEach(builder::suggest)
                    builder.buildFuture()
                }.executes { context ->
                    val player = context.source.executor as Player
                    val id = StringArgumentType.getString(context, "world")
                    val world = worlds.getWorld(FishingWorldId(id))
                    val name = Placeholder.unparsed("world", id)
                    val message =
                        when (world?.let { viewer.toggle(player, it) }) {
                            null -> "<red>Unknown fishing world <world>."
                            ToggleResult.SHOWN -> "<green>Showing the region of <world>."
                            ToggleResult.HIDDEN -> "<gray>Region view of <world> hidden."
                            ToggleResult.UNAVAILABLE -> "<red><world> has no region to show (external world or no border)."
                        }
                    player.sendRichMessage(message, name)
                    Command.SINGLE_SUCCESS
                },
        ).build()
