package party.morino.moripafishing.integrations.worldedit

/** [RegionWorldCreator.create] の結果。 */
internal enum class CreateResult {
    /** ワールドを作成し、コピーを始めた。 */
    STARTED,

    /** 別のコピーが終わっていない。 */
    BUSY,

    /** 選択範囲が無い。 */
    NO_SELECTION,

    /** 選択範囲が上限より大きい。 */
    TOO_LARGE,

    /** プレイヤーが選択範囲の中にいないため、スポーンを決められない。 */
    OUTSIDE_SELECTION,

    /** `void` ジェネレーターが無い (WorldLifecycle Integration が未導入など)。 */
    NO_VOID_GENERATOR,

    /** 同じ ID のワールドが定義済み。 */
    ALREADY_DEFINED,

    /** 以前に同じ ID で作ったワールドのフォルダが残っている。 */
    FOLDER_EXISTS,

    /** ワールドを作成できなかった。理由はコアがログに出す。 */
    CREATION_FAILED,
}
