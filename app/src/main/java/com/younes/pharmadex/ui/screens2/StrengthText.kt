package com.younes.pharmadex.ui.screens2

/**
 * The one strength string that is not a strength.
 *
 * «غير محدد» is the owner's own Arabic text for "not specified", and 3,021 human-medicine rows carry
 * it in their strength column. It is true, and it stays in the pack: the screen simply does not draw
 * it, exactly as it does not draw a null. Nothing here blanks or translates the data.
 */
internal const val NOT_SPECIFIED_STRENGTH = "غير محدد"

/** True for a strength value the screen must not draw. Null and blank are handled by the callers. */
internal fun isPlaceholderStrength(value: String?): Boolean =
    value?.trim() == NOT_SPECIFIED_STRENGTH
