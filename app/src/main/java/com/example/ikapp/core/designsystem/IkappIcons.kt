package com.example.ikapp.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Hafif, sıfır ek bağımlılıklı yuvarlak hatlı ikon seti.
 */
object IkappIcons {

    private fun strokedIcon(
        name: String,
        block: androidx.compose.ui.graphics.vector.ImageVector.Builder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply(block).build()

    val Heart: ImageVector by lazy {
        strokedIcon("Heart") {
            path(
                fill = SolidColor(Color.Black),
                stroke = null
            ) {
                moveTo(12f, 21.1f)
                curveTo(11.6f, 21.1f, 3.2f, 15.8f, 3.2f, 9.2f)
                curveTo(3.2f, 6.1f, 5.6f, 3.8f, 8.4f, 3.8f)
                curveTo(10.1f, 3.8f, 11.4f, 4.7f, 12f, 5.9f)
                curveTo(12.6f, 4.7f, 13.9f, 3.8f, 15.6f, 3.8f)
                curveTo(18.4f, 3.8f, 20.8f, 6.1f, 20.8f, 9.2f)
                curveTo(20.8f, 15.8f, 12.4f, 21.1f, 12f, 21.1f)
                close()
            }
        }
    }

    val HeartOutline: ImageVector by lazy {
        strokedIcon("HeartOutline") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 20.4f)
                curveTo(11.6f, 20.4f, 3.8f, 15.4f, 3.8f, 9.4f)
                curveTo(3.8f, 6.6f, 6f, 4.5f, 8.6f, 4.5f)
                curveTo(10.2f, 4.5f, 11.4f, 5.4f, 12f, 6.6f)
                curveTo(12.6f, 5.4f, 13.8f, 4.5f, 15.4f, 4.5f)
                curveTo(18f, 4.5f, 20.2f, 6.6f, 20.2f, 9.4f)
                curveTo(20.2f, 15.4f, 12.4f, 20.4f, 12f, 20.4f)
                close()
            }
        }
    }

    val Mail: ImageVector by lazy {
        strokedIcon("Mail") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 6f)
                horizontalLineTo(20f)
                arcTo(2f, 2f, 0f, false, true, 22f, 8f)
                verticalLineTo(16f)
                arcTo(2f, 2f, 0f, false, true, 20f, 18f)
                horizontalLineTo(4f)
                arcTo(2f, 2f, 0f, false, true, 2f, 16f)
                verticalLineTo(8f)
                arcTo(2f, 2f, 0f, false, true, 4f, 6f)
                close()
                moveTo(2.5f, 7.5f)
                lineTo(12f, 13f)
                lineTo(21.5f, 7.5f)
            }
        }
    }

    val Key: ImageVector by lazy {
        strokedIcon("Key") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 13f)
                arcTo(4.5f, 4.5f, 0f, true, true, 15f, 4f)
                arcTo(4.5f, 4.5f, 0f, true, true, 15f, 13f)
                moveTo(11.6f, 11.9f)
                lineTo(4f, 19.5f)
                moveTo(6.5f, 17f)
                lineTo(9f, 19.5f)
                moveTo(4.2f, 19.3f)
                lineTo(6.2f, 21.3f)
            }
        }
    }

    val User: ImageVector by lazy {
        strokedIcon("User") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 11.5f)
                arcTo(4f, 4f, 0f, true, true, 12f, 3.5f)
                arcTo(4f, 4f, 0f, true, true, 12f, 11.5f)
                moveTo(4.5f, 20.5f)
                curveTo(4.5f, 16.5f, 7.8f, 14.2f, 12f, 14.2f)
                curveTo(16.2f, 14.2f, 19.5f, 16.5f, 19.5f, 20.5f)
            }
        }
    }

    val Eye: ImageVector by lazy {
        strokedIcon("Eye") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2.5f, 12f)
                curveTo(5.2f, 7f, 8.6f, 5.2f, 12f, 5.2f)
                curveTo(15.4f, 5.2f, 18.8f, 7f, 21.5f, 12f)
                curveTo(18.8f, 17f, 15.4f, 18.8f, 12f, 18.8f)
                curveTo(8.6f, 18.8f, 5.2f, 17f, 2.5f, 12f)
                close()
                moveTo(14.5f, 12f)
                arcTo(2.5f, 2.5f, 0f, true, true, 9.5f, 12f)
                arcTo(2.5f, 2.5f, 0f, true, true, 14.5f, 12f)
            }
        }
    }

    val EyeOff: ImageVector by lazy {
        strokedIcon("EyeOff") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 3f)
                lineTo(21f, 21f)
                moveTo(10.6f, 5.4f)
                curveTo(11.1f, 5.3f, 11.5f, 5.2f, 12f, 5.2f)
                curveTo(15.4f, 5.2f, 18.8f, 7f, 21.5f, 12f)
                curveTo(20.6f, 13.7f, 19.4f, 15.1f, 18.1f, 16.2f)
                moveTo(6.3f, 7.6f)
                curveTo(4.8f, 8.7f, 3.5f, 10.2f, 2.5f, 12f)
                curveTo(5.2f, 17f, 8.6f, 18.8f, 12f, 18.8f)
                curveTo(13.2f, 18.8f, 14.4f, 18.5f, 15.5f, 18f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        strokedIcon("ChevronRight") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 6f)
                lineTo(15f, 12f)
                lineTo(9f, 18f)
            }
        }
    }

    val DoubleChevronRight: ImageVector by lazy {
        strokedIcon("DoubleChevronRight") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.5f, 7f)
                lineTo(10.5f, 12f)
                lineTo(5.5f, 17f)
                moveTo(10.5f, 7f)
                lineTo(15.5f, 12f)
                lineTo(10.5f, 17f)
                moveTo(15.5f, 7f)
                lineTo(20f, 12f)
                lineTo(15.5f, 17f)
            }
        }
    }

    val ArrowBack: ImageVector by lazy {
        strokedIcon("ArrowBack") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19f, 12f)
                horizontalLineTo(5f)
                moveTo(11f, 6f)
                lineTo(5f, 12f)
                lineTo(11f, 18f)
            }
        }
    }

    val Home: ImageVector by lazy {
        strokedIcon("Home") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.5f, 10.5f)
                lineTo(12f, 3.5f)
                lineTo(20.5f, 10.5f)
                verticalLineTo(19.5f)
                arcTo(1.5f, 1.5f, 0f, false, true, 19f, 21f)
                horizontalLineTo(5f)
                arcTo(1.5f, 1.5f, 0f, false, true, 3.5f, 19.5f)
                close()
                moveTo(9.5f, 21f)
                verticalLineTo(14f)
                horizontalLineTo(14.5f)
                verticalLineTo(21f)
            }
        }
    }

    val Calendar: ImageVector by lazy {
        strokedIcon("Calendar") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 6.5f)
                horizontalLineTo(20f)
                arcTo(1.5f, 1.5f, 0f, false, true, 21.5f, 8f)
                verticalLineTo(19.5f)
                arcTo(1.5f, 1.5f, 0f, false, true, 20f, 21f)
                horizontalLineTo(4f)
                arcTo(1.5f, 1.5f, 0f, false, true, 2.5f, 19.5f)
                verticalLineTo(8f)
                arcTo(1.5f, 1.5f, 0f, false, true, 4f, 6.5f)
                close()
                moveTo(8f, 3f)
                verticalLineTo(6.5f)
                moveTo(16f, 3f)
                verticalLineTo(6.5f)
                moveTo(2.5f, 10.5f)
                horizontalLineTo(21.5f)
            }
        }
    }

    val MessageHeart: ImageVector by lazy {
        strokedIcon("MessageHeart") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.5f, 5f)
                horizontalLineTo(19.5f)
                arcTo(2f, 2f, 0f, false, true, 21.5f, 7f)
                verticalLineTo(15.5f)
                arcTo(2f, 2f, 0f, false, true, 19.5f, 17.5f)
                horizontalLineTo(9f)
                lineTo(4f, 21f)
                verticalLineTo(17.5f)
                horizontalLineTo(4.5f)
                arcTo(2f, 2f, 0f, false, true, 2.5f, 15.5f)
                verticalLineTo(7f)
                arcTo(2f, 2f, 0f, false, true, 4.5f, 5f)
                close()
                moveTo(8f, 11.2f)
                horizontalLineTo(16f)
            }
        }
    }

    val Settings: ImageVector by lazy {
        strokedIcon("Settings") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 12f)
                arcTo(3f, 3f, 0f, true, true, 9f, 12f)
                arcTo(3f, 3f, 0f, true, true, 15f, 12f)
                moveTo(19.4f, 15f)
                arcTo(1.7f, 1.7f, 0f, false, false, 19.7f, 16.9f)
                lineTo(19.8f, 17f)
                arcTo(2f, 2f, 0f, true, true, 17f, 19.8f)
                lineTo(16.9f, 19.7f)
                arcTo(1.7f, 1.7f, 0f, false, false, 15f, 19.4f)
                arcTo(1.7f, 1.7f, 0f, false, false, 14f, 20.9f)
                verticalLineTo(21f)
                arcTo(2f, 2f, 0f, true, true, 10f, 21f)
                verticalLineTo(20.9f)
                arcTo(1.7f, 1.7f, 0f, false, false, 9f, 19.4f)
                arcTo(1.7f, 1.7f, 0f, false, false, 7.1f, 19.7f)
                lineTo(7f, 19.8f)
                arcTo(2f, 2f, 0f, true, true, 4.2f, 17f)
                lineTo(4.3f, 16.9f)
                arcTo(1.7f, 1.7f, 0f, false, false, 4.6f, 15f)
                arcTo(1.7f, 1.7f, 0f, false, false, 3.1f, 14f)
                horizontalLineTo(3f)
                arcTo(2f, 2f, 0f, true, true, 3f, 10f)
                horizontalLineTo(3.1f)
                arcTo(1.7f, 1.7f, 0f, false, false, 4.6f, 9f)
                arcTo(1.7f, 1.7f, 0f, false, false, 4.3f, 7.1f)
                lineTo(4.2f, 7f)
                arcTo(2f, 2f, 0f, true, true, 7f, 4.2f)
                lineTo(7.1f, 4.3f)
                arcTo(1.7f, 1.7f, 0f, false, false, 9f, 4.6f)
                arcTo(1.7f, 1.7f, 0f, false, false, 10f, 3.1f)
                verticalLineTo(3f)
                arcTo(2f, 2f, 0f, true, true, 14f, 3f)
                verticalLineTo(3.1f)
                arcTo(1.7f, 1.7f, 0f, false, false, 15f, 4.6f)
                arcTo(1.7f, 1.7f, 0f, false, false, 16.9f, 4.3f)
                lineTo(17f, 4.2f)
                arcTo(2f, 2f, 0f, true, true, 19.8f, 7f)
                lineTo(19.7f, 7.1f)
                arcTo(1.7f, 1.7f, 0f, false, false, 19.4f, 9f)
                arcTo(1.7f, 1.7f, 0f, false, false, 20.9f, 10f)
                horizontalLineTo(21f)
                arcTo(2f, 2f, 0f, true, true, 21f, 14f)
                horizontalLineTo(20.9f)
                arcTo(1.7f, 1.7f, 0f, false, false, 19.4f, 15f)
                close()
            }
        }
    }

    val Lock: ImageVector by lazy {
        strokedIcon("Lock") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.5f, 11f)
                horizontalLineTo(17.5f)
                arcTo(2f, 2f, 0f, false, true, 19.5f, 13f)
                verticalLineTo(19f)
                arcTo(2f, 2f, 0f, false, true, 17.5f, 21f)
                horizontalLineTo(6.5f)
                arcTo(2f, 2f, 0f, false, true, 4.5f, 19f)
                verticalLineTo(13f)
                arcTo(2f, 2f, 0f, false, true, 6.5f, 11f)
                close()
                moveTo(8f, 11f)
                verticalLineTo(7.5f)
                arcTo(4f, 4f, 0f, false, true, 16f, 7.5f)
                verticalLineTo(11f)
                moveTo(12f, 15f)
                verticalLineTo(17f)
            }
        }
    }

    val Unlock: ImageVector by lazy {
        strokedIcon("Unlock") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.5f, 11f)
                horizontalLineTo(17.5f)
                arcTo(2f, 2f, 0f, false, true, 19.5f, 13f)
                verticalLineTo(19f)
                arcTo(2f, 2f, 0f, false, true, 17.5f, 21f)
                horizontalLineTo(6.5f)
                arcTo(2f, 2f, 0f, false, true, 4.5f, 19f)
                verticalLineTo(13f)
                arcTo(2f, 2f, 0f, false, true, 6.5f, 11f)
                close()
                moveTo(8f, 11f)
                verticalLineTo(7.5f)
                arcTo(4f, 4f, 0f, false, true, 15.6f, 6f)
                moveTo(12f, 15f)
                verticalLineTo(17f)
            }
        }
    }

    val Location: ImageVector by lazy {
        strokedIcon("Location") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 21f)
                curveTo(12f, 21f, 19f, 14.8f, 19f, 9.8f)
                arcTo(7f, 7f, 0f, true, false, 5f, 9.8f)
                curveTo(5f, 14.8f, 12f, 21f, 12f, 21f)
                close()
                moveTo(14.5f, 9.8f)
                arcTo(2.5f, 2.5f, 0f, true, true, 9.5f, 9.8f)
                arcTo(2.5f, 2.5f, 0f, true, true, 14.5f, 9.8f)
            }
        }
    }

    val Gift: ImageVector by lazy {
        strokedIcon("Gift") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 11f)
                horizontalLineTo(20f)
                verticalLineTo(20f)
                horizontalLineTo(4f)
                close()
                moveTo(3f, 7.5f)
                horizontalLineTo(21f)
                verticalLineTo(11f)
                horizontalLineTo(3f)
                close()
                moveTo(12f, 7.5f)
                verticalLineTo(20f)
                moveTo(12f, 7.5f)
                curveTo(10f, 7.5f, 7f, 6.2f, 7.5f, 4.4f)
                curveTo(8f, 2.6f, 11f, 4f, 12f, 7.5f)
                moveTo(12f, 7.5f)
                curveTo(14f, 7.5f, 17f, 6.2f, 16.5f, 4.4f)
                curveTo(16f, 2.6f, 13f, 4f, 12f, 7.5f)
            }
        }
    }

    val Camera: ImageVector by lazy {
        strokedIcon("Camera") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 7.5f)
                horizontalLineTo(7.5f)
                lineTo(9.2f, 5f)
                horizontalLineTo(14.8f)
                lineTo(16.5f, 7.5f)
                horizontalLineTo(20f)
                arcTo(1.5f, 1.5f, 0f, false, true, 21.5f, 9f)
                verticalLineTo(18f)
                arcTo(1.5f, 1.5f, 0f, false, true, 20f, 19.5f)
                horizontalLineTo(4f)
                arcTo(1.5f, 1.5f, 0f, false, true, 2.5f, 18f)
                verticalLineTo(9f)
                arcTo(1.5f, 1.5f, 0f, false, true, 4f, 7.5f)
                close()
                moveTo(15.5f, 13.5f)
                arcTo(3.5f, 3.5f, 0f, true, true, 8.5f, 13.5f)
                arcTo(3.5f, 3.5f, 0f, true, true, 15.5f, 13.5f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        strokedIcon("Plus") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 5f)
                verticalLineTo(19f)
                moveTo(5f, 12f)
                horizontalLineTo(19f)
            }
        }
    }

    val Copy: ImageVector by lazy {
        strokedIcon("Copy") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 9f)
                horizontalLineTo(19f)
                arcTo(1.5f, 1.5f, 0f, false, true, 20.5f, 10.5f)
                verticalLineTo(19.5f)
                arcTo(1.5f, 1.5f, 0f, false, true, 19f, 21f)
                horizontalLineTo(9f)
                arcTo(1.5f, 1.5f, 0f, false, true, 7.5f, 19.5f)
                verticalLineTo(10.5f)
                arcTo(1.5f, 1.5f, 0f, false, true, 9f, 9f)
                close()
                moveTo(5.5f, 15f)
                horizontalLineTo(5f)
                arcTo(1.5f, 1.5f, 0f, false, true, 3.5f, 13.5f)
                verticalLineTo(4.5f)
                arcTo(1.5f, 1.5f, 0f, false, true, 5f, 3f)
                horizontalLineTo(14f)
                arcTo(1.5f, 1.5f, 0f, false, true, 15.5f, 4.5f)
                verticalLineTo(5f)
            }
        }
    }

    val Share: ImageVector by lazy {
        strokedIcon("Share") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19.5f, 5.5f)
                arcTo(2.5f, 2.5f, 0f, true, true, 14.5f, 5.5f)
                arcTo(2.5f, 2.5f, 0f, true, true, 19.5f, 5.5f)
                moveTo(9.5f, 12f)
                arcTo(2.5f, 2.5f, 0f, true, true, 4.5f, 12f)
                arcTo(2.5f, 2.5f, 0f, true, true, 9.5f, 12f)
                moveTo(19.5f, 18.5f)
                arcTo(2.5f, 2.5f, 0f, true, true, 14.5f, 18.5f)
                arcTo(2.5f, 2.5f, 0f, true, true, 19.5f, 18.5f)
                moveTo(9.2f, 10.7f)
                lineTo(14.8f, 6.8f)
                moveTo(9.2f, 13.3f)
                lineTo(14.8f, 17.2f)
            }
        }
    }

    val Check: ImageVector by lazy {
        strokedIcon("Check") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 12.5f)
                lineTo(9.8f, 17.3f)
                lineTo(19.2f, 7.5f)
            }
        }
    }

    val Trash: ImageVector by lazy {
        strokedIcon("Trash") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 6.5f)
                horizontalLineTo(20f)
                moveTo(9.5f, 6.5f)
                verticalLineTo(4f)
                horizontalLineTo(14.5f)
                verticalLineTo(6.5f)
                moveTo(6.5f, 6.5f)
                lineTo(7.5f, 20f)
                horizontalLineTo(16.5f)
                lineTo(17.5f, 6.5f)
            }
        }
    }

    val Shield: ImageVector by lazy {
        strokedIcon("Shield") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                lineTo(19.5f, 6f)
                verticalLineTo(11.5f)
                curveTo(19.5f, 16f, 16.2f, 19.6f, 12f, 21f)
                curveTo(7.8f, 19.6f, 4.5f, 16f, 4.5f, 11.5f)
                verticalLineTo(6f)
                close()
                moveTo(9f, 12f)
                lineTo(11f, 14f)
                lineTo(15f, 9.8f)
            }
        }
    }

    val Fingerprint: ImageVector by lazy {
        strokedIcon("Fingerprint") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 11f)
                verticalLineTo(14.5f)
                curveTo(12f, 16.5f, 11f, 18.2f, 9.5f, 19.5f)
                moveTo(8.5f, 11.5f)
                arcTo(3.5f, 3.5f, 0f, false, true, 15.5f, 11.5f)
                verticalLineTo(13.5f)
                curveTo(15.5f, 16.2f, 14.5f, 18.5f, 13f, 20.2f)
                moveTo(5.5f, 10.5f)
                arcTo(6.5f, 6.5f, 0f, false, true, 18.5f, 10.5f)
                verticalLineTo(12.8f)
                moveTo(7.5f, 15.5f)
                curveTo(7.5f, 16.8f, 6.8f, 18f, 6f, 19f)
            }
        }
    }

    val Clock: ImageVector by lazy {
        strokedIcon("Clock") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20.5f, 12f)
                arcTo(8.5f, 8.5f, 0f, true, true, 3.5f, 12f)
                arcTo(8.5f, 8.5f, 0f, true, true, 20.5f, 12f)
                moveTo(12f, 7.2f)
                verticalLineTo(12.2f)
                lineTo(15.5f, 14.2f)
            }
        }
    }

    val Backspace: ImageVector by lazy {
        strokedIcon("Backspace") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20f, 6.5f)
                horizontalLineTo(9.5f)
                lineTo(4f, 12f)
                lineTo(9.5f, 17.5f)
                horizontalLineTo(20f)
                arcTo(1.5f, 1.5f, 0f, false, false, 21.5f, 16f)
                verticalLineTo(8f)
                arcTo(1.5f, 1.5f, 0f, false, false, 20f, 6.5f)
                close()
                moveTo(12.5f, 10f)
                lineTo(16.5f, 14f)
                moveTo(16.5f, 10f)
                lineTo(12.5f, 14f)
            }
        }
    }

    val Star: ImageVector by lazy {
        strokedIcon("Star") {
            path(
                fill = SolidColor(Color.Black)
            ) {
                moveTo(12f, 3.2f)
                lineTo(14.7f, 8.8f)
                lineTo(20.8f, 9.6f)
                lineTo(16.3f, 13.8f)
                lineTo(17.4f, 19.9f)
                lineTo(12f, 16.9f)
                lineTo(6.6f, 19.9f)
                lineTo(7.7f, 13.8f)
                lineTo(3.2f, 9.6f)
                lineTo(9.3f, 8.8f)
                close()
            }
        }
    }

    val LogOut: ImageVector by lazy {
        strokedIcon("LogOut") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14f, 7f)
                verticalLineTo(5f)
                arcTo(1.5f, 1.5f, 0f, false, false, 12.5f, 3.5f)
                horizontalLineTo(5.5f)
                arcTo(1.5f, 1.5f, 0f, false, false, 4f, 5f)
                verticalLineTo(19f)
                arcTo(1.5f, 1.5f, 0f, false, false, 5.5f, 20.5f)
                horizontalLineTo(12.5f)
                arcTo(1.5f, 1.5f, 0f, false, false, 14f, 19f)
                verticalLineTo(17f)
                moveTo(9f, 12f)
                horizontalLineTo(20.5f)
                moveTo(16.5f, 8.2f)
                lineTo(20.5f, 12f)
                lineTo(16.5f, 15.8f)
            }
        }
    }

    val Widget: ImageVector by lazy {
        strokedIcon("Widget") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 4f)
                horizontalLineTo(10.5f)
                verticalLineTo(10.5f)
                horizontalLineTo(4f)
                close()
                moveTo(13.5f, 4f)
                horizontalLineTo(20f)
                verticalLineTo(10.5f)
                horizontalLineTo(13.5f)
                close()
                moveTo(4f, 13.5f)
                horizontalLineTo(20f)
                verticalLineTo(20f)
                horizontalLineTo(4f)
                close()
            }
        }
    }

    val Brush: ImageVector by lazy {
        strokedIcon("Brush") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18.5f, 3.8f)
                lineTo(20.2f, 5.5f)
                lineTo(11f, 14.7f)
                lineTo(9.3f, 13f)
                close()
                moveTo(9.3f, 13f)
                curveTo(6.8f, 13f, 5f, 14.6f, 4.8f, 17f)
                curveTo(4.7f, 18.4f, 4f, 19.6f, 3f, 20.2f)
                curveTo(5.6f, 20.4f, 8.8f, 19.7f, 10.2f, 17.8f)
                curveTo(11f, 16.7f, 11.2f, 15.6f, 11f, 14.7f)
            }
        }
    }

    val Undo: ImageVector by lazy {
        strokedIcon("Undo") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 14f)
                lineTo(4f, 9f)
                lineTo(9f, 4f)
                moveTo(4f, 9f)
                horizontalLineTo(14.5f)
                arcTo(5.5f, 5.5f, 0f, false, true, 14.5f, 20f)
                horizontalLineTo(11f)
            }
        }
    }

    val Eraser: ImageVector by lazy {
        strokedIcon("Eraser") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7f, 20f)
                horizontalLineTo(20f)
                moveTo(5.2f, 14.8f)
                lineTo(13.8f, 6.2f)
                arcTo(2f, 2f, 0f, false, true, 16.6f, 6.2f)
                lineTo(19.3f, 8.9f)
                arcTo(2f, 2f, 0f, false, true, 19.3f, 11.7f)
                lineTo(11f, 20f)
                horizontalLineTo(6.8f)
                lineTo(5.2f, 18.4f)
                arcTo(2.5f, 2.5f, 0f, false, true, 5.2f, 14.8f)
                close()
                moveTo(10.5f, 9.5f)
                lineTo(16f, 15f)
            }
        }
    }

    val Mic: ImageVector by lazy {
        strokedIcon("Mic") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                arcTo(3f, 3f, 0f, false, true, 15f, 6f)
                verticalLineTo(12f)
                arcTo(3f, 3f, 0f, false, true, 9f, 12f)
                verticalLineTo(6f)
                arcTo(3f, 3f, 0f, false, true, 12f, 3f)
                close()
                moveTo(5.5f, 11.5f)
                arcTo(6.5f, 6.5f, 0f, false, false, 18.5f, 11.5f)
                moveTo(12f, 18f)
                verticalLineTo(21f)
                moveTo(8.5f, 21f)
                horizontalLineTo(15.5f)
            }
        }
    }

    val Play: ImageVector by lazy {
        strokedIcon("Play") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(7.5f, 5f)
                lineTo(19f, 12f)
                lineTo(7.5f, 19f)
                close()
            }
        }
    }

    val Pause: ImageVector by lazy {
        strokedIcon("Pause") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6.5f, 5f)
                horizontalLineTo(10f)
                verticalLineTo(19f)
                horizontalLineTo(6.5f)
                close()
                moveTo(14f, 5f)
                horizontalLineTo(17.5f)
                verticalLineTo(19f)
                horizontalLineTo(14f)
                close()
            }
        }
    }

    val Stop: ImageVector by lazy {
        strokedIcon("Stop") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6.5f, 6.5f)
                horizontalLineTo(17.5f)
                verticalLineTo(17.5f)
                horizontalLineTo(6.5f)
                close()
            }
        }
    }

    val Send: ImageVector by lazy {
        strokedIcon("Send") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 3f)
                lineTo(10f, 14f)
                moveTo(21f, 3f)
                lineTo(14.5f, 21f)
                lineTo(10f, 14f)
                lineTo(3f, 9.5f)
                close()
            }
        }
    }

    val Sparkles: ImageVector by lazy {
        strokedIcon("Sparkles") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                lineTo(13.8f, 8.6f)
                lineTo(19.5f, 10.5f)
                lineTo(13.8f, 12.4f)
                lineTo(12f, 18f)
                lineTo(10.2f, 12.4f)
                lineTo(4.5f, 10.5f)
                lineTo(10.2f, 8.6f)
                close()
                moveTo(18.5f, 16f)
                lineTo(19.2f, 18.2f)
                lineTo(21.4f, 19f)
                lineTo(19.2f, 19.8f)
                lineTo(18.5f, 22f)
                lineTo(17.8f, 19.8f)
                lineTo(15.6f, 19f)
                lineTo(17.8f, 18.2f)
                close()
            }
        }
    }

    val Bell: ImageVector by lazy {
        strokedIcon("Bell") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18f, 9f)
                arcTo(6f, 6f, 0f, false, false, 6f, 9f)
                curveTo(6f, 15.5f, 3.5f, 17f, 3.5f, 17f)
                horizontalLineTo(20.5f)
                curveTo(20.5f, 17f, 18f, 15.5f, 18f, 9f)
                close()
                moveTo(10.2f, 20f)
                arcTo(2f, 2f, 0f, false, false, 13.8f, 20f)
            }
        }
    }

    val Gallery: ImageVector by lazy {
        strokedIcon("Gallery") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 5f)
                horizontalLineTo(20f)
                arcTo(1.5f, 1.5f, 0f, false, true, 21.5f, 6.5f)
                verticalLineTo(17.5f)
                arcTo(1.5f, 1.5f, 0f, false, true, 20f, 19f)
                horizontalLineTo(4f)
                arcTo(1.5f, 1.5f, 0f, false, true, 2.5f, 17.5f)
                verticalLineTo(6.5f)
                arcTo(1.5f, 1.5f, 0f, false, true, 4f, 5f)
                close()
                moveTo(8.5f, 10.5f)
                arcTo(1.5f, 1.5f, 0f, true, true, 8.5f, 7.5f)
                arcTo(1.5f, 1.5f, 0f, true, true, 8.5f, 10.5f)
                moveTo(21f, 15.5f)
                lineTo(16.5f, 11f)
                lineTo(7f, 19f)
            }
        }
    }

    val Expand: ImageVector by lazy {
        strokedIcon("Expand") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14f, 4f)
                horizontalLineTo(20f)
                verticalLineTo(10f)
                moveTo(20f, 4f)
                lineTo(13.5f, 10.5f)
                moveTo(10f, 20f)
                horizontalLineTo(4f)
                verticalLineTo(14f)
                moveTo(4f, 20f)
                lineTo(10.5f, 13.5f)
            }
        }
    }

    val Minimize: ImageVector by lazy {
        strokedIcon("Minimize") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14f, 10f)
                horizontalLineTo(20f)
                moveTo(14f, 10f)
                verticalLineTo(4f)
                moveTo(14f, 10f)
                lineTo(20f, 4f)
                moveTo(10f, 14f)
                horizontalLineTo(4f)
                moveTo(10f, 14f)
                verticalLineTo(20f)
                moveTo(10f, 14f)
                lineTo(4f, 20f)
            }
        }
    }

    val Tune: ImageVector by lazy {
        strokedIcon("Tune") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 7f)
                horizontalLineTo(10f)
                moveTo(14f, 7f)
                horizontalLineTo(20f)
                moveTo(12f, 9.2f)
                arcTo(2.2f, 2.2f, 0f, true, true, 12f, 4.8f)
                arcTo(2.2f, 2.2f, 0f, true, true, 12f, 9.2f)

                moveTo(4f, 12f)
                horizontalLineTo(15f)
                moveTo(19f, 12f)
                horizontalLineTo(20f)
                moveTo(17f, 14.2f)
                arcTo(2.2f, 2.2f, 0f, true, true, 17f, 9.8f)
                arcTo(2.2f, 2.2f, 0f, true, true, 17f, 14.2f)

                moveTo(4f, 17f)
                horizontalLineTo(6f)
                moveTo(10f, 17f)
                horizontalLineTo(20f)
                moveTo(8f, 19.2f)
                arcTo(2.2f, 2.2f, 0f, true, true, 8f, 14.8f)
                arcTo(2.2f, 2.2f, 0f, true, true, 8f, 19.2f)
            }
        }
    }

    val ArrowUp: ImageVector by lazy {
        strokedIcon("ArrowUp") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 15f)
                lineTo(12f, 9f)
                lineTo(18f, 15f)
            }
        }
    }

    val ArrowDown: ImageVector by lazy {
        strokedIcon("ArrowDown") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 9f)
                lineTo(12f, 15f)
                lineTo(18f, 9f)
            }
        }
    }

    val ChevronLeft: ImageVector by lazy {
        strokedIcon("ChevronLeft") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 6f)
                lineTo(9f, 12f)
                lineTo(15f, 18f)
            }
        }
    }

    val Search: ImageVector by lazy {
        strokedIcon("Search") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16.5f, 10.5f)
                arcTo(6f, 6f, 0f, true, true, 4.5f, 10.5f)
                arcTo(6f, 6f, 0f, true, true, 16.5f, 10.5f)
                moveTo(15f, 15f)
                lineTo(20f, 20f)
            }
        }
    }

    val Edit: ImageVector by lazy {
        strokedIcon("Edit") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 20f)
                horizontalLineTo(8f)
                lineTo(19f, 9f)
                lineTo(15f, 5f)
                lineTo(4f, 16f)
                close()
                moveTo(13.5f, 6.5f)
                lineTo(17.5f, 10.5f)
            }
        }
    }

    val Repeat: ImageVector by lazy {
        strokedIcon("Repeat") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17f, 3f)
                lineTo(20.5f, 6.5f)
                lineTo(17f, 10f)
                moveTo(3.5f, 11.5f)
                verticalLineTo(9.5f)
                arcTo(3f, 3f, 0f, false, true, 6.5f, 6.5f)
                horizontalLineTo(20.5f)
                moveTo(7f, 21f)
                lineTo(3.5f, 17.5f)
                lineTo(7f, 14f)
                moveTo(20.5f, 12.5f)
                verticalLineTo(14.5f)
                arcTo(3f, 3f, 0f, false, true, 17.5f, 17.5f)
                horizontalLineTo(3.5f)
            }
        }
    }

    val Download: ImageVector by lazy {
        strokedIcon("Download") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 4f)
                verticalLineTo(15f)
                moveTo(7.5f, 10.5f)
                lineTo(12f, 15f)
                lineTo(16.5f, 10.5f)
                moveTo(4.5f, 16.5f)
                verticalLineTo(18.5f)
                arcTo(1.5f, 1.5f, 0f, false, false, 6f, 20f)
                horizontalLineTo(18f)
                arcTo(1.5f, 1.5f, 0f, false, false, 19.5f, 18.5f)
                verticalLineTo(16.5f)
            }
        }
    }

    val WaterDrop: ImageVector by lazy {
        strokedIcon("WaterDrop") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3.2f)
                curveTo(12f, 3.2f, 6f, 10.1f, 6f, 14.3f)
                arcTo(6f, 6f, 0f, false, false, 18f, 14.3f)
                curveTo(18f, 10.1f, 12f, 3.2f, 12f, 3.2f)
                close()
            }
        }
    }
}
