package party.morino.moripafishing.api.core.world

import net.kyori.adventure.key.Key
import party.morino.moripafishing.api.config.world.FishingWorldConfig
import party.morino.moripafishing.api.config.world.GenerationLimit
import party.morino.moripafishing.api.model.world.FishingWorldId

/**
 * 釣りワールドを管理する。
 *
 * 釣りワールドは設定ファイル (`world/<id>.json`) が存在すれば「定義済み」であり、
 * 対応する Bukkit ワールドがロードされているかどうかに関わらず取得できる。
 *
 * コアは Bukkit ワールドを直接変更しない。ワールドの作成・アンロードは `WorldLifecycle`、
 * 天候・時刻・ボーダー・スポーンの適用は `WorldStateApplier` を実装した Integration が行う。
 * 外部ワールド (`WorldBinding.External` で既存の Bukkit ワールドを登録したもの) は読み取り専用で、
 * Integration が導入されていても作成・アンロード・状態の適用を一切行わない。
 *
 * 取得系のメソッドは任意のスレッドから呼べる。変更系のメソッドはメインスレッドから呼ぶこと
 * (それ以外から呼ぶと `IllegalStateException` を投げる)。
 *
 * 釣りワールドの運用 (Integration への適用・ワールドの作成) はサーバーの起動完了 (`ServerLoadEvent`) 後に始まる。
 * それまでは定義の読み書きのみ行う。
 */
interface WorldManager {
    /**
     * デフォルトのワールド ID を返す。
     */
    fun getDefaultWorldId(): FishingWorldId

    /**
     * 定義済みの全ワールドを ID 順で返す。
     */
    fun getWorlds(): List<FishingWorld>

    /**
     * 定義済みのワールドを返す。未定義の場合は `null`。
     *
     * @param id ワールド ID
     */
    fun getWorld(id: FishingWorldId): FishingWorld?

    /**
     * Bukkit ワールドのキーから定義済みの釣りワールドを返す。該当しない場合は `null`。
     * Bukkit ワールドから釣りワールドを引く唯一の窓口。
     *
     * @param worldKey Bukkit ワールドのキー
     */
    fun getWorldByKey(worldKey: Key): FishingWorld?

    /**
     * 利用可能なジェネレーター ID を返す。`WorldLifecycle` が未登録の場合は空。
     */
    fun getGeneratorIds(): Set<String>

    /**
     * 管理ワールドを定義し、Bukkit ワールドを作成する。メインスレッドから呼ぶこと。
     *
     * `WorldLifecycle` が必要。運用開始前 (`ServerLoadEvent` 前)・既に定義済み・不正な ID・
     * 同じキーの Bukkit ワールドがロード済み・ジェネレーターが不明・作成失敗の場合は何も残さず `false` を返す。
     * 成功時は `FishingWorldLoadEvent` の後に `FishingWorldCreateEvent` を発火する。
     *
     * @param id ワールド ID
     * @param generatorId ジェネレーター ID
     * @param generationLimit 生成後にチャンクを削る範囲。`null` の場合は削らない
     * @return 作成に成功した場合 `true`
     */
    fun createWorld(
        id: FishingWorldId,
        generatorId: String,
        generationLimit: GenerationLimit?,
    ): Boolean

    /**
     * 釣りワールドの定義を削除する。メインスレッドから呼ぶこと。
     *
     * Bukkit ワールドがロード済みの場合は `WorldLifecycle` によるアンロードが必要で、
     * 未登録またはアンロード失敗時は定義を残して `false` を返す。
     * 未ロードのワールドは Integration なしで削除できる。ワールドフォルダは削除しない。
     * 外部ワールドは登録を外すだけで、ロード済みでも Bukkit ワールドをアンロードしない。
     *
     * @param id ワールド ID
     * @return 削除に成功した場合 `true`
     */
    fun deleteWorld(id: FishingWorldId): Boolean

    /**
     * `config.id` のワールドの設定を保存し、即座に適用させる。メインスレッドから呼ぶこと。
     *
     * 運用開始前は保存のみ行い、適用は運用開始時に行われる。
     * `generator` は作成時のみ参照されるため、既存ワールドで変更しても効果はない。
     * 外部ワールドは保存のみ行い、ワールドへは適用しない。
     *
     * @param config 新しい設定
     * @return 未定義のワールドの場合 `false`
     * @throws IllegalArgumentException 対応する Bukkit ワールド (`world` の種類や外部ワールドのキー) を変更しようとした場合。
     *   変更は設定ファイルの編集と [reload] で行う
     */
    fun updateWorldConfig(config: FishingWorldConfig): Boolean

    /**
     * `world/` 配下の設定ファイルを読み直す。メインスレッドから呼ぶこと。
     *
     * ファイルが消えたワールドは定義から外すのみで、Bukkit ワールドのアンロードやイベントの発火は行わない。
     * Bukkit ワールドのキーが他の定義と重複するファイルは警告して読み飛ばす。
     * 運用開始後は、未ロードの管理ワールドの作成を再試行し、全管理ワールドの状態を即座に適用させる。
     */
    fun reload()
}
