package party.morino.moripafishing.integrations.worldedit

import org.bukkit.Bukkit
import org.bukkit.entity.Player
import party.morino.moripafishing.api.config.world.WorldBinding
import party.morino.moripafishing.api.core.world.WorldManager
import party.morino.moripafishing.api.model.world.FishingWorldId
import party.morino.moripafishing.api.model.world.SpawnPoint
import java.io.File

/**
 * 選択範囲だけを残した釣りワールドを作る。
 *
 * 何も生成しない管理ワールドをコアに作らせ、ボーダーとスポーンを設定してから、選択範囲を同じ座標へコピーする。
 * 選択したワールドは変更しない。メインスレッドから使う。
 *
 * @property worlds 釣りワールドの管理
 * @property selections 選択範囲の読み取り
 * @property copier 選択範囲のコピー
 * @property config 設定
 * @property folderOf 管理ワールドのフォルダ。定義を削除しても残るため、古い地形が混ざらないよう作成前に確かめる
 */
internal class RegionWorldCreator(
    private val worlds: WorldManager,
    private val selections: SelectionReader,
    private val copier: RegionCopier,
    private val config: RegionWorldConfig,
    private val folderOf: (FishingWorldId) -> File = ::managedWorldFolder,
) {
    /**
     * [player] の選択範囲から釣りワールド [id] を作る。スポーンは [player] の位置にする。
     * [CreateResult.STARTED] を返した場合だけ、コピーが終わったときに成否を [onFinish] に渡す。
     */
    fun create(
        player: Player,
        id: FishingWorldId,
        onFinish: (Boolean) -> Unit,
    ): CreateResult {
        val selection = selections.read(player)
        val rejection = rejection(player, id, selection)
        if (selection == null || rejection != null) return rejection ?: CreateResult.NO_SELECTION
        if (!worlds.createWorld(id, VOID_GENERATOR, null)) return CreateResult.CREATION_FAILED
        val world = checkNotNull(worlds.getWorld(id)) { "created world ${id.value} is not defined" }
        val target = checkNotNull(Bukkit.getWorld(world.getWorldKey())) { "created world ${id.value} is not loaded" }
        val binding = world.getConfig().world as WorldBinding.Managed
        val spawn = player.location.let { SpawnPoint(it.x, it.y, it.z, it.yaw, it.pitch) }
        worlds.updateWorldConfig(
            world.getConfig().copy(world = binding.copy(spawn = spawn, border = selection.bounds.enclosingBorder())),
        )
        copier.start(selection, target, onFinish)
        return CreateResult.STARTED
    }

    /** 作成できない理由。作成できる場合は `null`。 */
    private fun rejection(
        player: Player,
        id: FishingWorldId,
        selection: Selection?,
    ): CreateResult? =
        when {
            copier.isRunning -> CreateResult.BUSY
            selection == null -> CreateResult.NO_SELECTION
            selection.bounds.volume > config.maxBlocks -> CreateResult.TOO_LARGE
            player.world != selection.world ||
                !selection.bounds.containsColumn(player.location.blockX, player.location.blockZ) -> CreateResult.OUTSIDE_SELECTION
            VOID_GENERATOR !in worlds.getGeneratorIds() -> CreateResult.NO_VOID_GENERATOR
            worlds.getWorld(id) != null -> CreateResult.ALREADY_DEFINED
            folderOf(id).exists() -> CreateResult.FOLDER_EXISTS
            else -> null
        }

    private companion object {
        const val VOID_GENERATOR = "void"
    }
}

/** Paper はワールドを `dimensions/<名前空間>/<値>` に保存するため、既定のワールドのフォルダから求める。 */
private fun managedWorldFolder(id: FishingWorldId): File =
    Bukkit
        .getWorlds()
        .first()
        .worldFolder.parentFile.parentFile
        .resolve(WorldBinding.MANAGED_NAMESPACE)
        .resolve(id.value)
