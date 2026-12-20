package party.morino.moripafishing.integrations.worldedit

import com.mojang.brigadier.Command
import com.mojang.brigadier.arguments.StringArgumentType
import com.mojang.brigadier.tree.LiteralCommandNode
import io.papermc.paper.command.brigadier.CommandSourceStack
import io.papermc.paper.command.brigadier.Commands
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder
import org.bukkit.entity.Player
import party.morino.moripafishing.api.model.world.FishingWorldId

/** `/regionworld create` の権限ノード。`paper-plugin.yml` (build.gradle.kts) の宣言と揃える。 */
internal const val CREATE_PERMISSION = "moripafishing.integration.worldedit.create"

/**
 * `/regionworld create <id>` コマンドのツリーを作る。WorldEdit の選択範囲から釣りワールドを作る。
 */
internal fun regionWorldCommand(creator: RegionWorldCreator): LiteralCommandNode<CommandSourceStack> =
    Commands
        .literal("regionworld")
        .requires { it.sender.hasPermission(CREATE_PERMISSION) && it.executor is Player }
        .then(
            Commands.literal("create").then(
                Commands.argument("id", StringArgumentType.word()).executes { context ->
                    create(creator, context.source.executor as Player, StringArgumentType.getString(context, "id"))
                    Command.SINGLE_SUCCESS
                },
            ),
        ).build()

private fun create(
    creator: RegionWorldCreator,
    player: Player,
    id: String,
) {
    val name = Placeholder.unparsed("id", id)
    val result =
        creator.create(player, FishingWorldId(id)) { success ->
            player.sendRichMessage(
                if (success) {
                    "<green>Finished copying the selection to <id>."
                } else {
                    "<red>Failed to copy the selection to <id>. The world is incomplete. See the server log."
                },
                name,
            )
        }
    player.sendRichMessage(messageOf(result), name)
}

private fun messageOf(result: CreateResult): String =
    when (result) {
        CreateResult.STARTED -> "<green>Created world <id>. Copying the selection..."
        CreateResult.BUSY -> "<red>Another selection is still being copied."
        CreateResult.NO_SELECTION -> "<red>Select a region with WorldEdit first."
        CreateResult.TOO_LARGE -> "<red>The selection is larger than maxBlocks in config.yml."
        CreateResult.OUTSIDE_SELECTION -> "<red>Stand inside the selection. Your position becomes the spawn."
        CreateResult.NO_VOID_GENERATOR -> "<red>The void generator is not available. Install the WorldLifecycle integration."
        CreateResult.ALREADY_DEFINED -> "<red>World <id> is already defined."
        CreateResult.FOLDER_EXISTS -> "<red>The folder of a deleted world <id> still exists. Delete it or use another ID."
        CreateResult.CREATION_FAILED -> "<red>Failed to create world <id>. See the server log."
    }
