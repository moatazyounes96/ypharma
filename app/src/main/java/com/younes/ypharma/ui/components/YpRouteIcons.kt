package com.younes.ypharma.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Moa's route-of-administration icon set (sent as route-icons.zip, msg 43920503).
 * Line icons on a 104x105 grid (source viewBox 0 -1 104 104), stroke 2.8, round caps/joins.
 * Black stroke/fill so the standard Icon tint applies. Group transforms are baked into the paths.
 */
object YpRouteIcons {

    val Buccal: ImageVector =
        ImageVector.Builder(name = "ri", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 104f, viewportHeight = 105f).apply {
            addPath(pathData = PathParser().parsePathString("M 22.0,63.0 C 10.0,56.0 7.5,39.0 14.0,25.5 C 21.0,11.5 40.0,6.0 54.0,12.5 C 60.5,15.5 64.5,21.5 64.5,29.0 C 64.5,30.5 63.7,31.2 62.5,30.7 C 58.5,28.9 54.5,27.7 51.0,24.5 C 50.0,29.0 46.5,31.5 42.0,32.5 C 41.5,37.0 40.5,41.0 38.5,44.5 C 36.5,41.5 32.0,41.3 30.0,44.0 C 27.8,47.0 29.0,52.0 32.5,53.5 C 30.5,54.1 29.0,55.3 28.0,57.0 C 27.0,63.0 23.5,64.0 22.0,63.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 38.0,44.5 C 40.0,46.4 41.0,49.2 40.2,52.0 C 40.5,54.5 40.0,57.1 37.0,57.5 C 35.8,57.6 34.6,57.5 33.5,57.0 M 36.5,47.5 C 34.0,46.0 32.0,48.0 32.7,50.5 C 33.1,52.1 34.7,52.5 35.0,54.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 63.8,29.5 C 64.2,31.0 64.5,32.5 64.5,34.0 C 63.7,36.0 63.7,37.5 64.1,39.0 C 64.89999999999999,42.5 69.6,47.5 71.5,51.0 C 72.4,52.8 71.1,54.0 69.1,54.3 L 66.5,54.8 C 66.7,56.3 67.3,57.199999999999996 67.2,58.099999999999994").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 63.0,66.5 C 65.0,67.2 66.0,67.9 65.7,69.2 C 65.5,70.2 64.8,70.7 64.9,71.7 C 65.7,77.3 62.900000000000006,80.8 57.900000000000006,80.8 C 54.900000000000006,80.8 52.400000000000006,80.3 50.400000000000006,79.6 C 49.60000000000001,82.1 49.60000000000001,84.8 50.60000000000001,87.8 M 30.0,67.0 C 35.0,74.0 42.0,77.5 51.0,77.8 M 25.5,65.0 C 28.0,70.5 27.5,76.0 26.0,81.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 4.0,95.0 C 5.0,87.0 12.0,83.0 26.0,81.0 C 31.0,86.5 37.0,89.0 43.0,89.0 C 46.0,89.0 49.0,88.3 51.0,87.0 C 58.0,88.5 62.5,91.0 64.0,95.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 50.5,33.5 C 53.5,31.2 57.3,30.9 60.5,32.7 M 52.0,39.5 C 54.2,37.2 57.0,36.8 59.6,38.3 M 63.0,50.5 C 63.8,48.5 66.0,48.1 67.5,49.5").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 55.099999999999994,40.5 A 1.7,1.7 0.0 1,0 58.49999999999999,40.5 A 1.7,1.7 0.0 1,0 55.099999999999994,40.5").toNodes(), fill = SolidColor(Color.Black))
            addPath(pathData = PathParser().parsePathString("M 44.5,59.0 A 5.5,5.5 0.0 1,0 55.5,59.0 A 5.5,5.5 0.0 1,0 44.5,59.0").toNodes(), fill = SolidColor(Color.Black))
            addPath(pathData = PathParser().parsePathString("M 96.0,59.0 L 76.0,59.0 M 82.0,53.0 L 76.0,59.0 L 82.0,65.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()

    val Id: ImageVector =
        ImageVector.Builder(name = "ri", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 104f, viewportHeight = 105f).apply {
            addPath(pathData = PathParser().parsePathString("M 4.0,67.0 L 96.0,67.0 M 4.0,83.0 C 20.0,79.0 34.0,87.0 50.0,83.0 C 66.0,79.0 80.0,79.0 96.0,83.0 M 4.0,97.0 L 96.0,97.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 30.0,67.0 C 32.0,58.0 48.0,58.0 50.0,67.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 41.0,65.0 L 53.61384444158796,61.85501535720432 M 52.76711780698912,58.458980315238335 L 57.618596438369096,57.249370837239994 L 59.31204970756677,64.04144092117197 L 54.460571076186795,65.25105039917031 L 52.76711780698912,58.458980315238335 M 56.77186980377026,53.853335795274006 L 83.94015013949817,47.07952271848331 L 87.32705667789351,60.66366288634726 L 60.15877634216561,67.43747596313796 L 56.77186980377026,53.853335795274006 M 82.97246255709949,43.19833981337932 L 88.29474426029219,64.54484579145125 M 85.63360340869585,53.871592802415286 L 95.3365606714558,51.45237384641861 M 93.64310740225812,44.660303762486635 L 97.03001394065348,58.244443930350585 M 64.53423561397824,51.917960630476664 L 65.74384509197657,56.76943926185665 M 71.32630569791021,50.22450736127899 L 72.53591517590854,55.07598599265897 M 78.11837578184219,48.53105409208132 L 79.32798525984052,53.382532723461296").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()

    val Im: ImageVector =
        ImageVector.Builder(name = "ri", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 104f, viewportHeight = 105f).apply {
            addPath(pathData = PathParser().parsePathString("M 30.0,7.0 C 30.0,19.0 26.0,25.0 18.0,29.0 C 8.0,34.0 6.0,43.0 6.0,55.0 L 6.0,99.0 M 30.0,99.0 L 30.0,63.0 C 38.0,71.0 50.0,71.0 56.0,63.0 C 62.0,54.0 61.0,39.0 52.0,31.0 C 46.0,26.0 40.0,21.0 40.0,7.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 18.0,45.0 C 22.0,38.0 29.0,36.0 36.0,39.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 39.0,49.0 L 52.0,49.0 M 52.0,45.5 L 57.0,45.5 L 57.0,52.5 L 52.0,52.5 L 52.0,45.5 M 57.0,42.0 L 85.0,42.0 L 85.0,56.0 L 57.0,56.0 L 57.0,42.0 M 85.0,38.0 L 85.0,60.0 M 85.0,49.0 L 95.0,49.0 M 95.0,42.0 L 95.0,56.0 M 65.0,42.0 L 65.0,47.0 M 72.0,42.0 L 72.0,47.0 M 79.0,42.0 L 79.0,47.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()

    val Inhalation: ImageVector =
        ImageVector.Builder(name = "ri", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 104f, viewportHeight = 105f).apply {
            addPath(pathData = PathParser().parsePathString("M 22.0,63.0 C 10.0,56.0 7.5,39.0 14.0,25.5 C 21.0,11.5 40.0,6.0 54.0,12.5 C 60.5,15.5 64.5,21.5 64.5,29.0 C 64.5,30.5 63.7,31.2 62.5,30.7 C 58.5,28.9 54.5,27.7 51.0,24.5 C 50.0,29.0 46.5,31.5 42.0,32.5 C 41.5,37.0 40.5,41.0 38.5,44.5 C 36.5,41.5 32.0,41.3 30.0,44.0 C 27.8,47.0 29.0,52.0 32.5,53.5 C 30.5,54.1 29.0,55.3 28.0,57.0 C 27.0,63.0 23.5,64.0 22.0,63.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 38.0,44.5 C 40.0,46.4 41.0,49.2 40.2,52.0 C 40.5,54.5 40.0,57.1 37.0,57.5 C 35.8,57.6 34.6,57.5 33.5,57.0 M 36.5,47.5 C 34.0,46.0 32.0,48.0 32.7,50.5 C 33.1,52.1 34.7,52.5 35.0,54.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 63.8,29.5 C 64.2,31.0 64.5,32.5 64.5,34.0 C 63.7,36.0 63.7,37.5 64.1,39.0 C 64.89999999999999,42.5 69.6,47.5 71.5,51.0 C 72.4,52.8 71.1,54.0 69.1,54.3 L 66.5,54.8 C 66.7,56.3 67.3,57.199999999999996 67.2,58.099999999999994").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 63.0,66.5 C 65.0,67.2 66.0,67.9 65.7,69.2 C 65.5,70.2 64.8,70.7 64.9,71.7 C 65.7,77.3 62.900000000000006,80.8 57.900000000000006,80.8 C 54.900000000000006,80.8 52.400000000000006,80.3 50.400000000000006,79.6 C 49.60000000000001,82.1 49.60000000000001,84.8 50.60000000000001,87.8 M 30.0,67.0 C 35.0,74.0 42.0,77.5 51.0,77.8 M 25.5,65.0 C 28.0,70.5 27.5,76.0 26.0,81.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 4.0,95.0 C 5.0,87.0 12.0,83.0 26.0,81.0 C 31.0,86.5 37.0,89.0 43.0,89.0 C 46.0,89.0 49.0,88.3 51.0,87.0 C 58.0,88.5 62.5,91.0 64.0,95.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 50.5,33.5 C 53.5,31.2 57.3,30.9 60.5,32.7 M 52.0,39.5 C 54.2,37.2 57.0,36.8 59.6,38.3 M 63.0,50.5 C 63.8,48.5 66.0,48.1 67.5,49.5").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 55.099999999999994,40.5 A 1.7,1.7 0.0 1,0 58.49999999999999,40.5 A 1.7,1.7 0.0 1,0 55.099999999999994,40.5").toNodes(), fill = SolidColor(Color.Black))
            addPath(pathData = PathParser().parsePathString("M 66.0,57.0 L 80.0,57.0 L 80.0,39.0 L 94.0,39.0 L 94.0,71.0 A 4.0,4.0 0.0 0,1 90.0,75.0 L 80.0,75.0 A 4.0,4.0 0.0 0,1 76.0,71.0 L 76.0,67.0 L 66.5,67.0 M 82.0,39.0 L 82.0,31.0 L 92.0,31.0 L 92.0,39.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 94.0,47.0 C 99.0,48.0 101.0,51.0 101.0,55.0 C 101.0,59.0 98.0,61.0 94.0,61.0 M 94.0,63.0 C 99.0,64.0 100.0,67.0 99.0,70.0 C 98.0,73.0 96.0,74.0 93.0,73.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()

    val Iv: ImageVector =
        ImageVector.Builder(name = "ri", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 104f, viewportHeight = 105f).apply {
            addPath(pathData = PathParser().parsePathString("M 4.0,47.0 C 24.0,47.0 38.0,53.0 54.0,56.0 C 64.0,58.0 72.0,56.0 80.0,57.0 C 88.0,57.0 95.0,60.0 98.0,64.0 C 99.0,67.0 96.0,68.0 93.0,67.0 L 84.0,64.0 L 90.0,72.0 C 92.0,75.0 89.0,78.0 86.0,76.0 L 77.0,68.0 C 69.0,74.0 59.0,77.0 47.0,77.0 C 29.0,77.0 17.0,83.0 0.0,86.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 10.0,67.0 C 22.0,67.0 26.0,63.0 36.0,63.0 C 46.0,63.0 52.0,66.0 62.0,63.0 M 36.0,63.0 C 40.0,59.0 44.0,57.0 50.0,57.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 42.0,61.0 L 52.24413979688738,52.99640082076644 M 50.08932463324758,50.238363183142916 L 54.02937840128119,47.16005580651462 L 58.3390087285608,52.67613108176168 L 54.39895496052719,55.75443845838997 L 50.08932463324758,50.238363183142916 M 51.87456323764138,44.4020181688911 L 73.9388643386296,27.163496859772664 L 82.55812499318881,38.19564741026677 L 60.4938238922006,55.434168719385205 L 51.87456323764138,44.4020181688911 M 71.47621843732696,24.011453845345777 L 85.02077089449145,41.34769042469366 M 78.2484946659092,32.67957213501972 L 86.12860220197643,26.522957381763135 M 81.81897187469681,21.00688210651608 L 90.43823252925603,32.03903265701019 M 58.17864926649516,39.47672636628583 L 61.25695664312345,43.41678013431944 M 63.69472454174222,35.167096039006225 L 66.7730319183705,39.10714980703983 M 69.21079981698927,30.857465711726615 L 72.28910719361755,34.797519479760226").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()

    val Nasal: ImageVector =
        ImageVector.Builder(name = "ri", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 104f, viewportHeight = 105f).apply {
            addPath(pathData = PathParser().parsePathString("M 22.0,63.0 C 10.0,56.0 7.5,39.0 14.0,25.5 C 21.0,11.5 40.0,6.0 54.0,12.5 C 60.5,15.5 64.5,21.5 64.5,29.0 C 64.5,30.5 63.7,31.2 62.5,30.7 C 58.5,28.9 54.5,27.7 51.0,24.5 C 50.0,29.0 46.5,31.5 42.0,32.5 C 41.5,37.0 40.5,41.0 38.5,44.5 C 36.5,41.5 32.0,41.3 30.0,44.0 C 27.8,47.0 29.0,52.0 32.5,53.5 C 30.5,54.1 29.0,55.3 28.0,57.0 C 27.0,63.0 23.5,64.0 22.0,63.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 38.0,44.5 C 40.0,46.4 41.0,49.2 40.2,52.0 C 40.5,54.5 40.0,57.1 37.0,57.5 C 35.8,57.6 34.6,57.5 33.5,57.0 M 36.5,47.5 C 34.0,46.0 32.0,48.0 32.7,50.5 C 33.1,52.1 34.7,52.5 35.0,54.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 63.8,29.5 C 64.2,31.0 64.5,32.5 64.5,34.0 C 63.7,36.0 63.7,37.5 64.1,39.0 C 64.89999999999999,42.5 69.6,47.5 71.5,51.0 C 72.4,52.8 71.1,54.0 69.1,54.3 L 66.5,54.8 C 66.7,56.3 67.3,57.199999999999996 67.2,58.099999999999994").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 63.0,66.5 C 65.0,67.2 66.0,67.9 65.7,69.2 C 65.5,70.2 64.8,70.7 64.9,71.7 C 65.7,77.3 62.900000000000006,80.8 57.900000000000006,80.8 C 54.900000000000006,80.8 52.400000000000006,80.3 50.400000000000006,79.6 C 49.60000000000001,82.1 49.60000000000001,84.8 50.60000000000001,87.8 M 30.0,67.0 C 35.0,74.0 42.0,77.5 51.0,77.8 M 25.5,65.0 C 28.0,70.5 27.5,76.0 26.0,81.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 4.0,95.0 C 5.0,87.0 12.0,83.0 26.0,81.0 C 31.0,86.5 37.0,89.0 43.0,89.0 C 46.0,89.0 49.0,88.3 51.0,87.0 C 58.0,88.5 62.5,91.0 64.0,95.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 50.5,33.5 C 53.5,31.2 57.3,30.9 60.5,32.7 M 52.0,39.5 C 54.2,37.2 57.0,36.8 59.6,38.3 M 63.0,50.5 C 63.8,48.5 66.0,48.1 67.5,49.5").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 55.099999999999994,40.5 A 1.7,1.7 0.0 1,0 58.49999999999999,40.5 A 1.7,1.7 0.0 1,0 55.099999999999994,40.5").toNodes(), fill = SolidColor(Color.Black))
            addPath(pathData = PathParser().parsePathString("M 66.0,51.5 L 74.0,59.5 M 70.5,50.0 L 78.5,58.0 M 72.0,66.0 L 85.0,53.0 L 90.0,58.0 C 92.0,60.0 92.0,62.0 90.0,64.0 L 78.0,78.0 C 76.0,80.0 74.0,80.0 72.0,78.0 L 69.0,75.0 C 67.5,72.0 68.5,69.0 72.0,66.0 M 79.0,81.0 L 74.0,89.0 M 92.0,69.0 L 100.0,65.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 61.8,46.0 A 1.2000000000000028,1.2000000000000028 0.0 1,0 64.2,46.0 A 1.2,1.2 0.0 1,0 61.800000000000004,46.0 L 61.8,46.0").toNodes(), fill = SolidColor(Color.Black))
            addPath(pathData = PathParser().parsePathString("M 67.8,44.0 A 1.2000000000000028,1.2000000000000028 0.0 1,0 70.2,44.0 A 1.2000000000000028,1.2000000000000028 0.0 1,0 67.8,44.0").toNodes(), fill = SolidColor(Color.Black))
            }.build()

    val Ophthalmic: ImageVector =
        ImageVector.Builder(name = "ri", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 104f, viewportHeight = 105f).apply {
            addPath(pathData = PathParser().parsePathString("M 8.0,74.0 C 20.0,56.0 35.0,48.0 52.0,48.0 C 69.0,48.0 84.0,56.0 96.0,74.0 C 84.0,90.0 69.0,98.0 52.0,98.0 C 35.0,98.0 20.0,90.0 8.0,74.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 38.0,73.0 A 14.0,14.0 0.0 1,0 66.0,73.0 A 14.0,14.0 0.0 1,0 38.0,73.0").toNodes(), fill = SolidColor(Color.Black))
            addPath(pathData = PathParser().parsePathString("M 46.5,73.0 A 5.5,5.5 0.0 1,0 57.5,73.0 A 5.5,5.5 0.0 1,0 46.5,73.0").toNodes(), fill = SolidColor(Color.Black))
            addPath(pathData = PathParser().parsePathString("M 16.0,50.0 C 36.0,34.0 66.0,32.0 88.0,47.0 M 18.0,66.0 L 12.0,60.0 M 86.0,66.0 L 92.0,60.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 66.42397849278656,33.76867704934868 L 69.57602150721344,36.23132295065132 L 77.48100704596453,30.986210594167794 L 85.48460622519809,20.74207079728041 L 77.60449868913088,14.585456044023825 L 69.60089950989732,24.82959584091121 L 66.42397849278656,33.76867704934868 M 75.24046642831071,12.738471618046852 L 87.84863848601826,22.589055223257382 L 91.54260733797221,17.86099070161705 L 78.93443528026467,8.01040709640652 L 75.24046642831071,12.738471618046852 M 81.29846754108482,9.857391522383494 L 84.99243639303877,5.129327000743164 A 5.0,5.0 38.0 0,1 92.872543929106,11.285941753999747 L 89.17857507715205,16.014006275640078").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 56.0,43.0 C 59.0,47.0 61.0,49.5 61.0,52.0 A 5.0,5.0 0.0 0,1 51.0,52.0 C 51.0,49.5 53.0,47.0 56.0,43.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()

    val Oral: ImageVector =
        ImageVector.Builder(name = "ri", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 104f, viewportHeight = 105f).apply {
            addPath(pathData = PathParser().parsePathString("M 22.0,63.0 C 10.0,56.0 7.5,39.0 14.0,25.5 C 21.0,11.5 40.0,6.0 54.0,12.5 C 60.5,15.5 64.5,21.5 64.5,29.0 C 64.5,30.5 63.7,31.2 62.5,30.7 C 58.5,28.9 54.5,27.7 51.0,24.5 C 50.0,29.0 46.5,31.5 42.0,32.5 C 41.5,37.0 40.5,41.0 38.5,44.5 C 36.5,41.5 32.0,41.3 30.0,44.0 C 27.8,47.0 29.0,52.0 32.5,53.5 C 30.5,54.1 29.0,55.3 28.0,57.0 C 27.0,63.0 23.5,64.0 22.0,63.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 38.0,44.5 C 40.0,46.4 41.0,49.2 40.2,52.0 C 40.5,54.5 40.0,57.1 37.0,57.5 C 35.8,57.6 34.6,57.5 33.5,57.0 M 36.5,47.5 C 34.0,46.0 32.0,48.0 32.7,50.5 C 33.1,52.1 34.7,52.5 35.0,54.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 63.8,29.5 C 64.2,31.0 64.5,32.5 64.5,34.0 C 63.7,36.0 63.7,37.5 64.1,39.0 C 64.89999999999999,42.5 69.6,47.5 71.5,51.0 C 72.4,52.8 71.1,54.0 69.1,54.3 L 66.5,54.8 C 66.7,56.3 67.3,57.199999999999996 67.2,58.099999999999994").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 63.0,66.5 C 65.0,67.2 66.0,67.9 65.7,69.2 C 65.5,70.2 64.8,70.7 64.9,71.7 C 65.7,77.3 62.900000000000006,80.8 57.900000000000006,80.8 C 54.900000000000006,80.8 52.400000000000006,80.3 50.400000000000006,79.6 C 49.60000000000001,82.1 49.60000000000001,84.8 50.60000000000001,87.8 M 30.0,67.0 C 35.0,74.0 42.0,77.5 51.0,77.8 M 25.5,65.0 C 28.0,70.5 27.5,76.0 26.0,81.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 4.0,95.0 C 5.0,87.0 12.0,83.0 26.0,81.0 C 31.0,86.5 37.0,89.0 43.0,89.0 C 46.0,89.0 49.0,88.3 51.0,87.0 C 58.0,88.5 62.5,91.0 64.0,95.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 50.5,33.5 C 53.5,31.2 57.3,30.9 60.5,32.7 M 52.0,39.5 C 54.2,37.2 57.0,36.8 59.6,38.3 M 63.0,50.5 C 63.8,48.5 66.0,48.1 67.5,49.5").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 55.099999999999994,40.5 A 1.7,1.7 0.0 1,0 58.49999999999999,40.5 A 1.7,1.7 0.0 1,0 55.099999999999994,40.5").toNodes(), fill = SolidColor(Color.Black))
            addPath(pathData = PathParser().parsePathString("M 79.0,56.2 L 66.2,58.0 A 4.7,4.7 0.0 0,0 67.5,67.3 L 78.0,65.8 M 72.5,57.3 L 73.8,66.3").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 80.0,56.5 C 80.3,53.9 82.5,52.2 85.5,52.0 C 91.5,51.6 97.5,55.5 99.0,62.0 C 100.0,66.5 99.5,71.0 98.0,75.0 L 97.0,85.0 M 84.0,85.0 L 83.0,78.0 C 79.0,76.5 75.5,73.5 74.0,69.5 C 73.2,67.5 74.2,65.7 75.9,65.3 C 77.5,64.9 78.9,65.8 79.9,67.39999999999999 C 81.30000000000001,69.69999999999999 83.5,70.8 85.80000000000001,70.3 C 88.50000000000001,69.6 89.70000000000002,67.1 88.9,64.3 C 88.0,61.3 85.0,59.699999999999996 81.5,60.5 C 80.4,60.7 79.9,59.3 80.0,56.5").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 82.0,85.0 L 99.0,85.0 L 100.5,95.0 L 81.5,95.0 L 82.0,85.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()

    val Otic: ImageVector =
        ImageVector.Builder(name = "ri", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 104f, viewportHeight = 105f).apply {
            addPath(pathData = PathParser().parsePathString("M 15.0,52.0 C 15.0,34.0 27.0,22.0 43.0,22.0 C 58.0,22.0 68.0,33.0 68.0,47.0 C 68.0,65.0 53.0,67.0 51.0,81.0 C 49.0,94.0 40.0,100.0 30.0,98.0 C 24.0,97.0 20.0,93.0 19.0,88.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 27.0,53.0 C 27.0,43.0 34.0,36.0 43.0,36.0 C 52.0,36.0 57.0,42.0 57.0,49.0 C 57.0,59.0 45.0,59.0 45.0,70.0 C 45.0,76.0 41.0,79.0 36.0,77.0 M 31.0,55.0 C 37.0,52.0 42.0,56.0 40.0,62.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 73.46791111376204,34.71442478062692 L 76.53208888623796,37.28557521937308 L 84.61531070277374,32.31953806036189 L 92.97154962869875,22.360960299815183 L 85.31110519750897,15.93308420294979 L 76.95486627158397,25.891661963496503 L 73.46791111376204,34.71442478062692 M 83.01297186815204,14.00472137389017 L 95.26968295805568,24.2893231288748 L 99.12640861617493,19.69305647016093 L 86.86969752627127,9.408454715176301 L 83.01297186815204,14.00472137389017 M 89.16783085562821,11.33681754423592 L 93.02455651374744,6.740550885522051 A 5.0,5.0 40.0 0,1 100.68500094493723,13.168426982387441 L 96.82827528681798,17.76469364110131").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 65.0,44.0 C 68.0,48.0 70.0,50.5 70.0,53.0 A 5.0,5.0 0.0 0,1 60.0,53.0 C 60.0,50.5 62.0,48.0 65.0,44.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()

    val Rectal: ImageVector =
        ImageVector.Builder(name = "ri", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 104f, viewportHeight = 105f).apply {
            addPath(pathData = PathParser().parsePathString("M 8.0,61.0 C 16.0,49.0 24.0,47.0 34.0,47.0 L 48.0,47.0 L 48.0,75.0 L 34.0,75.0 C 24.0,75.0 16.0,73.0 8.0,61.0 M 39.0,47.0 L 39.0,75.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 96.0,53.0 C 86.0,47.0 74.0,47.0 66.0,53.0 L 54.0,57.0 C 48.0,58.0 48.0,66.0 54.0,66.0 L 66.0,65.0 M 96.0,83.0 C 88.0,83.0 82.0,88.0 74.0,87.0 C 66.0,87.0 60.0,83.0 56.0,78.0 C 53.0,74.0 57.0,70.0 61.0,72.0 L 70.0,77.0 C 75.0,79.0 80.0,77.0 80.0,73.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()

    val Sc: ImageVector =
        ImageVector.Builder(name = "ri", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 104f, viewportHeight = 105f).apply {
            addPath(pathData = PathParser().parsePathString("M 4.0,83.0 L 22.0,83.0 C 32.0,83.0 34.0,57.0 50.0,57.0 C 66.0,57.0 68.0,83.0 78.0,83.0 L 100.0,83.0 M 4.0,97.0 L 100.0,97.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 20.0,45.0 C 26.0,47.0 32.0,53.0 34.0,63.0 C 35.0,67.0 31.0,69.0 28.0,66.0 L 19.0,54.0 M 20.0,31.0 C 30.0,34.0 38.0,43.0 41.0,55.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 52.0,65.0 L 61.19238815542512,55.80761184457488 M 58.7175144212722,53.33273811042197 L 62.25304832720494,49.79720420448923 L 67.20279579551077,54.74695167279506 L 63.667261889578036,58.2824855787278 L 58.7175144212722,53.33273811042197 M 59.77817459305202,47.32233047033631 L 79.57716446627535,27.523340597112984 L 89.47665940288702,37.42283553372465 L 69.67766952966369,57.22182540694798 L 59.77817459305202,47.32233047033631 M 76.74873734152916,24.694913472366792 L 92.30508652763321,40.251262658470836 M 84.5269119345812,32.473088065418814 L 91.59797974644667,25.402020253553346 M 86.64823227814082,20.45227278524751 L 96.5477272147525,30.351767721859176 M 65.4350288425444,41.665476220843935 L 68.97056274847714,45.201010126776666 M 70.38477631085024,36.7157287525381 L 73.92031021678298,40.251262658470836 M 75.33452377915607,31.765981284232268 L 78.87005768508881,35.301515190165006").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()

    val Sublingual: ImageVector =
        ImageVector.Builder(name = "ri", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 104f, viewportHeight = 105f).apply {
            addPath(pathData = PathParser().parsePathString("M 10.0,47.0 C 24.0,21.0 38.0,23.0 52.0,29.0 C 66.0,23.0 80.0,21.0 94.0,47.0 C 86.0,81.0 70.0,93.0 52.0,93.0 C 34.0,93.0 18.0,81.0 10.0,47.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 18.0,48.0 C 30.0,39.0 40.0,40.0 52.0,43.0 C 64.0,40.0 74.0,39.0 86.0,48.0 M 24.0,52.0 C 27.0,74.0 38.0,83.0 52.0,83.0 C 66.0,83.0 77.0,74.0 80.0,52.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 31.0,50.0 C 32.0,64.0 40.0,72.0 52.0,72.0 C 64.0,72.0 72.0,64.0 73.0,50.0 M 52.0,51.0 L 52.0,64.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 52.0,7.0 L 52.0,20.0 M 46.0,15.0 L 52.0,21.0 L 58.0,15.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()

    val Topical: ImageVector =
        ImageVector.Builder(name = "ri", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 104f, viewportHeight = 105f).apply {
            addPath(pathData = PathParser().parsePathString("M 4.0,63.0 C 18.0,61.0 26.0,53.0 38.0,52.0 L 78.0,54.0 C 85.0,54.0 85.0,63.0 78.0,64.0 L 58.0,64.0 L 88.0,64.0 C 95.0,65.0 95.0,74.0 88.0,74.0 L 60.0,74.0 L 82.0,74.0 C 89.0,75.0 89.0,84.0 82.0,84.0 L 58.0,84.0 L 72.0,84.0 C 78.0,85.0 78.0,93.0 71.0,93.0 C 53.0,93.0 41.0,95.0 31.0,90.0 C 21.0,86.0 15.0,88.0 4.0,89.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 92.0,15.0 L 72.0,31.0 C 69.0,33.0 65.0,32.0 64.0,29.0 C 62.0,25.0 65.0,22.0 69.0,22.0 C 71.0,22.0 74.0,20.0 77.0,17.0 L 86.0,8.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 52.0,43.0 C 54.0,36.0 60.0,36.0 62.0,40.0 C 64.0,44.0 69.0,42.0 71.0,45.0 C 73.0,49.0 68.0,52.0 62.0,52.0 C 56.0,52.0 50.0,49.0 52.0,43.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()

    val Transdermal: ImageVector =
        ImageVector.Builder(name = "ri", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 104f, viewportHeight = 105f).apply {
            addPath(pathData = PathParser().parsePathString("M 30.0,7.0 C 30.0,19.0 26.0,25.0 18.0,29.0 C 8.0,34.0 6.0,43.0 6.0,55.0 L 6.0,99.0 M 40.0,99.0 L 40.0,63.0 C 49.0,71.0 61.0,71.0 68.0,63.0 M 40.0,7.0 C 40.0,21.0 48.0,27.0 58.0,31.0 C 70.0,36.0 76.0,49.0 70.0,61.0 L 92.0,95.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            addPath(pathData = PathParser().parsePathString("M 64.0,19.0 L 70.0,12.0 M 74.0,27.0 L 83.0,22.0").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()

    val Vaginal: ImageVector =
        ImageVector.Builder(name = "ri", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 104f, viewportHeight = 105f).apply {
            addPath(pathData = PathParser().parsePathString("M 48.66477165541369,18.19709276960628 L 53.57968392114764,14.7556341515 L 63.904059775466465,29.500370948701853 L 58.98914750973251,32.94182956680813 M 54.72683679384973,16.393938240077983 L 85.85461447683142,-5.401966341261767 L 93.88468458574607,6.066162278784114 L 62.75690690276438,27.862066860123864 M 82.41315585872515,-10.31687860699572 L 97.32614320385234,10.981074544518068 M 89.86964953128874,0.33209796876117714 L 104.6143863284906,-9.992277885557652 M 98.87862196498014,-18.183798328447576 L 110.35015069200105,-1.8007574426677344 M 62.099205192450654,11.231750312918567 L 65.54066381055694,16.146662578652514 M 69.47157359105158,6.069562385759154 L 72.91303220915786,10.9844746514931 M 76.8439419896525,0.9073744585997394 L 80.28540060775879,5.8222867243336855").toNodes(), fill = null, stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }.build()

}