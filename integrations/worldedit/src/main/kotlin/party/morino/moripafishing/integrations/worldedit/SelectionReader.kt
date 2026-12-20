package party.morino.moripafishing.integrations.worldedit

import org.bukkit.entity.Player

/** プレイヤーの選択範囲を読み取る。 */
internal fun interface SelectionReader {
    /** [player] の選択範囲を返す。選択が無い、または途中の場合は `null`。 */
    fun read(player: Player): Selection?
}
