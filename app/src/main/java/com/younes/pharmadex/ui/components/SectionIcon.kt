package com.younes.pharmadex.ui.components

/**
 * The icon a therapeutic section draws, in one place.
 *
 * The owner drew a 94-icon pack, one per ATC level-2 code, and his mapper (AtcLevel2Icons) answers
 * EVERY string - a code it does not name falls through to its own default, which is a vitamins icon.
 * A respiratory section wearing a vitamins icon is worse than the shared icon it had before, so the
 * mapper is used only for the codes it really names (AtcLevel2IconsCodes, generated from his own JSON),
 * and anything else keeps the old mapping (main, 1 Jan 2027).
 *
 * His file is never edited: this is the call-site rule, not a change to his mapper.
 */
internal object SectionIcon {
    fun forCode(
        key: String?,
        labelAr: String = "",
        labelEn: String = "",
    ): OrganVisual {
        val clean = key?.trim()?.uppercase().orEmpty()
        val prefix = if (clean.length >= 3) clean.substring(0, 3) else clean
        // The old mapping still supplies the accent and the two tints: his pack changes the drawing,
        // not the palette, so a row keeps the colour it had and only the icon is new.
        val base = organVisualForKey(prefix, labelAr, labelEn)
        return if (prefix.isNotEmpty() && prefix in AtcLevel2IconsCodes.KNOWN) {
            base.copy(drawableRes = AtcLevel2Icons.drawableForAtcCode(prefix))
        } else {
            base
        }
    }
}
