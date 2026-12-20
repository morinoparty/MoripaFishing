package party.morino.moripafishing.integrations.worldedit

import kotlinx.serialization.Serializable

/**
 * `config.yml` の内容。
 *
 * @property maxBlocks コピーできる選択範囲の大きさの上限 (選択範囲を囲む直方体のブロック数)
 */
@Serializable
internal data class RegionWorldConfig(
    val maxBlocks: Long = 20_000_000,
)
