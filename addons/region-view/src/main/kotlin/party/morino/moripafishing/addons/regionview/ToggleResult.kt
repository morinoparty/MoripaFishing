package party.morino.moripafishing.addons.regionview

/** [RegionViewer.toggle] の結果。 */
internal enum class ToggleResult {
    /** 表示した */
    SHOWN,

    /** 表示中だったため消した */
    HIDDEN,

    /** 外部ワールドやボーダーの無いワールドのため表示できない */
    UNAVAILABLE,
}
