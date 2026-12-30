package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
 * The class strip: 34dp, the top corners rounded 20dp so it reads as the head of the hero card under
 * it, the gradient #0DA3E7 to #14B8C4, the class at the start and the strength at the end.
 */
@Composable
internal fun DdDrugClassStrip(
    classLine: String,
    strength: String?,
    modifier: Modifier = Modifier,
    /**
     * Extra gradient below the 34dp row. The dark card is drawn over this band, so the card's rounded
     * top corners show sky behind them instead of the page (his correction, 30 Dec 2026: "the sky
     * card goes under it and covers the corner radius"). Zero keeps the old 34dp bar.
     */
    underlap: Dp = 0.dp,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF0DA3E7), Color(0xFF14B8C4))))
            .padding(bottom = underlap),
    ) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(34.dp)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = classLine,
            style = ddSt(11f, FontWeight.ExtraBold, Color.White),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (!strength.isNullOrBlank()) {
            Text(
                text = strength,
                style = ddSt(11f, FontWeight.ExtraBold, Color.White),
                maxLines = 1,
                modifier = Modifier.padding(start = 10.dp),
            )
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
