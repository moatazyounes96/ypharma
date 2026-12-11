package com.younes.ypharma.ui.components

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * ypharma outline icon set: single-weight outline, 24 grid, stroke 1.8.
 */
private fun yp(pathData: String, stroke: Float = 1.8f): ImageVector =
    ImageVector.Builder(name = "yp", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f)
        .addPath(
            pathData = androidx.compose.ui.graphics.vector.PathParser().parsePathString(pathData).toNodes(),
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = stroke,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
        .build()

object YpIcons {
    // Standard UI Glyphs
    val Gear = yp("M12,15 a3,3 0 1 0 0,-6 a3,3 0 0 0 0,6 Z M19.4,13.5 a7.6,7.6 0 0 0 0,-3 l2,-1.5 -2,-3.4 -2.3,0.9 a7.6,7.6 0 0 0 -2.6,-1.5 L14,2.5 h-4 l-0.5,2.5 a7.6,7.6 0 0 0 -2.6,1.5 l-2.3,-0.9 -2,3.4 2,1.5 a7.6,7.6 0 0 0 0,3 l-2,1.5 2,3.4 2.3,-0.9 a7.6,7.6 0 0 0 2.6,1.5 L10,21.5 h4 l0.5,-2.5 a7.6,7.6 0 0 0 2.6,-1.5 l2.3,0.9 2,-3.4 Z")
    val Camera = yp("M4,8 h3 l1.5,-2.5 h7 L17,8 h3 a1,1 0 0 1 1,1 v9 a1,1 0 0 1 -1,1 H4 a1,1 0 0 1 -1,-1 V9 a1,1 0 0 1 1,-1 Z M12,17 a3.6,3.6 0 1 0 0,-7.2 a3.6,3.6 0 0 0 0,7.2 Z")
    val Eye = yp("M2.5,12 C5,7.5 8.5,5.5 12,5.5 s7,2 9.5,6.5 C19,16.5 15.5,18.5 12,18.5 S5,16.5 2.5,12 Z M12,15 a3,3 0 1 0 0,-6 a3,3 0 0 0 0,6 Z")
    val EyeOff = yp("M2.5,12 C5,7.5 8.5,5.5 12,5.5 s7,2 9.5,6.5 C19,16.5 15.5,18.5 12,18.5 S5,16.5 2.5,12 Z M12,15 a3,3 0 1 0 0,-6 a3,3 0 0 0 0,6 Z M4,4 L20,20")
    val Clipboard = yp("M8.8,4.6 L7,4.6 A2,2 0 0 0 5,6.6 L5,19.5 A2,2 0 0 0 7,21.5 L17,21.5 A2,2 0 0 0 19,19.5 L19,6.6 A2,2 0 0 0 17,4.6 L15.2,4.6 M10.2,2.8 L13.8,2.8 A1.2,1.2 0 0 1 15,4 L15,5.2 A1.2,1.2 0 0 1 13.8,6.4 L10.2,6.4 A1.2,1.2 0 0 1 9,5.2 L9,4 A1.2,1.2 0 0 1 10.2,2.8 Z M8,11.4 L9.1,12.5 L11,10.2 M13.2,11.4 L16,11.4 M8,16.4 L9.1,17.5 L11,15.2 M13.2,16.4 L16,16.4")
    val Chart = yp("M4,20 V4 M4,20 H20 M8,16 v-5 M12,16 V8 M16,16 v-3")
    val Chat = yp("M4,5.5 A1.5,1.5 0 0 1 5.5,4 h13 A1.5,1.5 0 0 1 20,5.5 v9 a1.5,1.5 0 0 1 -1.5,1.5 H10 l-4.5,4 V16 H5.5 A1.5,1.5 0 0 1 4,14.5 Z")
    val ArrowOut = yp("M10,5 L6,5 A2,2 0 0 0 4,7 L4,18 A2,2 0 0 0 6,20 L17,20 A2,2 0 0 0 19,18 L19,14 M14,4 L20,4 L20,10 M20,4 L11,13")
    val ArrowLeft = yp("M19,12 H5 M11,6 L5,12 L11,18")
    val ArrowRight = yp("M5,12 H19 M13,6 L19,12 L13,18")
    val Thumb = yp("M7,10 V21 H4 V10 Z M7,10 L11,3 a2,2 0 0 1 2,2 V9 H19 a2,2 0 0 1 2,2.3 L19.7,19 a2,2 0 0 1 -2,1.7 H7")
    val ThumbDown = yp("M7,14 V3 H4 V14 Z M7,14 L11,21 a2,2 0 0 0 2,-2 V15 H19 a2,2 0 0 0 2,-2.3 L19.7,5 a2,2 0 0 0 -2,-1.7 H7")
    val Bell = yp("M6,16 V11 a6,6 0 0 1 12,0 V16 L20,18 H4 Z M10,21 H14")
    val Search = yp("M11,4 a7,7 0 1 0 0.01,0 Z M16.2,16.2 L20.5,20.5")
    val Calculator = yp("M7.4,2.5 L16.6,2.5 A2.4,2.4 0 0 1 19,4.9 L19,19.1 A2.4,2.4 0 0 1 16.6,21.5 L7.4,21.5 A2.4,2.4 0 0 1 5,19.1 L5,4.9 A2.4,2.4 0 0 1 7.4,2.5 Z M8.2,5.6 L15.8,5.6 L15.8,9 L8.2,9 Z M8.7,12.6 L8.71,12.6 M12,12.6 L12.01,12.6 M15.3,12.6 L15.31,12.6 M8.7,15.4 L8.71,15.4 M12,15.4 L12.01,15.4 M15.3,15.4 L15.31,15.4 M8.7,18.2 L8.71,18.2 M12,18.2 L12.01,18.2 M15.3,18.2 L15.31,18.2")
    val Interactions = yp("M3.68,6.79 L6.79,3.68 A2.5,2.5 0 0 1 10.32,7.21 L7.21,10.32 A2.5,2.5 0 0 1 3.68,6.79 Z M13.68,16.79 L16.79,13.68 A2.5,2.5 0 0 1 20.32,17.21 L17.21,20.32 A2.5,2.5 0 0 1 13.68,16.79 Z M14.2,7.2 L10.6,12 L13.4,12 L9.8,16.8")
    /** Lucide `factory` — the manufacturing row of the leaflet, quieter than the thirteen. */
    val Factory = yp("M12,16 L12.01,16 M16,16 L16.01,16 M3,19 A2,2 0 0 0 5,21 L19,21 A2,2 0 0 0 21,19 L21,8.5 A0.5,0.5 0 0 0 20.231,8.078 L15.769,10.922 A0.5,0.5 0 0 1 15,10.5 L15,8.5 A0.5,0.5 0 0 0 14.231,8.078 L9.77,10.922 A0.5,0.5 0 0 1 9,10.5 L9,5 A2,2 0 0 0 7,3 L5,3 A2,2 0 0 0 3,5 Z M8,16 L8.01,16")
    val PriceTag = yp("M4,4 h6.2 a2,2 0 0 1 1.4,0.6 l7.8,7.8 a2.6,2.6 0 0 1 0,3.7 l-3.3,3.3 a2.6,2.6 0 0 1 -3.7,0 l-7.8,-7.8 A2,2 0 0 1 4,10.2 Z M8.4,8.4 h0.01")
    val Menu = yp("M4,6.5 h16 M4,12 h16 M4,17.5 h16")
    val Community = yp("M16,20 v-1.5 a3.5,3.5 0 0 0 -3.5,-3.5 H7 A3.5,3.5 0 0 0 3.5,18.5 V20 M10,11 a3.5,3.5 0 1 0 0,-7 a3.5,3.5 0 0 0 0,7 M16,5.5 a3,3 0 1 1 0,5.8 M18,15.3 c1.7,0.6 2.5,1.8 2.5,3.7 V20")
    /** Filled-heart like glyph (design footer). */
    val Heart = yp("M12 20.3 C 12 20.3 3.5 14.6 3.5 9.4 A 4.6 4.6 0 0 1 12 6.6 A 4.6 4.6 0 0 1 20.5 9.4 C 20.5 14.6 12 20.3 12 20.3 Z")
    /** Repost / repeat glyph. */
    val Repost = yp("M7 7 H17 A3 3 0 0 1 20 10 V13 M17 17 H7 A3 3 0 0 1 4 14 V11 M14 4 L17 7 L14 10 M10 20 L7 17 L10 14")
    /** Share glyph (three nodes joined). */
    val Share = yp("M18 8 A2.5 2.5 0 1 0 18 3 A2.5 2.5 0 0 0 18 8 Z M6 15 A2.5 2.5 0 1 0 6 10 A2.5 2.5 0 0 0 6 15 Z M18 21 A2.5 2.5 0 1 0 18 16 A2.5 2.5 0 0 0 18 21 Z M8.2 13.3 L15.8 17.2 M8.2 10.7 L15.8 6.8")
    /**
     * The real Talk bubbles artwork from Moa's Drive file (talk-app-icon.svg, viewBox 320x320):
     * cyan bubble, purple bubble and the glass overlap, each with its own brand gradient.
     */
    val TalkBubbles: ImageVector = ImageVector.Builder(
        name = "TalkBubbles", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 320f, viewportHeight = 320f
    ).apply {
        addPath(
            pathData = androidx.compose.ui.graphics.vector.PathParser().parsePathString(
                "M 146 94 H 268 A 26 26 0 0 1 294 120 V 198 A 26 26 0 0 1 268 224 H 265 V 249 Q 265 255 260 251 L 230 224 H 146 A 26 26 0 0 1 120 198 V 120 A 26 26 0 0 1 146 94 Z"
            ).toNodes(),
            fill = androidx.compose.ui.graphics.Brush.linearGradient(
                0f to Color(0xFFD93EF5), 0.5f to Color(0xFF9B35F2), 1f to Color(0xFF5C33DB),
                start = androidx.compose.ui.geometry.Offset(320f, 0f),
                end = androidx.compose.ui.geometry.Offset(0f, 320f)
            )
        )
        addPath(
            pathData = androidx.compose.ui.graphics.vector.PathParser().parsePathString(
                "M 52 64 H 175 A 26 26 0 0 1 201 90 V 168 A 26 26 0 0 1 175 194 H 90 L 61 221 Q 56 225 56 219 V 194 H 52 A 26 26 0 0 1 26 168 V 90 A 26 26 0 0 1 52 64 Z"
            ).toNodes(),
            fill = androidx.compose.ui.graphics.Brush.linearGradient(
                0f to Color(0xFF00D4FF), 0.55f to Color(0xFF1F9BFF), 1f to Color(0xFF3B6BFF),
                start = androidx.compose.ui.geometry.Offset(0f, 0f),
                end = androidx.compose.ui.geometry.Offset(320f, 320f)
            )
        )
        addPath(
            pathData = androidx.compose.ui.graphics.vector.PathParser().parsePathString(
                "M 146 94 H 201 V 168 A 26 26 0 0 1 175 194 H 120 V 120 A 26 26 0 0 1 146 94 Z"
            ).toNodes(),
            fill = androidx.compose.ui.graphics.Brush.linearGradient(
                0f to Color(0xB86AAEFF), 1f to Color(0xD1B8C5FF),
                start = androidx.compose.ui.geometry.Offset(0f, 0f),
                end = androidx.compose.ui.geometry.Offset(320f, 320f)
            )
        )
    }.build()


    /** The four letter paths of Moa's talk-logo.svg, drawn white so the header can tint them. */
    val TalkLetters: ImageVector = ImageVector.Builder(
        name = "TalkLetters", defaultWidth = 39.dp, defaultHeight = 23.dp,
        viewportWidth = 393f, viewportHeight = 228f
    ).apply {
        addPath(
            pathData = androidx.compose.ui.graphics.vector.PathParser().parsePathString(
                "M 20 19 L 61 9 V 56 H 89 V 92 H 61 V 174 C 61 186 68 192 80 192 H 90 V 228 H 72 C 38 228 20 208 20 174 V 92 H 0 V 56 H 20 Z"
            ).toNodes(),
            fill = androidx.compose.ui.graphics.SolidColor(Color.White)
        )
        addPath(
            pathData = androidx.compose.ui.graphics.vector.PathParser().parsePathString(
                "M 233 54 H 274 V 228 H 233 V 216 A 89 89 0 1 1 233 66 V 54 Z M 185 93 A 48 48 0 1 0 185 189 A 48 48 0 1 0 185 93 Z"
            ).toNodes(),
            fill = androidx.compose.ui.graphics.SolidColor(Color.White)
        )
        addPath(
            pathData = androidx.compose.ui.graphics.vector.PathParser().parsePathString(
                "M 292 0 H 333 V 186 C 333 190 335 192 338 192 H 340 V 228 H 328 C 304 228 292 214 292 186 V 0 Z"
            ).toNodes(),
            fill = androidx.compose.ui.graphics.SolidColor(Color.White)
        )
        addPath(
            pathData = androidx.compose.ui.graphics.vector.PathParser().parsePathString(
                "M 352 0 H 393 V 228 H 352 Z"
            ).toNodes(),
            fill = androidx.compose.ui.graphics.SolidColor(Color.White)
        )
    }.build()

    /** The k's chevron from the same file, keeping its coral-to-purple gradient. */
    val TalkChevron: ImageVector = ImageVector.Builder(
        name = "TalkChevron", defaultWidth = 14.dp, defaultHeight = 23.dp,
        viewportWidth = 139f, viewportHeight = 228f
    ).apply {
        addPath(
            pathData = androidx.compose.ui.graphics.vector.PathParser().parsePathString(
                "M 89 10 H 139 L 53 120 L 115 228 H 65 L 18 150 L 0 168 V 112 L 89 10 Z"
            ).toNodes(),
            fill = androidx.compose.ui.graphics.Brush.linearGradient(
                0f to Color(0xFFFF7E57), 0.48f to Color(0xFFD93B8E), 1f to Color(0xFF7B2EE8),
                start = androidx.compose.ui.geometry.Offset(139f, 0f),
                end = androidx.compose.ui.geometry.Offset(48.65f, 228f)
            )
        )
    }.build()

    /**
     * Moa's talk-logo.svg drawn as ONE vector, exactly as the file composes it: the two bubbles
     * above and to the right, the word "talk" below them, navy letters and only the k's chevron
     * carrying the coral-to-purple gradient. Nothing is reordered or recoloured; the whole lockup
     * scales as a unit. viewBox 670x476 from the file.
     */
    val TalkLockup: ImageVector = ImageVector.Builder(
        name = "TalkLockup", defaultWidth = 67.dp, defaultHeight = 48.dp,
        viewportWidth = 670f, viewportHeight = 476f
    ).apply {
        // purple bubble (above, right)
        addPath(
            pathData = androidx.compose.ui.graphics.vector.PathParser().parsePathString(
                "M 492 60 H 614 A 26 26 0 0 1 640 86 V 164 A 26 26 0 0 1 614 190 H 611 V 215 Q 611 221 606 217 L 576 190 H 492 A 26 26 0 0 1 466 164 V 86 A 26 26 0 0 1 492 60 Z"
            ).toNodes(),
            fill = androidx.compose.ui.graphics.Brush.linearGradient(
                0f to Color(0xFFD93EF5), 0.5f to Color(0xFF9B35F2), 1f to Color(0xFF5C33DB),
                start = androidx.compose.ui.geometry.Offset(640f, 60f), end = androidx.compose.ui.geometry.Offset(466f, 215f)
            )
        )
        // cyan bubble (left)
        addPath(
            pathData = androidx.compose.ui.graphics.vector.PathParser().parsePathString(
                "M 398 30 H 521 A 26 26 0 0 1 547 56 V 134 A 26 26 0 0 1 521 160 H 436 L 407 187 Q 402 191 402 185 V 160 H 398 A 26 26 0 0 1 372 134 V 56 A 26 26 0 0 1 398 30 Z"
            ).toNodes(),
            fill = androidx.compose.ui.graphics.Brush.linearGradient(
                0f to Color(0xFF00D4FF), 0.55f to Color(0xFF1F9BFF), 1f to Color(0xFF3B6BFF),
                start = androidx.compose.ui.geometry.Offset(372f, 30f), end = androidx.compose.ui.geometry.Offset(547f, 187f)
            )
        )
        // glass overlap
        addPath(
            pathData = androidx.compose.ui.graphics.vector.PathParser().parsePathString(
                "M 492 60 H 547 V 134 A 26 26 0 0 1 521 160 H 466 V 86 A 26 26 0 0 1 492 60 Z"
            ).toNodes(),
            fill = androidx.compose.ui.graphics.Brush.linearGradient(
                0f to Color(0xB86AAEFF), 1f to Color(0xD1B8C5FF),
                start = androidx.compose.ui.geometry.Offset(466f, 60f), end = androidx.compose.ui.geometry.Offset(547f, 160f)
            )
        )
        // t
        addPath(
            pathData = androidx.compose.ui.graphics.vector.PathParser().parsePathString(
                "M 50 233 L 91 223 V 270 H 119 V 306 H 91 V 388 C 91 400 98 406 110 406 H 120 V 442 H 102 C 68 442 50 422 50 388 V 306 H 30 V 270 H 50 Z"
            ).toNodes(),
            fill = androidx.compose.ui.graphics.SolidColor(Color(0xFF131B4D))
        )
        // a
        addPath(
            pathData = androidx.compose.ui.graphics.vector.PathParser().parsePathString(
                "M 263 268 H 304 V 442 H 263 V 430 A 89 89 0 1 1 263 280 V 268 Z M 215 307 A 48 48 0 1 0 215 403 A 48 48 0 1 0 215 307 Z"
            ).toNodes(),
            pathFillType = androidx.compose.ui.graphics.PathFillType.EvenOdd,
            fill = androidx.compose.ui.graphics.SolidColor(Color(0xFF131B4D))
        )
        // l
        addPath(
            pathData = androidx.compose.ui.graphics.vector.PathParser().parsePathString(
                "M 322 214 H 363 V 400 C 363 404 365 406 368 406 H 370 V 442 H 358 C 334 442 322 428 322 400 V 214 Z"
            ).toNodes(),
            fill = androidx.compose.ui.graphics.SolidColor(Color(0xFF131B4D))
        )
        // k stem
        addPath(
            pathData = androidx.compose.ui.graphics.vector.PathParser().parsePathString(
                "M 382 214 H 423 V 442 H 382 Z"
            ).toNodes(),
            fill = androidx.compose.ui.graphics.SolidColor(Color(0xFF131B4D))
        )
        // k chevron, coral to purple
        addPath(
            pathData = androidx.compose.ui.graphics.vector.PathParser().parsePathString(
                "M 522 224 H 572 L 486 334 L 548 442 H 498 L 451 364 L 433 382 V 326 L 522 224 Z"
            ).toNodes(),
            fill = androidx.compose.ui.graphics.Brush.linearGradient(
                0f to Color(0xFFFF7E57), 0.48f to Color(0xFFD93B8E), 1f to Color(0xFF7B2EE8),
                start = androidx.compose.ui.geometry.Offset(572f, 224f), end = androidx.compose.ui.geometry.Offset(481.6f, 442f)
            )
        )
    }.build()

    val WarningTriangle = yp("M12,4.2 L21.5,20 H2.5 Z M12,10 v4.2 M12,17.3 h0.01")
    val AlertCircle = yp("M12,12 m-8.4,0 a8.4,8.4 0 1 0 16.8,0 a8.4,8.4 0 1 0 -16.8,0 M12,7.4 v5.4 M12,16.5 h0.01")
    val SwapArrows = yp("M4.02,8.28 A8.8,8.8 0 0 1 19.98,8.28 M21.14,5.09 L19.98,8.28 M16.78,7.12 L19.98,8.28 M19.98,15.72 A8.8,8.8 0 0 1 4.02,15.72 M2.86,18.91 L4.02,15.72 M7.22,16.88 L4.02,15.72 M9.03,12 L12,9.03 A2.1,2.1 0 0 1 14.97,12 L12,14.97 A2.1,2.1 0 0 1 9.03,12 Z")
    val Fingerprint = yp("M12,11.5 a2.5,2.5 0 0 1 2.5,2.5 c0,2 -0.4,4 -1.2,5.8 M6.6,6.9 A8.5,8.5 0 0 1 20.5,13 c0,1.9 -0.2,3.7 -0.5,5.5 M3.6,11.3 A8.5,8.5 0 0 1 5,8 M4.5,14 c0,2.5 0.5,4.9 1.4,6.8 M12,8.5 a5.5,5.5 0 0 1 5.5,5.5 c0,1.6 -0.1,3.2 -0.4,4.7 M6.5,14 a5.5,5.5 0 0 1 3,-4.9 M9.8,16.6 c0.1,1.7 0.5,3.3 1.1,4.8")
    val Padlock = yp("M6,10.8 h12 a1.8,1.8 0 0 1 1.8,1.8 v6.4 a1.8,1.8 0 0 1 -1.8,1.8 H6 a1.8,1.8 0 0 1 -1.8,-1.8 v-6.4 A1.8,1.8 0 0 1 6,10.8 Z M8.2,10.8 V7.6 a3.8,3.8 0 0 1 7.6,0 v3.2")
    val Thermometer = yp("M10.2,4 a1.9,1.9 0 0 1 3.8,0 v9.2 a4.6,4.6 0 1 1 -3.8,0 Z M12.1,9.5 v5.2")
    val Scan = yp("M3,8 L3,5 A2,2 0 0 1 5,3 L8,3 M16,3 L19,3 A2,2 0 0 1 21,5 L21,8 M21,16 L21,19 A2,2 0 0 1 19,21 L16,21 M8,21 L5,21 A2,2 0 0 1 3,19 L3,16 M7.5,8 L7.5,16 M10.5,8 L10.5,16 M13.5,8 L13.5,16 M16.5,8 L16.5,16", 1.8f)
    val ChevronLeft = yp("M14.5,5.5 L8,12 L14.5,18.5")
    val ChevronRight = yp("M9.5,5.5 L16,12 L9.5,18.5")
    val ChevronDown = yp("M5.5,9.5 L12,16 L18.5,9.5")
    val Plus = yp("M12,5.2 v13.6 M5.2,12 h13.6")
    val Minus = yp("M5.2,12 h13.6")
    val Close = yp("M6,6 L18,18 M18,6 L6,18")
    val Bookmark = yp("M7.2,4.5 h9.6 a1.6,1.6 0 0 1 1.6,1.6 V20 L12,16.4 L5.6,20 V6.1 a1.6,1.6 0 0 1 1.6,-1.6 Z")
    val Check = yp("M4.8,12.6 L9.8,17.6 L19.2,6.8")
    val Info = yp("M12,12 m-8.4,0 a8.4,8.4 0 1 0 16.8,0 a8.4,8.4 0 1 0 -16.8,0 M12,11 v5 M12,7.6 h0.01")
    val Globe = yp("M12,12 m-8.4,0 a8.4,8.4 0 1 0 16.8,0 a8.4,8.4 0 1 0 -16.8,0 M3.6,12 h16.8 M12,3.6 c2.5,2.3 2.5,14.5 0,16.8 M12,3.6 c-2.5,2.3 -2.5,14.5 0,16.8")

    // Settings & Appearance (10 Dec 2026). Four glyphs the screen needs and the set did not carry.
    /** Verification seal: a ring with a tick through it. Deliberately not a cross. */
    val BadgeCheck = yp("M12,3 a9,9 0 1 0 0.01,0 Z M8.4,12.3 L10.9,14.8 L15.7,9.4")
    /** The scraping-guard card's watermark. */
    val Shield = yp("M12,2.8 L19.2,5.6 V11.8 C19.2,16.3 16.1,19.6 12,21.2 C7.9,19.6 4.8,16.3 4.8,11.8 V5.6 Z M9.2,12 L11.4,14.2 L15.2,10.2")
    /** Appearance card header. */
    val Palette = yp("M12 3c-4.97 0-9 4.03-9 9s4.03 9 9 9c.83 0 1.5-.67 1.5-1.5 0-.39-.15-.74-.39-1.01-.23-.26-.38-.61-.38-.99 0-.83.67-1.5 1.5-1.5H16c2.76 0 5-2.24 5-5 0-4.42-4.03-8-9-8z M6.5 12c-.83 0-1.5-.67-1.5-1.5S5.67 9 6.5 9 8 9.67 8 10.5 7.33 12 6.5 12z M9.5 8C8.67 8 8 7.33 8 6.5S8.67 5 9.5 5s1.5.67 1.5 1.5S10.33 8 9.5 8z M14.5 8c-.83 0-1.5-.67-1.5-1.5S13.67 5 14.5 5s1.5.67 1.5 1.5S15.33 8 14.5 8z M17.5 12c-.83 0-1.5-.67-1.5-1.5S16.67 9 17.5 9s1.5.67 1.5 1.5-.67 1.5-1.5 1.5z")
    /** Sign out. */
    val Logout = yp("M17 7l-1.41 1.41L18.17 11H8v2h10.17l-2.58 2.58L17 17l5-5z M4 5h8V3H4c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h8v-2H4V5z")
    /** Updates: check for a new build. */
    val Refresh = yp("M20.5,12 a8.5,8.5 0 1 1 -2.6,-6.1 M20.5,3.5 v5 h-5")
    /** Saved medicines: the remove control on a saved row. */
    val BookmarkRemove = yp("M6.5,3.5 h11 v17 l-5.5,-3.9 -5.5,3.9 Z M9.5,9.6 h5")

    // ==========================================
    // DYNAMIC DOSAGE FORMS (الشكل الصيدلاني)
    // ==========================================

    /** Pill / Capsule (أقراص أو كبسولات) */


    // ---- Leaflet section marks: one per section, from the 17:09 icon list (Lucide names) ----
    /** Lucide "flask-conical", path transcribed and made absolute (stroke 1.8, round caps like the rest of the set). */
    val FlaskConical = yp("M14,2 L14,8 A2,2 0 0 0 14.245,8.96 L19.755,19.04 A2,2 0 0 1 18,22 L6,22 A2,2 0 0 1 4.245,19.04 L9.755,8.96 A2,2 0 0 0 10,8 L10,2 M6.453,15 L17.547,15 M8.5,2 L15.5,2")
    /** Lucide "stethoscope", path transcribed and made absolute (stroke 1.8, round caps like the rest of the set). */
    val Stethoscope = yp("M11,2 L11,4 M5,2 L5,4 M5,3 L4,3 A2,2 0 0 0 2,5 L2,9 A6,6 0 0 0 14,9 L14,5 A2,2 0 0 0 12,3 L11,3 M8,15 A6,6 0 0 0 20,15 L20,12 M18,10 A2,2 0 1 0 22,10 A2,2 0 1 0 18,10 Z")
    /** Lucide "pill", path transcribed and made absolute (stroke 1.8, round caps like the rest of the set). */
    val PillDose = yp("M10.5,20.5 L20.5,10.5 A4.95,4.95 0 1 0 13.5,3.5 L3.5,13.5 A4.95,4.95 0 1 0 10.5,20.5 M8.5,8.5 L15.5,15.5")
    /** Lucide "ban", path transcribed and made absolute (stroke 1.8, round caps like the rest of the set). */
    val Ban = yp("M2,12 A10,10 0 1 0 22,12 A10,10 0 1 0 2,12 Z M4.929,4.929 L19.07,19.071")
    /** Lucide "triangle-alert", path transcribed and made absolute (stroke 1.8, round caps like the rest of the set). */
    val TriangleAlert = yp("M21.73,18 L13.73,4 A2,2 0 0 0 10.25,4 L2.25,18 A2,2 0 0 0 4,21 L20,21 A2,2 0 0 0 21.73,18 M12,9 L12,13 M12,17 L12.01,17")
    /** Lucide "heart-pulse", path transcribed and made absolute (stroke 1.8, round caps like the rest of the set). */
    val HeartPulse = yp("M2,9.5 A5.5,5.5 0 0 1 11.591,5.824 A0.56,0.56 0 0 0 12.409,5.824 A5.49,5.49 0 0 1 22,9.5 C22,11.79 20.5,13.5 19,15 L13.508,20.313 A2,2 0 0 1 10.508,20.332 L5,15 C3.5,13.5 2,11.8 2,9.5 M3.22,13 L9.5,13 L10,12 L12,16.5 L14,9.5 L15.5,13 L20.77,13")
    /** Lucide "git-compare", path transcribed and made absolute (stroke 1.8, round caps like the rest of the set). */
    val GitCompare = yp("M15,18 A3,3 0 1 0 21,18 A3,3 0 1 0 15,18 Z M3,6 A3,3 0 1 0 9,6 A3,3 0 1 0 3,6 Z M13,6 L16,6 A2,2 0 0 1 18,8 L18,15 M11,18 L8,18 A2,2 0 0 1 6,16 L6,9")
    /** Lucide "baby", path transcribed and made absolute (stroke 1.8, round caps like the rest of the set). */
    val Baby = yp("M10,16 C10.5,16.3 11.2,16.5 12,16.5 M15,12 L15.01,12 M19.38,6.813 A9,9 0 0 1 20.8,10.2 A2,2 0 0 1 20.8,13.8 A9,9 0 0 1 3.2,13.8 A2,2 0 0 1 3.2,10.2 A9,9 0 0 1 12,3 C14,3 15.5,4.1 15.5,5.5 C14.7,5.5 14,5.1 14,4.5 M9,12 L9.01,12")
    /** Lucide "siren", path transcribed and made absolute (stroke 1.8, round caps like the rest of the set). */
    val Siren = yp("M7,18 L7,12 A5,5 0 1 1 17,12 L17,18 M5,21 A1,1 0 0 0 6,22 L18,22 A1,1 0 0 0 19,21 L19,20 A2,2 0 0 0 17,18 L7,18 A2,2 0 0 0 5,20 Z M21,12 L22,12 M18.5,4.5 L18,5 M2,12 L3,12 M12,2 L12,3 M4.929,4.929 L5.636,5.636 M12,12 L12,18")
    /** Lucide "thermometer-snowflake", path transcribed and made absolute (stroke 1.8, round caps like the rest of the set). */
    val ThermometerSnowflake = yp("M10,20 L8.75,17.5 L6,18 M10,4 L8.75,6.5 L6,6 M10.585,15 L10,15 M2,12 L8.5,12 L10,9 M20,14.54 A4,4 0 1 1 16,14.54 L16,4 A2,2 0 0 1 20,4 Z M4,10 L5.5,12 L4,14 M7,21 L10,15 L8.5,12 M7,3 L10,9 L12,9")
    /** Lucide "car", path transcribed and made absolute (stroke 1.8, round caps like the rest of the set). */
    val Car = yp("M19,17 L21,17 C21.6,17 22,16.6 22,16 L22,13 C22,12.1 21.3,11.3 20.5,11.1 C18.7,10.6 16,10 16,10 C15.5,9.6 14.9,9.3 14.2,9.3 L5,9.3 C4.4,9.3 3.9,9.7 3.6,10.2 L2.2,13.1 A3.7,3.7 0 0 0 2,12 L2,16 C2,16.6 2.4,17 3,17 L5,17 M5,17 A2,2 0 1 0 9,17 A2,2 0 1 0 5,17 Z M9,17 L15,17 M15,17 A2,2 0 1 0 19,17 A2,2 0 1 0 15,17 Z")
    /** Lucide "microscope", path transcribed and made absolute (stroke 1.8, round caps like the rest of the set). */
    val Microscope = yp("M6,18 L14,18 M3,22 L21,22 M14,22 A7,7 0 1 0 14,8 L13,8 M9,14 L11,14 M9,12 A2,2 0 0 1 7,10 L7,6 L13,6 L13,10 A2,2 0 0 1 11,12 Z M12,6 L12,3 A1,1 0 0 0 11,2 L9,2 A1,1 0 0 0 8,3 L8,6")
    /** Lucide "layers", path transcribed and made absolute (stroke 1.8, round caps like the rest of the set). */
    val Layers = yp("M12.83,2.18 A2,2 0 0 0 11.17,2.18 L2.6,6.08 A1,1 0 0 0 2.6,7.91 L11.18,11.82 A2,2 0 0 0 12.84,11.82 L21.42,7.92 A1,1 0 0 0 21.42,6.09 Z M2,12 A1,1 0 0 0 2.58,12.91 L11.18,16.82 A2,2 0 0 0 12.83,16.82 L21.41,12.92 A1,1 0 0 0 22,12 M2,17 A1,1 0 0 0 2.58,17.91 L11.18,21.82 A2,2 0 0 0 12.83,21.82 L21.41,17.92 A1,1 0 0 0 22,17")

    val Tools = yp("M4,4 h6 v6 h-6 Z M14,4 h6 v6 h-6 Z M4,14 h6 v6 h-6 Z M14,14 h6 v6 h-6 Z")
    val Pill = yp("M4.5,10.5 a4.2,4.2 0 0 1 6,-6 l9,9 a4.2,4.2 0 0 1 -6,6 l-9,-9 Z M8,14 L14,8")

    /** Injection / Syringe (حقن وسرنجات) */
    val Syringe = yp("M5.28,18.72 L8.11,15.89 M6.41,14.19 L13.84,6.77 L17.23,10.16 L9.81,17.59 Z M12.42,5.35 L18.65,11.58 M15.54,8.46 L18.01,5.99 M16.17,4.15 L19.85,7.83 M12.28,15.11 L10.87,13.7 M14.4,12.99 L12.99,11.58")

    /** Ampoule / Vial (أمبولات وفيالات) */
    val Ampoule = yp("M12,2.4 L10.6,6.4 L10.6,9.2 C8.2,10.2 7.6,12 7.6,14 L7.6,17.2 A4.4,4.4 0 0 0 16.4,17.2 L16.4,14 C16.4,12 15.8,10.2 13.4,9.2 L13.4,6.4 Z M10.6,7.6 L13.4,7.6 M7.6,14.6 Q9.8,13 12,14.6 Q14.2,16.2 16.4,14.6")

    /** Cream / Ointment / Gel (مرهم، كريم، جل، دهان) */
    val Tube = yp("M6.98,7.88 L5.38,4.87 L9.79,2.53 L11.39,5.53 M6.98,7.88 L9.81,19.39 L19.35,14.32 L11.39,5.53 Z M9.81,19.39 L11.55,22.66 L21.09,17.59 L19.35,14.32")

    /** Syrup / Liquid Bottle (شراب ومحاليل فموية) */
    val SyrupBottle = yp("M10,3 H14 V6 L17,9 V19 A2,2 0 0 1 15,21 H9 A2,2 0 0 1 7,19 V9 L10,6 Z M10,13 H14 M12,11 V15")

    /** Eye / Ear Drops (قطرات للعين أو الأذن) */
    val Drops = yp("M9.8,8 L9.8,4.6 A2.2,2.2 0 0 1 14.2,4.6 L14.2,8 M8.6,8 L15.4,8 M10.6,8 L10.6,14.2 L12,17 L13.4,14.2 L13.4,8 M12,18.6 L10.5,20.6 A1.7,1.7 0 1 0 13.5,20.6 Z")

    /** Inhaler / Spray (بخاخات واستنشاق) */
    val Inhaler = yp("M5.5,8 L12.5,8 L12.5,14.4 L16.8,14.4 A1.7,1.7 0 0 1 18.5,16.1 L18.5,18.3 A1.7,1.7 0 0 1 16.8,20 L7.2,20 A1.7,1.7 0 0 1 5.5,18.3 Z M7.5,8 L7.5,3.9 A1.4,1.4 0 0 1 8.9,2.5 L9.1,2.5 A1.4,1.4 0 0 1 10.5,3.9 L10.5,8 M20.4,15.6 L21.8,14.4 M20.8,17.2 L22.2,17.2 M20.4,18.8 L21.8,20")

    /** Suppository / Patch / Sachet (أكياس فوار وتحاميل) */
    val Sachet = yp("M6,5.4 L7.5,3.6 L9,5.4 L10.5,3.6 L12,5.4 L13.5,3.6 L15,5.4 L16.5,3.6 L18,5.4 L18,18.6 L16.5,20.4 L15,18.6 L13.5,20.4 L12,18.6 L10.5,20.4 L9,18.6 L7.5,20.4 L6,18.6 Z M9.5,10.2 L14.5,10.2 M9.5,13.6 L12.6,13.6")

    // ==========================================
    // EDA & PHARMA CATEGORY ICONS (أقسام وهيئات الدواء الخمسة)
    // ==========================================

    /** Human Medicines (أدوية بشرية: كبسولة مائلة وقرص دوائي مقسوم) */
    val HumanMedicines = yp("M4.12,8.86 L8.36,4.62 A3.2,3.2 0 0 1 12.88,9.14 L8.64,13.38 A3.2,3.2 0 0 1 4.12,8.86 Z M20.8,16.4 A4.4,4.4 0 1 0 12,16.4 A4.4,4.4 0 1 0 20.8,16.4 Z M13.6,19.2 L19.2,13.6")
    val Drugs = HumanMedicines

    /** Biologicals & Vaccines (مستحضرات حيوية: لولب حمض نووي DNA مزدوج متناسق) */
    val Biological = yp("M8,3 C8,8 16,8 16,12 C16,16 8,16 8,21 M16,3 C16,8 8,8 8,12 C8,16 16,16 16,21 M8.83,5.47 L15.17,5.47 M15.01,9.84 L8.99,9.84 M15.01,14.16 L8.99,14.16 M8.83,18.53 L15.17,18.53")
    val Dna = Biological

    /** Cosmetics & Personal Care (مستحضرات تجميل: أحمر شفاه مائل مع بريق) */
    val Cosmetics = yp("M7,14 a1,1 0 0 1 1,-1 h6 a1,1 0 0 1 1,1 v6 a1,1 0 0 1 -1,1 h-6 a1,1 0 0 1 -1,-1 Z M8,13 v-3 h6 v3 M8.5,10 v-4.5 a1.5,1.5 0 0 1 1.5,-1.5 h0.5 l3.5,4 v2 Z M18.5,2 l0.7,1.5 1.5,0.7 -1.5,0.7 -0.7,1.5 -0.7,-1.5 -1.5,-0.7 1.5,-0.7 Z")

    /** Pesticides & Agrochemicals (مبيدات: عبوة بخاخ رذاذ مع خطوط رش) */
    val Pesticides = yp("M8.2,14.5 A3.8,5.4 0 1 1 15.8,14.5 A3.8,5.4 0 1 1 8.2,14.5 Z M9.6,9.4 A2.4,2.4 0 0 1 14.4,9.4 M10.6,7.4 L9.2,4.4 M13.4,7.4 L14.8,4.4 M12,10.4 L12,19.8 M8.4,12.4 L4.6,10.8 M8.2,15.4 L4.2,15.4 M8.6,18.2 L5.2,20.2 M15.6,12.4 L19.4,10.8 M15.8,15.4 L19.8,15.4 M15.4,18.2 L18.8,20.2")
    val Biocides = Pesticides

    /** Disinfectants & Antiseptics (مطهرات: زجاجة موزع معقم يدوي بضاغط وصليب طبي) */
    val Disinfectant = yp("M8,13.8 L8,19 A2,2 0 0 0 10,21 L14,21 A2,2 0 0 0 16,19 L16,13.8 L13.6,10.8 L10.4,10.8 Z M10.4,10.8 L10.4,7.6 M13.6,10.8 L13.6,7.6 M9.2,7.6 L9.2,3.8 L15.6,3.8 L15.6,7.6 Z M9.2,5.6 L6.2,5.6 M15.6,5.4 L19,5.4 L19,8.6 M4,3.8 L4.01,3.8 M3.2,5.6 L3.21,5.6 M4,7.4 L4.01,7.4")

    // ==========================================
    // USER ROLES & APP PERSONAS (الأدوار)
    // ==========================================

    /** Regular User / Patient (مستخدم عادي / مريض) */
    val User = yp("M12,12 a4,4 0 1 0 0,-8 a4,4 0 0 0 0,8 Z M5,20 c0,-3.8 3.1,-7 7,-7 c3.9,0 7,3.2 7,7")

    /** Doctor / Physician (طبيب / سماعة طبية) */
    val Doctor = yp("M4.6,3.5 L7.4,3.5 M14.6,3.5 L17.4,3.5 M6,3.5 L6,9.5 A5,5 0 0 0 16,9.5 L16,3.5 M11,14.5 L11,15.6 C11,17.2 12.4,17.8 14.7,17.8 M19.9,17.8 A2.6,2.6 0 1 0 14.7,17.8 A2.6,2.6 0 1 0 19.9,17.8 Z")

    /** Pharmacist (صيدلي / كبسولة وصليب صيدلي) */
    val Pharmacist = yp("M4,11.5 L20,11.5 C20,16.6 16.8,20 12,20 C7.2,20 4,16.6 4,11.5 Z M8.6,21.2 L15.4,21.2 M10.55,8.2 L14.37,3.31 A1.7,1.7 0 0 1 17.05,5.4 L13.23,10.29 A1.7,1.7 0 0 1 10.55,8.2 Z")

    /** Dose Clock / Reminders (تنبيه مواعيد الجرعات) */
    val DoseClock = yp("M12,12 m-8,0 a8,8 0 1 0 16,0 a8,8 0 1 0 -16,0 M12,7 v5 l3,2")

    /** History & Adherence (سجل الالتزام الدوائي) */
    val History = yp("M12,8 v4 l3,3 M3.05,13 A9,9 0 1 0 6,5.3 L3,8 M3,3 v5 h5")

    /** PDF Document Report (تقرير طبي PDF) */
    val PdfDoc = yp("M14,3 L7,3 A2,2 0 0 0 5,5 L5,19 A2,2 0 0 0 7,21 L17,21 A2,2 0 0 0 19,19 L19,8 Z M14,3 L14,8 L19,8 M9,17 L9,14.6 M12,17 L12,11.8 M15,17 L15,13.4")

    /** Medicines Catalog Category (أدوية بشرية) */
    val Medicines = yp("M7.3,2.8 L16.7,2.8 A1.3,1.3 0 0 1 18,4.1 L18,5.9 A1.3,1.3 0 0 1 16.7,7.2 L7.3,7.2 A1.3,1.3 0 0 1 6,5.9 L6,4.1 A1.3,1.3 0 0 1 7.3,2.8 Z M7,7.2 L7,19 A2,2 0 0 0 9,21 L15,21 A2,2 0 0 0 17,19 L17,7.2 M7,10.8 L17,10.8 M7,17 L17,17 M10,13.9 L14,13.9")

    // ==========================================
    // SPECIFICATIONS & PHARMA DETAIL ICONS
    // ==========================================

    /** Package / Box / Container (شكل وحجم العبوة كرتونة ثلاثية الأبعاد) */
    val Package = yp("M12,3 l8,4.5 v9 L12,21 l-8,-4.5 v-9 L12,3 Z M12,12 l8,-4.5 M12,12 v9 M12,12 L4,7.5 M7.5,5.5 l9,5")

    /** Administration Route / Oral Mouth (طريقة الاستخدام ومسار الدواء الفموي) */
    val Route = yp("M4.53,7.22 L7.22,4.53 A2.3,2.3 0 0 1 10.47,7.78 L7.78,10.47 A2.3,2.3 0 0 1 4.53,7.22 Z M11.5,9.5 C16.5,9 19.5,12 19.5,17 M21.64,14.62 L19.5,17 M17.36,14.62 L19.5,17 M11.5,9.5 L11.5,9.5")

    /** Dosage Form / Scored Tablet (شكل القرص الدوائي المقسم) */
    // ---- Dosage form icons (one per form) ----
    val FormFcTablet = yp("M5.72,10.74 L11.85,5.6 A5,5 0 0 1 18.28,13.26 L12.15,18.4 A5,5 0 0 1 5.72,10.74 Z M6.66,12.95 L9.5,10.57")
    val FormChewable = yp("M20.12,10.86 A8.2,8.2 0 1 1 15.85,4.76 A1.3,1.3 0 0 0 17.27,6.79 A1.3,1.3 0 0 0 18.7,8.83 A1.3,1.3 0 0 0 20.12,10.86 M9,10 L9.01,10 M10.5,15.5 L10.51,15.5")
    val FormOdt = yp("M6.28,12.5 A6.6,6.6 0 1 1 17.72,12.5 M8.4,9.2 L15.6,9.2 M15.3,14.92 L15.31,14.92 M12,15.8 L12.01,15.8 M8.7,14.92 L8.71,14.92 M15.21,19.09 L15.22,19.09 M8.79,19.09 L8.8,19.09")
    val FormExtended = yp("M6.7,3.8 L17.3,3.8 A4.2,4.2 0 0 1 17.3,12.2 L6.7,12.2 A4.2,4.2 0 0 1 6.7,3.8 Z M8,8 L8.01,8 M12,8 L12.01,8 M16,8 L16.01,8 M4,18 L20,18 M17.55,15.94 L20,18 M17.55,20.06 L20,18")
    val FormSuspension = yp("M10,3 H14 V6 L17,9 V19 A2,2 0 0 1 15,21 H9 A2,2 0 0 1 7,19 V9 L10,6 Z M8.5,14 c1.2,-1.5 2.4,1.5 3.5,0 s2.4,1.5 3.5,0 M10,17.5 v0.01 M14,11.8 v0.01")
    val FormSolution = yp("M9,3 h6 M10,3 v6 L5,19 a2,2 0 0 0 1.8,3 h10.4 a2,2 0 0 0 1.8,-3 L14,9 V3 M7.5,15 h9")
    val FormOintment = yp("M6.4,3.5 L17.6,3.5 A1.4,1.4 0 0 1 19,4.9 L19,6.6 A1.4,1.4 0 0 1 17.6,8 L6.4,8 A1.4,1.4 0 0 1 5,6.6 L5,4.9 A1.4,1.4 0 0 1 6.4,3.5 Z M6,8 L6,18 A3,3 0 0 0 9,21 L15,21 A3,3 0 0 0 18,18 L18,8 M9,14.5 Q10.5,12.6 12,14.5 Q13.5,16.4 15,14.5")
    val FormGel = yp("M12,3 L7.42,10.26 A6.4,6.4 0 1 0 16.58,10.26 Z M11,15.6 A1.2,1.2 0 1 0 8.6,15.6 A1.2,1.2 0 1 0 11,15.6 Z M14.4,17.4 L14.41,17.4 M14.2,12 Q15.6,12.8 15.9,14.4")
    val FormLotion = yp("M8.5,3.3 L14.5,3.3 L15.8,5.6 M11.5,3.3 L11.5,7 M9.5,7 L13.5,7 M9.1,10 L14.9,10 A2.6,2.6 0 0 1 17.5,12.6 L17.5,18.4 A2.6,2.6 0 0 1 14.9,21 L9.1,21 A2.6,2.6 0 0 1 6.5,18.4 L6.5,12.6 A2.6,2.6 0 0 1 9.1,10 Z M9.5,7 L9.5,10 M13.5,7 L13.5,10 M12,12.6 L10.7,14.6 A1.5,1.5 0 1 0 13.3,14.6 Z")
    val FormSuppository = yp("M3.73,13.27 L9.47,9.26 C12.74,6.96 16.06,6.47 19.13,7.01 C18.59,10.07 16.99,13.02 13.71,15.32 L7.98,19.33 A1.5,1.5 0 0 1 5.89,18.96 L3.37,15.36 A1.5,1.5 0 0 1 3.73,13.27 Z")
    val Blister = yp("M6.9,3 L17.1,3 A2.4,2.4 0 0 1 19.5,5.4 L19.5,18.6 A2.4,2.4 0 0 1 17.1,21 L6.9,21 A2.4,2.4 0 0 1 4.5,18.6 L4.5,5.4 A2.4,2.4 0 0 1 6.9,3 Z M10.55,7.4 A1.35,1.35 0 1 0 7.85,7.4 A1.35,1.35 0 1 0 10.55,7.4 Z M10.55,12 A1.35,1.35 0 1 0 7.85,12 A1.35,1.35 0 1 0 10.55,12 Z M10.55,16.6 A1.35,1.35 0 1 0 7.85,16.6 A1.35,1.35 0 1 0 10.55,16.6 Z M16.15,7.4 A1.35,1.35 0 1 0 13.45,7.4 A1.35,1.35 0 1 0 16.15,7.4 Z M16.15,12 A1.35,1.35 0 1 0 13.45,12 A1.35,1.35 0 1 0 16.15,12 Z M16.15,16.6 A1.35,1.35 0 1 0 13.45,16.6 A1.35,1.35 0 1 0 16.15,16.6 Z")
    val FormPowder = yp("M3.5,20 L20.5,20 M6,20 C7,15 10,11 12,9.4 C14,11 17,15 18,20 M12,15.5 L12.01,15.5 M9.4,18 L9.41,18 M14.8,18 L14.81,18 M12,4.4 L12.01,4.4 M9.6,5.8 L9.61,5.8 M14.4,5.8 L14.41,5.8")
    val FormSpray = yp("M8,10 h8 a1,1 0 0 1 1,1 v8 a2,2 0 0 1 -2,2 H9 a2,2 0 0 1 -2,-2 v-8 a1,1 0 0 1 1,-1 Z M10,10 V7 h4 v3 M10,7 L8.6,5.4 H14 L14,7 M5,5.2 h0.01 M3.6,7.6 h0.01 M5.2,9.8 h0.01 M12,15.5 m-1.8,0 a1.8,1.8 0 1 0 3.6,0 a1.8,1.8 0 1 0 -3.6,0")
    /** Aerosol (بخاخ ضاغط): the glyph the biocide cards already draw. Moa wants this exact asset on the
     *  Drug details screen too (2026-12-05), so it is reused verbatim, never redrawn. */
    val FormAerosol = yp("M9,9 H15 A1.4,1.4 0 0 1 16.4,10.4 V19.4 A1.6,1.6 0 0 1 14.8,21 H9.2 A1.6,1.6 0 0 1 7.6,19.4 V10.4 A1.4,1.4 0 0 1 9,9 Z M7.6,11.2 H16.4 M10.9,9 V7.1 A1,1 0 0 1 11.9,6.1 H12.5 A1,1 0 0 1 13.5,7.1 V9 M13.5,7.5 H15.2 M9.6,14.4 H14.4 M17,6.6 L17.01,6.6 M19.2,5 L19.21,5 M19.2,8.2 L19.21,8.2")

    val FormPatch = yp("M6.5,3.5 L17.5,3.5 A2.5,2.5 0 0 1 20,6 L20,14 L14,20 L6.5,20 A2.5,2.5 0 0 1 4,17.5 L4,6 A2.5,2.5 0 0 1 6.5,3.5 Z M14,20 L14,16.4 A2.4,2.4 0 0 1 16.4,14 L20,14 M13,9.8 A3.2,3.2 0 1 0 6.6,9.8 A3.2,3.2 0 1 0 13,9.8 Z")

    val Tablet = yp("M20,10 A8,4 0 0 1 4,10 A8,4 0 0 1 20,10 Z M4,10 L4,14 A8,4 0 0 0 20,14 L20,10 M12,6 L12,14")

    /** Strength / Dosage Concentration (التركيز والجرعة) */
    val Strength = yp("M8.5,3.2 L8.5,19 A2,2 0 0 0 10.5,21 L13.5,21 A2,2 0 0 0 15.5,19 L15.5,3.2 M7.3,3.2 L16.7,3.2 M15.5,6.6 L13,6.6 M15.5,9.6 L12,9.6 M15.5,12.6 L13,12.6 M8.5,16 L15.5,16")

    /** Pharmaceutical Manufacturer / Factory (الشركة المصنعة والمصنع الدوائي) */
    val Company = yp("M2,20 h20 M3,20 V9 l6,4 V9 l6,4 V4 h5 v16 M17,8 h0.01")

    /** Active Ingredient / Chemical Laboratory Flask (المادة الفعالة ودورق كيميائي) */
    val Molecule = yp("M10.6,8.1 L15.19,10.75 L15.19,16.05 L10.6,18.7 L6.01,16.05 L6.01,10.75 Z M10.6,8.1 L10.6,6 M12.2,4.4 A1.6,1.6 0 1 0 9,4.4 A1.6,1.6 0 1 0 12.2,4.4 Z M15.19,16.05 L18.4,17.9 M21.5,18.5 A1.6,1.6 0 1 0 18.3,18.5 A1.6,1.6 0 1 0 21.5,18.5 Z")


    // ---------------------------------------------------------------------------------------------
    // Glyphs for the 11 Dec tools hub and edit-account screens. Same weight and grid as the rest of
    // the set: 24 grid, 1.8 stroke, round caps. None of them is a cross, by rule.
    // ---------------------------------------------------------------------------------------------

    /** Shield with an exclamation: drug interactions. */
    val ShieldAlert = yp("M12,2.6 L19.8,5.6 V11.8 C19.8,16.6 16.5,19.8 12,21.4 C7.5,19.8 4.2,16.6 4.2,11.8 V5.6 Z M12,8.2 V12.4 M12,15.5 h0.01")

    /** Shield with a tick: the verified badge on the identity card. */
    val ShieldCheck = yp("M12,2.6 L19.8,5.6 V11.8 C19.8,16.6 16.5,19.8 12,21.4 C7.5,19.8 4.2,16.6 4.2,11.8 V5.6 Z M8.5,11.6 L11.1,14.2 L15.6,9.4")

    /**
     * Plain shield: the account-security watermark.
     *
     * Named ShieldSecurity, not Shield: the release line already has a `Shield` (a shield with a tick
     * inside, used by the Settings watermark), and two properties with one name made every
     * `YpIcons.Shield` reference ambiguous at compile time. A rename cannot change a pixel; deleting
     * either one could silently swap a glyph on a screen, so both shapes stay and only the name moved
     * (main, 11 Dec 2026).
     */
    val ShieldSecurity = yp("M12,2.6 L19.8,5.6 V11.8 C19.8,16.6 16.5,19.8 12,21.4 C7.5,19.8 4.2,16.6 4.2,11.8 V5.6 Z")

    /** Sealed tick: the verified watermark on the identity card. */
    val Verified = yp("M12,12 m-8.6,0 a8.6,8.6 0 1 0 17.2,0 a8.6,8.6 0 1 0 -17.2,0 M8.4,12.2 L10.9,14.7 L15.7,9.3")

    /** Clock face: reminders. */
    val Schedule = yp("M12,12 m-8.4,0 a8.4,8.4 0 1 0 16.8,0 a8.4,8.4 0 1 0 -16.8,0 M12,7.4 V12 L15.3,14.1")

    /** Bell with sound waves: notifications. */
    val NotificationsActive = yp("M6,16.4 V11 a6,6 0 0 1 12,0 v5.4 L20,18.2 H4 Z M10,21 h4 M3.6,6.4 a9,9 0 0 0 -0.9,3.6 M20.4,6.4 a9,9 0 0 1 0.9,3.6")

    /** Arrow out of a tray: upload a photo from files. */
    val Upload = yp("M12,16.4 V4.6 M7.6,9 L12,4.6 L16.4,9 M4.4,19.6 H19.6")

    /** Shield with a question mark: no verification request yet. */
    val ShieldQuestion = yp("M12,2.6 L19.8,5.6 V11.8 C19.8,16.6 16.5,19.8 12,21.4 C7.5,19.8 4.2,16.6 4.2,11.8 V5.6 Z M9.7,9.6 a2.3,2.3 0 1 1 2.9,2.2 c-0.4,0.2 -0.6,0.5 -0.6,0.9 v0.4 M12,16.2 h0.01")

    /** Shield struck out: a rejected request. */
    val ShieldX = yp("M12,2.6 L19.8,5.6 V11.8 C19.8,16.6 16.5,19.8 12,21.4 C7.5,19.8 4.2,16.6 4.2,11.8 V5.6 Z M9.2,8.9 L14.8,14.5 M14.8,8.9 L9.2,14.5")

    /** Cloud with an arrow: the file dropzone. */
    val UploadCloud = yp("M7.4,18.2 a4.4,4.4 0 0 1 -0.4,-8.8 a5.6,5.6 0 0 1 10.7,-1.2 a4.2,4.2 0 0 1 0.9,8.3 M12,20.6 V11.2 M8.9,14.1 L12,11 L15.1,14.1")

    /** A page with a tick: one uploaded document. */
    val FileCheck = yp("M6.5,3.4 h7.2 l4.3,4.3 v12.9 a1.6,1.6 0 0 1 -1.6,1.6 H6.5 a1.6,1.6 0 0 1 -1.6,-1.6 V5 a1.6,1.6 0 0 1 1.6,-1.6 Z M13.5,3.6 V8 h4.4 M8.8,14.6 L11,16.8 L15.2,11.8")

    /** Paper plane: send the request. */
    val Send = yp("M21.2,3.2 L2.9,10.4 L9.6,12.8 L12,19.5 Z M9.6,12.8 L21.2,3.2")

    /** Back arrow that mirrors itself in an RTL layout, so Arabic and English both point backwards. */
    val ArrowBack: ImageVector = ImageVector.Builder(
        name = "yp-arrow-back", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f, autoMirror = true
    ).addPath(
        pathData = androidx.compose.ui.graphics.vector.PathParser().parsePathString("M19,12 H5 M11,6 L5,12 L11,18").toNodes(),
        fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
        strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round
    ).build()
}

@Composable
fun YpIcon(icon: ImageVector, contentDescription: String?, tint: Color, modifier: Modifier = Modifier, size: Dp = 24.dp) {
    Icon(imageVector = icon, contentDescription = contentDescription, tint = tint,
        modifier = modifier.then(Modifier.size(size)))
}

/**
 * Intelligent icon resolver based on dosage form / pharmaceutical description
 */
object DosageFormVisualizer {

    /** Route-of-administration icon chosen from the actual text — Moa's route icon set (YpRouteIcons). */
    fun routeIcon(text: String?): ImageVector {
        val t = (text ?: "").lowercase()
        return when {
            t.contains("sublingual") || t.contains("تحت اللسان") -> YpRouteIcons.Sublingual
            t.contains("buccal") || t.contains("شدقي") -> YpRouteIcons.Buccal
            t.contains("intradermal") || t.contains("داخل الجلد") || t.contains("i.d") -> YpRouteIcons.Id
            t.contains("transdermal") || t.contains("لصقة") -> YpRouteIcons.Transdermal
            t.contains("i.v") || t.contains("intraven") || t.contains("وريد") -> YpRouteIcons.Iv
            t.contains("i.m") || t.contains("intramus") || t.contains("عضل") -> YpRouteIcons.Im
            t.contains("subcut") || t.contains("تحت الجلد") -> YpRouteIcons.Sc
            t.contains("parenteral") || t.contains("inject") || t.contains("حقن") || t.contains("حقنة") -> YpRouteIcons.Iv
            t.contains("ophth") || t.contains("eye") || t.contains("عين") -> YpRouteIcons.Ophthalmic
            t.contains("otic") || t.contains("ear") || t.contains("أذن") || t.contains("اذن") -> YpRouteIcons.Otic
            t.contains("nasal") || t.contains("أنف") || t.contains("انف") -> YpRouteIcons.Nasal
            t.contains("inhal") || t.contains("استنشاق") -> YpRouteIcons.Inhalation
            t.contains("topical") || t.contains("derm") || t.contains("cutan") || t.contains("extern") || t.contains("موضع") || t.contains("جلد") -> YpRouteIcons.Topical
            t.contains("rectal") || t.contains("شرج") -> YpRouteIcons.Rectal
            t.contains("vagin") || t.contains("مهبل") -> YpRouteIcons.Vaginal
            t.contains("oral") || t.contains("فموي") || t.contains("فم") -> YpRouteIcons.Oral
            else -> YpIcons.Route
        }
    }

    /** Pack-type icon chosen from the actual pack text. */
    fun packIcon(text: String?): ImageVector {
        val t = (text ?: "").lowercase()
        return when {
            t.contains("vial") || t.contains("amp") || t.contains("فيال") || t.contains("امبول") || t.contains("أمبول") -> YpIcons.Ampoule
            t.contains("bottle") || t.contains("syrup") || t.contains("زجاج") || t.contains("عبوة بلاستيك") || t.contains("زجاجة") -> YpIcons.SyrupBottle
            t.contains("tube") || t.contains("أنبوب") || t.contains("انبوب") -> YpIcons.Tube
            t.contains("sachet") || t.contains("كيس") || t.contains("أكياس") -> YpIcons.Sachet
            t.contains("syringe") || t.contains("سرنج") || t.contains("محقن") -> YpIcons.Syringe
            t.contains("inhaler") || t.contains("spray") || t.contains("بخاخ") -> YpIcons.Inhaler
            t.contains("blister") || t.contains("strip") || t.contains("شريط") || t.contains("بليستر") -> YpIcons.Blister
            else -> YpIcons.Package
        }
    }


    data class FormVisual(
        val icon: ImageVector,
        val labelEn: String,
        val labelAr: String,
        val badgeBg: Color,
        val iconTint: Color
    )

    fun resolve(text: String?, category: String? = null): FormVisual {
        val t = (text ?: "").lowercase()
        val cat = (category ?: "").lowercase()

        // 1. Check Category First if relevant
        if (cat == "cosmetics") {
            return FormVisual(YpIcons.Cosmetics, "Cosmetic", "مستحضرات تجميل", Color(0xFFFCE4EC), Color(0xFFC2185B))
        }
        if (cat == "biocides" || cat == "pesticides") {
            return FormVisual(YpIcons.Pesticides, "Pesticides", "مبيدات", Color(0xFFE8F5E9), Color(0xFF2E7D32))
        }
        if (cat == "disinfectants") {
            return FormVisual(YpIcons.Disinfectant, "Disinfectant", "مطهرات", Color(0xFFE0F2F1), Color(0xFF00796B))
        }
        if (cat == "biological") {
            return FormVisual(YpIcons.Biological, "Biological", "مستحضر حيوي", Color(0xFFEDE7F6), Color(0xFF512DA8))
        }

        // 2a. Shared dosage-form rules first (word-boundary matching, per-family colours)
        DosageForms.kindOf(text)?.let { k -> val st = FormStyles.of(k); return FormVisual(k.icon, k.en, k.ar, st.tint, st.color) }

        // 2. Resolve by Pharmaceutical Form Keywords
        val byKeyword: FormVisual? = when {
            // Ampoules / Vials (أمبولات وفيالات)
            t.contains("amp") || t.contains("vial") || t.contains("فيال") || t.contains("امبول") || t.contains("أمبول") -> {
                FormVisual(YpIcons.Ampoule, "Ampoule / Vial", "أمبول / فيال", Color(0xFFFFF3E0), Color(0xFFE65100))
            }

            // Injections / Infusions (حقن ومحاليل وريدية)
            t.contains("inject") || t.contains("i.v") || t.contains("i.m") || t.contains("infusion") || t.contains("حقن") || t.contains("تسريب") -> {
                FormVisual(YpIcons.Syringe, "Injection", "حقن", Color(0xFFEDE7F6), Color(0xFF5E35B1))
            }

            // Creams / Ointments / Gels (كريم، مرهم، جل، دهان)
            t.contains("cream") || t.contains("ointment") || t.contains("gel") || t.contains("كريم") || t.contains("مرهم") || t.contains("جل") || t.contains("دهان") || t.contains("topical") -> {
                FormVisual(YpIcons.Tube, "Cream / Gel", "كريم / جل", Color(0xFFE0F2F1), Color(0xFF00796B))
            }

            // Syrups / Suspensions / Oral Liquids (شراب، معلق)
            t.contains("syrup") || t.contains("suspension") || t.contains("solution") || t.contains("شراب") || t.contains("معلق") || t.contains("محلول") -> {
                FormVisual(YpIcons.SyrupBottle, "Syrup / Liquid", "شراب / معلق", Color(0xFFFFF8E1), Color(0xFFF57F17))
            }

            // Drops (قطرات للعين أو الأذن أو الأنف)
            t.contains("drop") || t.contains("eye") || t.contains("ear") || t.contains("قطر") -> {
                FormVisual(YpIcons.Drops, "Drops", "قطرة", Color(0xFFE1F5FE), Color(0xFF0288D1))
            }

            // Inhalers / Sprays (بخاخ واستنشاق)
            t.contains("inhal") || t.contains("spray") || t.contains("aerosol") || t.contains("بخاخ") || t.contains("استنشاق") -> {
                FormVisual(YpIcons.Inhaler, "Inhaler / Spray", "بخاخ", Color(0xFFF3E5F5), Color(0xFF7B1FA2))
            }

            // Sachets / Effervescent Powders (أكياس فوار)
            t.contains("sachet") || t.contains("powder") || t.contains("effervescent") || t.contains("كيس") || t.contains("فوار") || t.contains("بودرة") -> {
                FormVisual(YpIcons.Sachet, "Sachet / Powder", "كيس / بودرة", Color(0xFFFBE9E7), Color(0xFFD84315))
            }

            // Capsules (كبسولات)
            t.contains("cap") || t.contains("كبسول") -> {
                FormVisual(YpIcons.Pill, "Capsule", "كبسولة", Color(0xFFEFF8F3), Color(0xFF0E9F66))
            }

            // Tablets (أقراص) & Default
            else -> null
        }
        if (byKeyword != null) return byKeyword

        // 3. Fall back to the shared dosage-form rules (after the keyword chain, so per-form colours win)
        DosageForms.kindOf(text)?.let { k -> return FormVisual(k.icon, k.en, k.ar, Color(0xFFE0F2F1), Color(0xFF00796B)) }

        // 4. Unknown form: neutral box, never a tablet
        val ns = FormStyles.of(null)
        return FormVisual(YpIcons.Package, "Other form", "شكل آخر", ns.tint, ns.color)
    }
}

@Composable
fun YpGlyph(icon: ImageVector, size: Dp, tint: Color = Color.Unspecified, modifier: Modifier = Modifier) {
    YpIcon(icon, null, if (tint == Color.Unspecified) androidx.compose.material3.LocalContentColor.current else tint, modifier, size)
}
