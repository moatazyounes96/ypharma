package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.younes.pharmadex.ui.components.PdIcon
import com.younes.pharmadex.ui.components.PdIcons

// =================================================================================================
// The drug page's chrome, measured off his mock (03_drug_detail.png at 2x, so every number is the
// image at half). The page opens with this instead of the dark branded header.
// =================================================================================================

private val DrugInk = Color(0xFF111318)
private val DrugHairline = Color(0xFFEBF0F4)

/**
 * The white top bar: 70dp under the status bar, 18dp side padding, the back control a 44dp white
 * circle at the end and the bookmark the same at the start, the title centred at 18sp/800 #111318.
 */
@Composable
internal fun DdDrugTopBar(
    ar: Boolean,
    title: String,
    saved: Boolean,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .fillMaxWidth()
            .background(Color.White)
            .statusBarsPadding()
            .height(70.dp)
            .padding(horizontal = 18.dp),
    ) {
        CircleControl(
            modifier = Modifier.align(Alignment.CenterStart),
            onClick = onSaved,
        ) {
            PdIcon(
                PdIcons.Bookmark,
                if (saved) "محفوظ" else "حفظ المنتج",
                if (saved) Color(0xFFF59E0B) else DrugInk,
                size = 20.dp,
            )
        }
        Text(
            text = title,
            style = ddSt(18f, FontWeight.ExtraBold, DrugInk),
            modifier = Modifier.align(Alignment.Center).padding(horizontal = 56.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        CircleControl(
            modifier = Modifier.align(Alignment.CenterEnd),
            onClick = onBack,
        ) {
            PdIcon(
                if (ar) PdIcons.ChevronRight else PdIcons.ChevronLeft,
                if (ar) "رجوع" else "Back",
                DrugInk,
                size = 20.dp,
            )
        }
    }
}

@Composable
private fun CircleControl(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier
            .size(44.dp)
            .ddCardShadow(CircleShape)
            .clip(CircleShape)
            .background(Color.White)
            .border(1.dp, DrugHairline, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/**
 * The class strip: the sky head of the hero card, running edge to edge inside the card's own clip.
 *
 * His decision of 31 Dec 2026: one forced line carrying the ATC group and the availability status,
 * and the ATC code gone from it (his later note the same day: drop the code and keep the
 * description) - which is what let the description go back up to the top of the ladder. The status
 * is fixed and never shrinks or clips; the group takes the room that is left and steps down the
 * ladder measured below. The band carries no rounded edge of its own: it covers the coloured card's
 * top, and the card's one clip is what rounds it.
 */
@Composable
internal fun DdDrugClassStrip(
    modifier: Modifier = Modifier,
    /** The ATC group: the band's only text, now that the code has left the row. */
    atcDescription: String? = null,
    availabilityText: String? = null,
    /** The pack's own status key, so the word and the dot both take the colour of the state. */
    availabilityStatus: String? = null,
    /** Extra gradient below the 34dp row, so the card's rounded shoulders show sky behind them. */
    underlap: Dp = 0.dp,
) {
    val group = atcDescription?.trim()?.takeIf { it.isNotEmpty() }
    // The ladder, recomputed for a row that no longer carries the code. The band is the card's own
    // width (354dp) less its 14dp padding, less the status (a 6dp dot, a 5dp gap and the word at
    // 10.5sp Black = 40.2dp with no frame) and the one 7dp gap left: 278.8dp for the group. On the
    // app's own Cairo face the 52-character group a live product carries measures 264.5dp at 11sp,
    // so it sits at 11sp now, the top of the ladder, with about 14dp to spare. It only sat at 9
    // while the ATC code was taking 51.1dp of the same row (his note, 31 Dec 2026: drop the code
    // from the band and keep the description). By the same measurement the row holds 54 characters
    // at 11sp, 57 at 10.5, 60 at 10, 63 at 9.5, 67 at 9 and 70 at 8.5, which is the floor - the size
    // the app already puts on a tag pill.
    val groupSize = when {
        group == null -> 11f
        group.length <= 54 -> 11f
        group.length <= 57 -> 10.5f
        group.length <= 60 -> 10f
        group.length <= 63 -> 9.5f
        group.length <= 67 -> 9f
        else -> 8.5f
    }
    Column(
        modifier
            .fillMaxWidth()
            // No rounded edge of its own: the band is the card's own head, so its cyan runs flush to
            // the card's sides and covers the top of the gradient, and the card's one clip rounds the
            // corners (his note, 31 Dec 2026). Its bottom edge stays straight. The underlap below is
            // the band running down behind the card's rounded shoulders, so the sky shows there
            // instead of the page - it is drawn, not leftover.
            .background(Brush.horizontalGradient(listOf(Color(0xFF0DA3E7), Color(0xFF14B8C4))))
            .padding(bottom = underlap),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                // The row is the band's whole height and its content is centred in it: the line sits
                // dead centre rather than riding high (his note, 31 Dec 2026: "exactly in the
                // middle"). The 4dp top padding is the optical half of that - the Arabic ink sits
                // about 2dp above the middle of its own line box, so the content is pushed 2dp down
                // and the cyan then reads equal above and below: 10.0dp above the ink, 9.7dp below.
                .height(34.dp)
                .padding(horizontal = 14.dp)
                .padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            if (group != null) {
                Text(
                    text = group,
                    style = ddSt(groupSize, FontWeight.Bold, Color.White.copy(alpha = 0.95f)),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
            // His correction, 31 Dec 2026: the status carries no frame - no border, no fill, no chip
            // box. The word and its dot are drawn straight on the band, and both take the colour of
            // the state itself (his later note the same day): green for متوفر, amber for شحيح, red
            // for غير موجود. Those inks are the app's own status hues taken to the depth they need
            // on this cyan - see availabilityBandInk, which carries the measured ratios.
            availabilityText?.takeIf { it.isNotBlank() }?.let { label ->
                val ink = availabilityBandInk(availabilityStatus)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(ink)
                    )
                    Text(
                        text = label,
                        style = ddSt(10.5f, FontWeight.Black, ink),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

/**
 * The one shadow every card on this page carries: a soft ambient shadow in the page ink, no coloured
 * glow, no gradient ring. The top bar's circles and the cards all use it, so nothing looks lifted.
 */
internal fun Modifier.ddCardShadow(shape: Shape, elevation: Dp = 10.dp): Modifier =
    shadow(
        elevation = elevation,
        shape = shape,
        clip = false,
        ambientColor = DrugInk.copy(alpha = 0.10f),
        spotColor = DrugInk.copy(alpha = 0.10f),
    )
