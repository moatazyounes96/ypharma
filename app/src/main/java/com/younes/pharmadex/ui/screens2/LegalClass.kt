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
import com.younes.pharmadex.ui.components.PdGlyph
import com.younes.pharmadex.ui.components.PdIcons

/**
 * The Egyptian legal classification of a medicine, as the EDA sheet states it.
 *
 * The sheet is the only source: a product the sheet does not classify draws nothing at all - no
 * strip, no box, and never a "not classified" line - which is the same rule the interactions row
 * follows for a missing evidence level. Nothing here decides a class from an ingredient name; the
 * class and the reference line both come from the row keyed by the PD-MED code.
 */
internal enum class LegalClass(val code: String) {
    T1("T1"), T2("T2"), T3("T3"), T4("T4");

    companion object {
        fun of(code: String?): LegalClass? = entries.firstOrNull { it.code == code?.trim()?.uppercase() }
    }
}

/** Accent, fill and border for one class in one theme. Light uses the accent with white ink. */
internal data class LegalClassStyle(val accent: Color, val tint: Color, val border: Color)

internal fun legalClassStyle(cls: LegalClass, dark: Boolean): LegalClassStyle = when (cls) {
    LegalClass.T1 -> if (dark) LegalClassStyle(Color(0xFFF87171), Color(0x21F87171), Color(0x52F87171))
                    else LegalClassStyle(Color(0xFFC0352B), Color(0xFFFDECEA), Color(0xFFF0B9B4))
    LegalClass.T2 -> if (dark) LegalClassStyle(Color(0xFFFB923C), Color(0x21FB923C), Color(0x52FB923C))
                    else LegalClassStyle(Color(0xFFC2410C), Color(0xFFFFF1E7), Color(0xFFF5CDB4))
    LegalClass.T3 -> if (dark) LegalClassStyle(Color(0xFFFBBF24), Color(0x21FBBF24), Color(0x52FBBF24))
                    else LegalClassStyle(Color(0xFFA16207), Color(0xFFFDF6E3), Color(0xFFEACF9E))
    LegalClass.T4 -> if (dark) LegalClassStyle(Color(0xFFA5B4FC), Color(0x21A5B4FC), Color(0x52A5B4FC))
                    else LegalClassStyle(Color(0xFF4338CA), Color(0xFFEEF0FE), Color(0xFFC7CBF5))
}

/** Every string the strip and the box use, in the two languages. Wording is the sheet's, not ours. */
internal object LegalClassText {
    fun stripLabel(cls: LegalClass, arabic: Boolean): String = when (cls) {
        LegalClass.T1 -> if (arabic) "جدول أول" else "Table 1"
        LegalClass.T2 -> if (arabic) "جدول ثاني" else "Table 2"
        LegalClass.T3 -> if (arabic) "جدول ثالث" else "Table 3"
        LegalClass.T4 -> if (arabic) "قيد المتابعة" else "Watch list"
    }

    fun stripMeaning(cls: LegalClass, arabic: Boolean): String = when (cls) {
        LegalClass.T1 -> if (arabic) "صرف بتذكرة مخدرات" else "Narcotic prescription"
        LegalClass.T2 -> if (arabic) "مستحضرات مستثناة" else "Exempted preparation"
        LegalClass.T3 -> if (arabic) "خاضع لبعض القيود" else "Some restrictions"
        // His word, 25 Dec 2026: the strip carries its label alone. The classification itself stays
        // in the data and the box keeps it; this is display only.
        LegalClass.T4 -> ""
    }

    fun pill(cls: LegalClass, arabic: Boolean): String = when (cls) {
        LegalClass.T1 -> if (arabic) "جدول أول (مخدرات)" else "Table 1 (narcotics)"
        LegalClass.T2 -> if (arabic) "جدول ثاني (مستحضرات مستثناة)" else "Table 2 (exempted preparation)"
        LegalClass.T3 -> if (arabic) "جدول ثالث (خاضع لبعض القيود)" else "Table 3 (some restrictions)"
        LegalClass.T4 -> if (arabic) "مؤثرات نفسية وقيد المتابعة" else "Psychotropics and watch list"
    }

    fun body(cls: LegalClass, arabic: Boolean): String = when (cls) {
        LegalClass.T1 -> if (arabic)
            "صرف مقيد بتذكرة مخدرات حكومية حمراء/مختومة ودفتر مخدرات"
        else
            "Dispensing restricted to a stamped government narcotic prescription and a narcotics register"
        LegalClass.T2 -> if (arabic)
            "مستحضرات تحتوي على نسب محددة ومستثناة قانوناً (ديفينوكسيلات 2.5 مجم + أتروبين)"
        else
            "Preparations at set limits that the law exempts (diphenoxylate 2.5 mg + atropine)"
        LegalClass.T3 -> if (arabic)
            "مواد خاضعة لبعض قيود الجواهر المخدرة · البنزوديازيبينات"
        else
            "Substances under some narcotics restrictions · benzodiazepines"
        LegalClass.T4 -> if (arabic)
            "مواد خارج جداول قانون المخدرات 182/1960 لكنها تخضع لمتابعة التداول أو صرف مقيد في مصر"
        else
            "Outside the 182/1960 narcotics tables, but distribution is monitored or dispensing restricted in Egypt"
    }

    fun reference(cls: LegalClass, arabic: Boolean): String = when (cls) {
        LegalClass.T1 -> if (arabic)
            "قانون المخدرات 182 لسنة 1960 (معدل بقرار 600/2023 و153/2024)"
        else
            "Narcotics Law 182/1960 (amended by EDA decisions 600/2023 and 153/2024)"
        LegalClass.T2 -> if (arabic) "قانون 182/1960 · جدول 2 بند 2" else "Law 182/1960 · Table 2, item 2"
        LegalClass.T3 -> if (arabic) "قانون 182/1960 (معدل بقرار 600/2023) · جدول ثالث، القسم الرابع"
        else "Law 182/1960 (amended by decision 600/2023) · Table 3, Section 4"
        LegalClass.T4 -> if (arabic) "دليل هيئة الدواء (يونيو 2026) + قرار وزاري 172/2011"
        else "EDA guide (June 2026) + ministerial decision 172/2011"
    }

    fun boxTitle(arabic: Boolean) = if (arabic) "التصنيف القانوني" else "Legal classification"
    fun referenceLabel(arabic: Boolean) = if (arabic) "المرجع القانوني" else "Legal reference"
    fun footnote(arabic: Boolean) = if (arabic)
        "يُراعى مراجعة أحدث قرارات هيئة الدواء المصرية عند الصرف الفعلي بالصيدلية."
    else
        "Check the latest EDA decisions at the point of dispensing."

    /** The sheet's own cell for this row, appended to the class reference with a middle dot. */
    fun referenceWithRow(cls: LegalClass, refRow: String?, arabic: Boolean): String {
        val base = reference(cls, arabic)
        val extra = refRow?.trim().orEmpty()
        return if (extra.isBlank()) base else base + " · " + extra
    }
}

/**
 * The full-width strip in the search row, on its own line between the name and the meta line.
 *
 * It is a strip rather than a badge beside the manufacturer or the strength because at 200% text a
 * badge there truncated the manufacturer, or squeezed the name to two letters. This one wraps inside
 * its own box and never runs under the price cell.
 */
@Composable
internal fun LegalClassStrip(
    cls: LegalClass,
    arabic: Boolean,
    tokens: DdTokens,
    modifier: Modifier = Modifier,
) {
    val style = legalClassStyle(cls, tokens.isDark)
    val label = LegalClassText.stripLabel(cls, arabic)
    val meaning = LegalClassText.stripMeaning(cls, arabic)
    // At a large system font the label and the meaning cannot share a line inside this width: the
    // 200% frame clipped "مخدرات" off the end of the meaning. Above 1.3x they stack, and the meaning
    // keeps all its words; at the sizes he reads the app in, the approved single line stays.
    val stacked = androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.3f
    Row(
        modifier
            .fillMaxWidth()
            .padding(top = 3.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(style.tint)
            .border(1.dp, style.border, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        PdGlyph(PdIcons.WarningTriangle, 13.dp, style.accent)
        if (stacked) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = ddSt(11f, FontWeight.ExtraBold, style.accent, lh = 16f),
                )
                if (meaning.isNotBlank()) {
                    Text(
                        text = meaning,
                        style = ddSt(10.5f, FontWeight.Bold, style.accent.copy(alpha = 0.9f), lh = 16f),
                    )
                }
            }
        } else {
            Text(
                text = label,
                style = ddSt(11f, FontWeight.ExtraBold, style.accent, lh = 16f),
            )
            // No separator without a word behind it: a lone separator read as a broken label.
            if (meaning.isNotBlank()) {
                Text(
                    text = (if (arabic) " " else " · ") + meaning,
                    style = ddSt(10.5f, FontWeight.Bold, style.accent.copy(alpha = 0.9f), lh = 16f),
                )
            }
        }
    }
}

/**
 * The box on the drug page: the class, what it means in practice, the legal reference, the PD-MED
 * code and the sheet's caution line. The sheet has no dispensing sentence for every class, so the
 * box states the sheet's description and never invents a procedure.
 */
@Composable
internal fun LegalClassBox(
    cls: LegalClass,
    pdMed: String?,
    refRow: String?,
    arabic: Boolean,
    tokens: DdTokens,
    modifier: Modifier = Modifier,
) {
    val style = legalClassStyle(cls, tokens.isDark)
    Column(
        modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(style.tint)
            .border(1.dp, style.border, RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Box(
                Modifier.size(28.dp).clip(RoundedCornerShape(9.dp)).background(style.accent),
                contentAlignment = Alignment.Center,
            ) { PdGlyph(PdIcons.Shield, 15.dp, Color.White) }
            Spacer(Modifier.width(8.dp))
            Text(
                text = LegalClassText.boxTitle(arabic),
                style = ddSt(14f, FontWeight.ExtraBold, style.accent, lh = 20f),
                modifier = Modifier.weight(1f),
            )
            if (!pdMed.isNullOrBlank()) {
                Text(
                    text = pdMed,
                    style = ddSt(10f, FontWeight.Bold, style.accent.copy(alpha = 0.75f), lh = 14f),
                    maxLines = 1,
                )
            }
        }
        Row(
            Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(style.accent)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PdGlyph(PdIcons.Shield, 13.dp, Color.White)
            Text(
                text = LegalClassText.pill(cls, arabic),
                style = ddSt(12.5f, FontWeight.ExtraBold, Color.White, lh = 18f),
            )
        }
        Text(
            text = LegalClassText.body(cls, arabic),
            style = ddSt(12.5f, FontWeight.SemiBold, style.accent, lh = 20f),
        )
        Text(
            text = LegalClassText.referenceLabel(arabic) + ": " +
                LegalClassText.referenceWithRow(cls, refRow, arabic),
            style = ddSt(11.5f, FontWeight.SemiBold, style.accent.copy(alpha = 0.9f), lh = 18f),
        )
        Box(
            Modifier
                .fillMaxWidth()
                .padding(top = 7.dp)
                .height(1.dp)
                .background(style.border)
        )
        Text(
            text = LegalClassText.footnote(arabic),
            style = ddSt(10.5f, FontWeight.SemiBold, style.accent.copy(alpha = 0.72f), lh = 16f),
        )
    }
}
