package party.morino.moripafishing.addons.regionview.render

/**
 * Block Display のエンティティメタデータのインデックス。
 *
 * Minecraft 26.1 の定義 (PrismarineJS minecraft-data の `entities.json`) に基づく。
 * Minecraft のバージョンを上げてインデックスが変わった場合は、ここを合わせて更新する。
 */
internal object DisplayMetadata {
    /** エンティティ共通のフラグ (Byte) */
    const val SHARED_FLAGS = 0

    /** 拡大率 (Vector3f) */
    const val SCALE = 12

    /** 明るさの上書き (Int、`block << 4 | sky << 20`) */
    const val BRIGHTNESS_OVERRIDE = 16

    /** 描画距離の倍率 (Float) */
    const val VIEW_RANGE = 17

    /** 発光の輪郭の色 (Int、RGB) */
    const val GLOW_COLOR_OVERRIDE = 22

    /** 表示するブロック (BlockState) */
    const val BLOCK_STATE = 23

    /** [SHARED_FLAGS] の発光ビット */
    const val GLOWING_FLAG: Byte = 0x40
}
