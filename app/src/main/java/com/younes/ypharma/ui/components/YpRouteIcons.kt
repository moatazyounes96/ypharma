package com.younes.ypharma.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Route-of-administration icon set v2 (Moa, route-icons-redesigned-v2.zip, msg 47586926).
 * 48x48 grid, stroke 2.6, round caps/joins, black so the standard Icon tint applies (soft fills keep their alpha).
 * Dashes are baked into the paths; group rotate/translate come from the SVG.
 */
object YpRouteIcons {

    val Buccal: ImageVector =
        ImageVector.Builder(name = "ri", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 48f, viewportHeight = 48f).apply {
            addPath(pathData = PathParser().parsePathString("M8 21 C8 12 13.5 7 20.5 7 C27.5 7 33 12 33 21 C33 22 32.9 23 32.7 24").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M8 21 C8 32 13.5 40 20.5 40 C23.2 40 25.6 39 27.5 37.2").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M20.5 17.5 V22 L19 23").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M16 28.5 Q20.5 31 24.5 28.5").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 42,30 A 8.5,8.5 0 0 1 41.29,33.402 M 39.969,35.514 A 8.5,8.5 0 0 1 37.221,37.642 M 34.846,38.393 A 8.5,8.5 0 0 1 31.375,38.23 M 29.08,37.26 A 8.5,8.5 0 0 1 26.544,34.885 M 25.426,32.658 A 8.5,8.5 0 0 1 25.037,29.205 M 25.631,26.786 A 8.5,8.5 0 0 1 27.575,23.905 M 29.597,22.449 A 8.5,8.5 0 0 1 32.945,21.518 M 35.428,21.721 A 8.5,8.5 0 0 1 38.58,23.185 M 40.337,24.95 A 8.5,8.5 0 0 1 41.787,28.109").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.4f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addGroup(rotate = -25f, pivotX = 0f, pivotY = 0f, scaleX = 1f, scaleY = 1f, translationX = 33.5f, translationY = 30f)
            addPath(pathData = PathParser().parsePathString("M -4.2,0 A 4.2,2.6 0 1 0 4.2,0 A 4.2,2.6 0 1 0 -4.2,0 Z").toNodes(), fill = SolidColor(Color.Black.copy(alpha = 0.22f)), stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            clearGroup()
            }.build()

    val Id: ImageVector =
        ImageVector.Builder(name = "ri", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 48f, viewportHeight = 48f).apply {
            addPath(pathData = PathParser().parsePathString("M5 34 H11 C13.5 27.5 21.5 27.5 24 34 H43").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M11 34 C13.5 27.5 21.5 27.5 24 34 Z").toNodes(), fill = SolidColor(Color.Black.copy(alpha = 0.18f)))
            addPath(pathData = PathParser().parsePathString("M 5,41 L 8,41 M 11,41 L 14,41 M 17,41 L 20,41 M 23,41 L 26,41 M 29,41 L 32,41 M 35,41 L 38,41 M 41,41 L 43,41").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addGroup(rotate = -20f, pivotX = 0f, pivotY = 0f, scaleX = 0.95f, scaleY = 0.95f, translationX = 17f, translationY = 32f)
            addPath(pathData = PathParser().parsePathString("M0 0 H10").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M10 -2 H12.5 V2 H10 Z").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 13.5,-3.8 L 23,-3.8 A 1,1 0 0 1 24,-2.8 L 24,2.8 A 1,1 0 0 1 23,3.8 L 13.5,3.8 A 1,1 0 0 1 12.5,2.8 L 12.5,-2.8 A 1,1 0 0 1 13.5,-3.8 Z").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M16 -3.8 V-1.5 M19.5 -3.8 V-1.5").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M24 -6 V6 M24 0 H28.5 M28.5 -3.8 V3.8").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            clearGroup()
            }.build()

    val Im: ImageVector =
        ImageVector.Builder(name = "ri", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 48f, viewportHeight = 48f).apply {
            addPath(pathData = PathParser().parsePathString("M6 29 H42").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 6,34.5 L 9,34.5 M 12,34.5 L 15,34.5 M 18,34.5 L 21,34.5 M 24,34.5 L 27,34.5 M 30,34.5 L 33,34.5 M 36,34.5 L 39,34.5").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 6,34.5 L 42,34.5 L 42,42.5 L 6,42.5 Z").toNodes(), fill = SolidColor(Color.Black.copy(alpha = 0.1f)))
            addPath(pathData = PathParser().parsePathString("M10 41 L14 36.5 M16.5 41 L20.5 36.5 M30 41 L34 36.5 M36.5 41 L40.5 36.5").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addGroup(rotate = -90f, pivotX = 0f, pivotY = 0f, scaleX = 1.12f, scaleY = 1.12f, translationX = 24f, translationY = 39f)
            addPath(pathData = PathParser().parsePathString("M0 0 H10").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M10 -2 H12.5 V2 H10 Z").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 13.5,-3.8 L 23,-3.8 A 1,1 0 0 1 24,-2.8 L 24,2.8 A 1,1 0 0 1 23,3.8 L 13.5,3.8 A 1,1 0 0 1 12.5,2.8 L 12.5,-2.8 A 1,1 0 0 1 13.5,-3.8 Z").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M16 -3.8 V-1.5 M19.5 -3.8 V-1.5").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M24 -6 V6 M24 0 H28.5 M28.5 -3.8 V3.8").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            clearGroup()
            }.build()

    val Inhalation: ImageVector =
        ImageVector.Builder(name = "ri", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 48f, viewportHeight = 48f).apply {
            addPath(pathData = PathParser().parsePathString("M12 15 V9 C12 7.5 13.2 6.5 14.7 6.5 H21.3 C22.8 6.5 24 7.5 24 9 V15").toNodes(), fill = SolidColor(Color.Black.copy(alpha = 0.12f)), stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M10 15 H26 V26.5 H33 C34.7 26.5 36 27.8 36 29.5 V36.5 C36 38.2 34.7 39.5 33 39.5 H14.5 C12 39.5 10 37.5 10 35 V15 Z").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M31 26.5 V39.5").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M39.5 29.5 L43.5 26.5").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M40 33 H44.5").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M39.5 36.5 L43.5 39.5").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()

    val Iv: ImageVector =
        ImageVector.Builder(name = "ri", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 48f, viewportHeight = 48f).apply {
            addPath(pathData = PathParser().parsePathString("M19 6 H29 M24 6 V9").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 16,9 L 32,9 A 4,4 0 0 1 36,13 L 36,25 A 4,4 0 0 1 32,29 L 16,29 A 4,4 0 0 1 12,25 L 12,13 A 4,4 0 0 1 16,9 Z").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M12 16 H36").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M12 16 H36 V25 A4 4 0 0 1 32 29 H16 A4 4 0 0 1 12 25 Z").toNodes(), fill = SolidColor(Color.Black.copy(alpha = 0.1f)))
            addPath(pathData = PathParser().parsePathString("M24 19.5 V25.5 M21 22.5 H27").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.4f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M21 29 V35 C21 36.8 22.3 38 24 38 C25.7 38 27 36.8 27 35 V29").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 22.6,33.5 A 1.4,1.4 0 1 0 25.4,33.5 A 1.4,1.4 0 1 0 22.6,33.5 Z").toNodes(), fill = SolidColor(Color.Black.copy(alpha = 1f)))
            addPath(pathData = PathParser().parsePathString("M24 38 V40.5 C24 42.5 25.5 43.5 28 43.5 H37").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()

    val Nasal: ImageVector =
        ImageVector.Builder(name = "ri", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 48f, viewportHeight = 48f).apply {
            addPath(pathData = PathParser().parsePathString("M18 6 C17 12.5 14 17.5 11 21 C9.5 23 10.5 26 13.5 26 H20 C22.5 26 24 24.5 24 22.5").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M15 23.5 C16.5 22 19 22 20.5 23.5").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M22.5 29 L20.5 26.5 M26 27.5 L24.5 25").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addGroup(rotate = -25f, pivotX = 0f, pivotY = 0f, scaleX = 1f, scaleY = 1f, translationX = 33.5f, translationY = 35.5f)
            addPath(pathData = PathParser().parsePathString("M-2.8 -3.5 L-1.6 -10.5 H1.6 L2.8 -3.5").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M-7.5 -3.5 H7.5").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M-5.5 -3.5 H5.5 C6.8 -3.5 7.8 -2.5 7.8 -1.2 V6 C7.8 7.2 6.8 8.2 5.5 8.2 H-5.5 C-6.8 8.2 -7.8 7.2 -7.8 6 V-1.2 C-7.8 -2.5 -6.8 -3.5 -5.5 -3.5 Z").toNodes(), fill = SolidColor(Color.Black.copy(alpha = 0.1f)), stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            clearGroup()
            }.build()

    val Ophthalmic: ImageVector =
        ImageVector.Builder(name = "ri", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 48f, viewportHeight = 48f).apply {
            addPath(pathData = PathParser().parsePathString("M6 34 C11 25.5 17.5 23.5 24 23.5 C30.5 23.5 37 25.5 42 34 C37 42 30.5 43.5 24 43.5 C17.5 43.5 11 42 6 34 Z").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 18.2,34 A 5.8,5.8 0 1 0 29.8,34 A 5.8,5.8 0 1 0 18.2,34 Z").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 21.6,34 A 2.4,2.4 0 1 0 26.4,34 A 2.4,2.4 0 1 0 21.6,34 Z").toNodes(), fill = SolidColor(Color.Black.copy(alpha = 1f)))
            addPath(pathData = PathParser().parsePathString("M24 15.5 C24 15.5 26.8 18.8 26.8 20.4 A2.8 2.8 0 0 1 21.2 20.4 C21.2 18.8 24 15.5 24 15.5 Z").toNodes(), fill = SolidColor(Color.Black.copy(alpha = 0.2f)), stroke = SolidColor(Color.Black), strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addGroup(rotate = 42f, pivotX = 0f, pivotY = 0f, scaleX = 1f, scaleY = 1f, translationX = 27f, translationY = 14f)
            addPath(pathData = PathParser().parsePathString("M-1.4 0 H1.4 L2.5 -5 H-2.5 Z").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M-4.5 -5 H4.5 V-8 H-4.5 Z").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M-2.8 -8 V-11 A2.8 2.8 0 0 1 2.8 -11 V-8").toNodes(), fill = SolidColor(Color.Black.copy(alpha = 0.14f)), stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            clearGroup()
            }.build()

    val Oral: ImageVector =
        ImageVector.Builder(name = "ri", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 48f, viewportHeight = 48f).apply {
            addPath(pathData = PathParser().parsePathString("M8 11 H24 L22 38.5 C21.9 40 20.7 41 19.2 41 H12.8 C11.3 41 10.1 40 10 38.5 L8 11 Z").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M9 21 Q12.5 19 16 21 T23 21").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M9.3 21 Q12.5 19 16 21 T22.7 21 L21.7 38.5 C21.6 39.8 20.6 40.7 19.2 40.7 H12.8 C11.4 40.7 10.4 39.8 10.3 38.5 Z").toNodes(), fill = SolidColor(Color.Black.copy(alpha = 0.1f)))
            addGroup(rotate = 35f, pivotX = 0f, pivotY = 0f, scaleX = 1f, scaleY = 1f, translationX = 34f, translationY = 26f)
            addPath(pathData = PathParser().parsePathString("M 0,-10 L 0,-10 A 5,5 0 0 1 5,-5 L 5,5 A 5,5 0 0 1 0,10 L 0,10 A 5,5 0 0 1 -5,5 L -5,-5 A 5,5 0 0 1 0,-10 Z").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M-5 0 H5").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M-5 0 H5 V5 A5 5 0 0 1 -5 5 Z").toNodes(), fill = SolidColor(Color.Black.copy(alpha = 0.18f)))
            clearGroup()
            }.build()

    val Otic: ImageVector =
        ImageVector.Builder(name = "ri", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 48f, viewportHeight = 48f).apply {
            addPath(pathData = PathParser().parsePathString("M9.5 24.5 C9 15.5 14 10 20 10 C25.5 10 29 14.5 29 20 C29 25 24.5 27.5 23 32.5 C21.8 37 19 40.5 15.5 40.5 C12 40.5 10 38 10 35").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M15 24 C15 18.5 17.8 15.5 20.8 15.5 C23.2 15.5 24.2 18 23 20.8 C21.2 24 18.5 25.2 18.5 29 C18.5 31.5 16.8 33 15.5 32").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.3f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M30.5 23 C30.5 23 33.2 26 33.2 27.6 A2.7 2.7 0 0 1 27.8 27.6 C27.8 26 30.5 23 30.5 23 Z").toNodes(), fill = SolidColor(Color.Black.copy(alpha = 0.2f)), stroke = SolidColor(Color.Black), strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addGroup(rotate = 42f, pivotX = 0f, pivotY = 0f, scaleX = 1f, scaleY = 1f, translationX = 33f, translationY = 20f)
            addPath(pathData = PathParser().parsePathString("M-1.4 0 H1.4 L2.5 -5 H-2.5 Z").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M-4.5 -5 H4.5 V-8 H-4.5 Z").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M-2.8 -8 V-11 A2.8 2.8 0 0 1 2.8 -11 V-8").toNodes(), fill = SolidColor(Color.Black.copy(alpha = 0.14f)), stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            clearGroup()
            }.build()

    val Rectal: ImageVector =
        ImageVector.Builder(name = "ri", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 48f, viewportHeight = 48f).apply {
            addPath(pathData = PathParser().parsePathString("M17 31.5 V19.5 C17 12.5 20.5 7.5 24 6.5 C27.5 7.5 31 12.5 31 19.5 V31.5 C31 33 29.8 34 28.2 34 H19.8 C18.2 34 17 33 17 31.5 Z").toNodes(), fill = SolidColor(Color.Black.copy(alpha = 0.12f)), stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M17 29 H31").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M20.8 20 C20.8 15.5 22 12.5 23.5 11").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M24 42.5 V37.5 M21 40 L24 37.5 L27 40").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()

    val Sc: ImageVector =
        ImageVector.Builder(name = "ri", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 48f, viewportHeight = 48f).apply {
            addPath(pathData = PathParser().parsePathString("M6 29 H42").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 6,29 L 42,29 L 42,40 L 6,40 Z").toNodes(), fill = SolidColor(Color.Black.copy(alpha = 0.09f)))
            addPath(pathData = PathParser().parsePathString("M 9.4,34.5 A 2.1,2.1 0 1 0 13.6,34.5 A 2.1,2.1 0 1 0 9.4,34.5 Z").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 29.4,34.5 A 2.1,2.1 0 1 0 33.6,34.5 A 2.1,2.1 0 1 0 29.4,34.5 Z").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 35.9,34.5 A 2.1,2.1 0 1 0 40.1,34.5 A 2.1,2.1 0 1 0 35.9,34.5 Z").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 6,40 L 9,40 M 12,40 L 15,40 M 18,40 L 21,40 M 24,40 L 27,40 M 30,40 L 33,40 M 36,40 L 39,40").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addGroup(rotate = -45f, pivotX = 0f, pivotY = 0f, scaleX = 1.06f, scaleY = 1.06f, translationX = 18.5f, translationY = 34.5f)
            addPath(pathData = PathParser().parsePathString("M0 0 H10").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M10 -2 H12.5 V2 H10 Z").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 13.5,-3.8 L 23,-3.8 A 1,1 0 0 1 24,-2.8 L 24,2.8 A 1,1 0 0 1 23,3.8 L 13.5,3.8 A 1,1 0 0 1 12.5,2.8 L 12.5,-2.8 A 1,1 0 0 1 13.5,-3.8 Z").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M16 -3.8 V-1.5 M19.5 -3.8 V-1.5").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M24 -6 V6 M24 0 H28.5 M28.5 -3.8 V3.8").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            clearGroup()
            }.build()

    val Sublingual: ImageVector =
        ImageVector.Builder(name = "ri", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 48f, viewportHeight = 48f).apply {
            addPath(pathData = PathParser().parsePathString("M6 21 C11 13 18 11.5 24 15.5 C30 11.5 37 13 42 21 C38 35 31 41 24 41 C17 41 10 35 6 21 Z").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M11 21 C16 18.5 32 18.5 37 21").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M15 27.5 C15 19.5 33 19.5 33 27.5 C33 30 29 31 24 31 C19 31 15 30 15 27.5 Z").toNodes(), fill = SolidColor(Color.Black.copy(alpha = 0.08f)), stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M24 21.5 V26.5").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 19.5,35.5 A 4.5,2.5 0 1 0 28.5,35.5 A 4.5,2.5 0 1 0 19.5,35.5 Z").toNodes(), fill = SolidColor(Color.Black.copy(alpha = 0.22f)), stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()

    val Topical: ImageVector =
        ImageVector.Builder(name = "ri", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 48f, viewportHeight = 48f).apply {
            addPath(pathData = PathParser().parsePathString("M6 40 H42").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M10 40 C9.5 35 12.5 32 16.5 32.8 C18.8 30 24 31 25 35 C25.8 37.8 23.8 40 20.8 40").toNodes(), fill = SolidColor(Color.Black.copy(alpha = 0.16f)), stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addGroup(rotate = -42f, pivotX = 0f, pivotY = 0f, scaleX = 1f, scaleY = 1f, translationX = 22.5f, translationY = 28.5f)
            addPath(pathData = PathParser().parsePathString("M0 -1.8 H4.5 V1.8 H0 Z").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M4.5 -5.5 H22 L24 -7 V7 L22 5.5 H4.5 Z").toNodes(), fill = SolidColor(Color.Black.copy(alpha = 0.08f)), stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M21 -5.5 V5.5").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            clearGroup()
            }.build()

    val Transdermal: ImageVector =
        ImageVector.Builder(name = "ri", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 48f, viewportHeight = 48f).apply {
            addPath(pathData = PathParser().parsePathString("M 16,7 L 32,7 A 5,5 0 0 1 37,12 L 37,24 A 5,5 0 0 1 32,29 L 16,29 A 5,5 0 0 1 11,24 L 11,12 A 5,5 0 0 1 16,7 Z").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 19.5,12.5 L 28.5,12.5 A 2.5,2.5 0 0 1 31,15 L 31,21 A 2.5,2.5 0 0 1 28.5,23.5 L 19.5,23.5 A 2.5,2.5 0 0 1 17,21 L 17,15 A 2.5,2.5 0 0 1 19.5,12.5 Z").toNodes(), fill = SolidColor(Color.Black.copy(alpha = 0.16f)), stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 13.2,10.2 A 1,1 0 1 0 15.2,10.2 A 1,1 0 1 0 13.2,10.2 Z").toNodes(), fill = SolidColor(Color.Black.copy(alpha = 1f)))
            addPath(pathData = PathParser().parsePathString("M 32.8,10.2 A 1,1 0 1 0 34.8,10.2 A 1,1 0 1 0 32.8,10.2 Z").toNodes(), fill = SolidColor(Color.Black.copy(alpha = 1f)))
            addPath(pathData = PathParser().parsePathString("M 13.2,25.8 A 1,1 0 1 0 15.2,25.8 A 1,1 0 1 0 13.2,25.8 Z").toNodes(), fill = SolidColor(Color.Black.copy(alpha = 1f)))
            addPath(pathData = PathParser().parsePathString("M 32.8,25.8 A 1,1 0 1 0 34.8,25.8 A 1,1 0 1 0 32.8,25.8 Z").toNodes(), fill = SolidColor(Color.Black.copy(alpha = 1f)))
            addPath(pathData = PathParser().parsePathString("M6 33.5 H42").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M16 36.5 V41.5 M14 39.5 L16 41.5 L18 39.5").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M24 36.5 V41.5 M22 39.5 L24 41.5 L26 39.5").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M32 36.5 V41.5 M30 39.5 L32 41.5 L34 39.5").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()

    val Vaginal: ImageVector =
        ImageVector.Builder(name = "ri", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 48f, viewportHeight = 48f).apply {
            addPath(pathData = PathParser().parsePathString("M17.5 10 C22.5 14 25 20 25 26 C25 32.5 21.8 36.5 17.5 36.5 C13.2 36.5 10 32.5 10 26 C10 20 12.5 14 17.5 10 Z").toNodes(), fill = SolidColor(Color.Black.copy(alpha = 0.14f)), stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M14.2 26 C14.2 22 15.5 18.5 17.2 16").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 29,19.5 A 5.5,5.5 0 1 0 40,19.5 A 5.5,5.5 0 1 0 29,19.5 Z").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M34.5 25 V36.5 M31 31.5 H38").toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()
}
