package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.younes.pharmadex.ui.components.PdIcon
import com.younes.pharmadex.ui.components.PdIcons
import com.younes.pharmadex.ui.theme.DdTokens

/**
 * The three states a list of the pack's own rows can be in, drawn as the result card they sit in.
 *
 * Why (29 Dec 2026): companies and dosage forms had a line of text for loading and nothing at all for
 * a search that matched no row, and a failed read came back as an empty list - so the screen told the
 * reader the pack was missing while the pack was on the phone. The three are separate here because
 * they mean different things and one of them is our fault rather than his.
 *
 * The wording is provisional until the owner approves it (main, 29 Dec 2026): the branches are built,
 * the exact sentences are his.
 */

/** The tone of a state card: what the colour means, not what the sentence says. */
internal enum class ListTone { Empty, NeedsDownload, Failed }

@Composable
private fun toneColour(tokens: DdTokens, tone: ListTone): Color = when (tone) {
    ListTone.Empty -> tokens.textSecondary
    ListTone.NeedsDownload -> tokens.accentLookalike
    ListTone.Failed -> tokens.brand
}

@Composable
private fun toneIcon(tone: ListTone) = when (tone) {
    ListTone.Empty -> PdIcons.Search
    ListTone.NeedsDownload -> PdIcons.Download
    ListTone.Failed -> PdIcons.AlertCircle
}

/**
 * The card a list shows when it has nothing to draw and a reason for it: the same shell as the result
 * card (17, 9/10) with a 1dp border in the state's colour, a 38 plate, a title and one line.
 */
@Composable
internal fun ListStateCard(
    tokens: DdTokens,
    title: String,
    line: String,
    tone: ListTone,
) {
    val colour = toneColour(tokens, tone)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(17.dp))
            .background(tokens.card)
            .border(1.dp, colour.copy(alpha = 0.35f), RoundedCornerShape(17.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colour.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                PdIcon(toneIcon(tone), null, colour, size = 19.dp)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = ddSt(12.5f, FontWeight.ExtraBold, tokens.textPrimary))
                Spacer(Modifier.height(2.dp))
                Text(line, style = ddSt(11.5f, FontWeight.Medium, tokens.textSecondary, lh = 16f))
            }
        }
    }
}

/**
 * What the list looks like while the pack is being read: cards of the same shape as the rows that are
 * coming, so the page does not jump when they arrive. No spinner, no invented row, and nothing that
 * reads as content - the bars are empty.
 */
@Composable
internal fun ListSkeleton(tokens: DdTokens, rows: Int = 6) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(rows) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(17.dp))
                    .background(tokens.card)
                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(17.dp))
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.recessed),
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Box(
                        Modifier
                            .fillMaxWidth(0.62f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(tokens.recessed),
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        Modifier
                            .fillMaxWidth(0.38f)
                            .height(9.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(tokens.recessed),
                    )
                }
            }
        }
    }
}
