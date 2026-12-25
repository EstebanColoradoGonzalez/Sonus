package com.estebancoloradogonzalez.sonus.core.ui.artwork

/** Where an [ArtworkImage] is shown. */
enum class ArtworkFrame {
    /** Rows and mini-player: the image is cropped to its center. */
    THUMBNAIL,

    /** Full player: the whole image is seen, over the background of the box. */
    COVER,
}
