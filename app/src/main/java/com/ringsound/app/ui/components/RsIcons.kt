package com.ringsound.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

private fun strokeIcon(name: String, block: androidx.compose.ui.graphics.vector.ImageVector.Builder.() -> Unit): ImageVector {
    return ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply(block).build()
}

private fun ImageVector.Builder.strokePath(pathBuilder: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit) {
    path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.5f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathBuilder = pathBuilder,
    )
}

private fun ImageVector.Builder.fillPath(pathBuilder: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit) {
    path(fill = SolidColor(Color.Black), pathBuilder = pathBuilder)
}

object RsIcons {
    val Search = strokeIcon("search") {
        strokePath {
            moveTo(11f, 4.5f)
            arcToRelative(6.5f, 6.5f, 0f, true, true, 0f, 13f)
            arcToRelative(6.5f, 6.5f, 0f, true, true, 0f, -13f)
            moveTo(16f, 16f)
            lineTo(20.5f, 20.5f)
        }
    }
    val Home = strokeIcon("home") {
        strokePath {
            moveTo(4.5f, 10.5f)
            lineTo(12f, 4.5f)
            lineTo(19.5f, 10.5f)
            verticalLineTo(19f)
            horizontalLineTo(14.5f)
            verticalLineTo(14f)
            horizontalLineTo(9.5f)
            verticalLineTo(19.5f)
            horizontalLineTo(5f)
            close()
        }
    }
    val HomeFill = strokeIcon("homef") {
        fillPath {
            moveTo(4.5f, 10.5f)
            lineTo(12f, 4.5f)
            lineTo(19.5f, 10.5f)
            verticalLineTo(19f)
            horizontalLineTo(14.5f)
            verticalLineTo(14f)
            horizontalLineTo(9.5f)
            verticalLineTo(19.5f)
            horizontalLineTo(5f)
            close()
        }
    }
    val Library = strokeIcon("lib") {
        strokePath {
            moveTo(4.5f, 5f); verticalLineTo(19f)
            moveTo(8f, 5f); verticalLineTo(19f)
            moveTo(12.2f, 4.5f); horizontalLineTo(18.8f); verticalLineTo(19.5f); horizontalLineTo(12.2f); close()
        }
    }
    val Source = strokeIcon("src") {
        strokePath {
            moveTo(5f, 6f)
            arcToRelative(7f, 2.6f, 0f, true, false, 14f, 0f)
            arcToRelative(7f, 2.6f, 0f, true, false, -14f, 0f)
            moveTo(5f, 6f); verticalLineTo(12f)
            moveTo(19f, 6f); verticalLineTo(12f)
            moveTo(5f, 12f); verticalLineTo(18f)
            moveTo(19f, 12f); verticalLineTo(18f)
        }
    }
    val Play = strokeIcon("play") {
        fillPath {
            moveTo(8f, 5.6f)
            verticalLineTo(18.4f)
            lineTo(18.4f, 12f)
            close()
        }
    }
    val Pause = strokeIcon("pause") {
        fillPath {
            moveTo(7f, 5f); horizontalLineTo(10.2f); verticalLineTo(19f); horizontalLineTo(7f); close()
            moveTo(13.8f, 5f); horizontalLineTo(17f); verticalLineTo(19f); horizontalLineTo(13.8f); close()
        }
    }
    val Next = strokeIcon("next") {
        fillPath {
            moveTo(16.7f, 5.5f); horizontalLineTo(18.5f); verticalLineTo(18.5f); horizontalLineTo(16.7f); close()
            moveTo(5.5f, 6.4f); verticalLineTo(17.6f); lineTo(13.5f, 12f); close()
        }
    }
    val Prev = strokeIcon("prev") {
        fillPath {
            moveTo(5.5f, 5.5f); horizontalLineTo(7.3f); verticalLineTo(18.5f); horizontalLineTo(5.5f); close()
            moveTo(18.5f, 6.4f); verticalLineTo(17.6f); lineTo(10.5f, 12f); close()
        }
    }
    val Back = strokeIcon("back") {
        strokePath {
            moveTo(19f, 12f); horizontalLineTo(5f)
            moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f)
        }
    }
    val Down = strokeIcon("down") {
        strokePath {
            moveTo(6f, 9.5f); lineTo(12f, 15.5f); lineTo(18f, 9.5f)
        }
    }
    val Chevron = strokeIcon("chev") {
        strokePath {
            moveTo(7.5f, 10f); lineTo(12f, 14.5f); lineTo(16.5f, 10f)
        }
    }
    val Right = strokeIcon("right") {
        strokePath {
            moveTo(9.5f, 6f); lineTo(15.5f, 12f); lineTo(9.5f, 18f)
        }
    }
    val More = strokeIcon("more") {
        fillPath {
            moveTo(12f, 4.2f); arcToRelative(1.3f, 1.3f, 0f, true, true, 0f, 2.6f); arcToRelative(1.3f, 1.3f, 0f, true, true, 0f, -2.6f)
            moveTo(12f, 10.7f); arcToRelative(1.3f, 1.3f, 0f, true, true, 0f, 2.6f); arcToRelative(1.3f, 1.3f, 0f, true, true, 0f, -2.6f)
            moveTo(12f, 17.2f); arcToRelative(1.3f, 1.3f, 0f, true, true, 0f, 2.6f); arcToRelative(1.3f, 1.3f, 0f, true, true, 0f, -2.6f)
        }
    }
    val Heart = strokeIcon("heart") {
        strokePath {
            moveTo(12f, 20f)
            curveTo(12f, 20f, 4.8f, 15.6f, 4.8f, 10.3f)
            arcToRelative(4.1f, 4.1f, 0f, false, true, 7.2f, -2.3f)
            arcToRelative(4.1f, 4.1f, 0f, false, true, 7.2f, 2.3f)
            curveTo(19.2f, 15.6f, 12f, 20f, 12f, 20f)
            close()
        }
    }
    val HeartFill = strokeIcon("heartf") {
        fillPath {
            moveTo(12f, 20f)
            curveTo(12f, 20f, 4.8f, 15.6f, 4.8f, 10.3f)
            arcToRelative(4.1f, 4.1f, 0f, false, true, 7.2f, -2.3f)
            arcToRelative(4.1f, 4.1f, 0f, false, true, 7.2f, 2.3f)
            curveTo(19.2f, 15.6f, 12f, 20f, 12f, 20f)
            close()
        }
    }
    val Shuffle = strokeIcon("shuffle") {
        strokePath {
            moveTo(3.5f, 7f); horizontalLineTo(6.5f)
            curveTo(8f, 7f, 9f, 8f, 10f, 9.2f)
            moveTo(14f, 15f); curveTo(15f, 16.2f, 16f, 17f, 17.5f, 17f); horizontalLineTo(20.5f)
            moveTo(3.5f, 17f); horizontalLineTo(6.5f)
            moveTo(17.5f, 7f); horizontalLineTo(20.5f)
            moveTo(18.5f, 4.8f); lineTo(21f, 7f); lineTo(18.5f, 9.2f)
            moveTo(18.5f, 14.8f); lineTo(21f, 17f); lineTo(18.5f, 19.2f)
        }
    }
    val Repeat = strokeIcon("repeat") {
        strokePath {
            moveTo(7f, 7f); horizontalLineTo(17f)
            moveTo(17f, 4.8f); lineTo(19.2f, 7f); lineTo(17f, 9.2f)
            moveTo(17f, 17f); horizontalLineTo(7f)
            moveTo(7f, 19.2f); lineTo(4.8f, 17f); lineTo(7f, 14.8f)
        }
    }
    val Folder = strokeIcon("folder") {
        strokePath {
            moveTo(3.5f, 7f)
            horizontalLineTo(9.3f)
            lineTo(11.3f, 9f)
            horizontalLineTo(20.5f)
            verticalLineTo(17.5f)
            horizontalLineTo(3.5f)
            close()
        }
    }
    val Code = strokeIcon("code") {
        strokePath {
            moveTo(8.5f, 8f); lineTo(4.5f, 12f); lineTo(8.5f, 16f)
            moveTo(15.5f, 8f); lineTo(19.5f, 12f); lineTo(15.5f, 16f)
            moveTo(13.5f, 5.5f); lineTo(10.5f, 18.5f)
        }
    }
    val Cloud = strokeIcon("cloud") {
        strokePath {
            moveTo(7f, 18f)
            arcToRelative(4f, 4f, 0f, false, true, -0.4f, -8f)
            arcToRelative(5.5f, 5.5f, 0f, false, true, 10.7f, 1f)
            arcToRelative(4.5f, 4.5f, 0f, false, true, -0.3f, 7f)
            close()
        }
    }
    val Plus = strokeIcon("plus") {
        strokePath {
            moveTo(12f, 5.5f); verticalLineTo(18.5f)
            moveTo(5.5f, 12f); horizontalLineTo(18.5f)
        }
    }
    val Close = strokeIcon("close") {
        strokePath {
            moveTo(6.5f, 6.5f); lineTo(17.5f, 17.5f)
            moveTo(17.5f, 6.5f); lineTo(6.5f, 17.5f)
        }
    }
    val Link = strokeIcon("link") {
        strokePath {
            moveTo(10f, 14f); lineTo(14f, 10f)
            moveTo(8.2f, 12.2f); lineTo(6.4f, 14f)
            moveTo(15.8f, 11.8f); lineTo(17.6f, 10f)
        }
    }
    val Refresh = strokeIcon("refresh") {
        strokePath {
            moveTo(19.5f, 12f)
            arcToRelative(7.5f, 7.5f, 0f, true, true, -2.2f, -5.3f)
            moveTo(19.5f, 4.5f); verticalLineTo(9f); horizontalLineTo(15f)
        }
    }
    val History = strokeIcon("hist") {
        strokePath {
            moveTo(4.5f, 12f)
            arcToRelative(7.5f, 7.5f, 0f, true, false, 2.2f, -5.3f)
            moveTo(4.5f, 4.5f); verticalLineTo(9f); horizontalLineTo(9f)
            moveTo(12f, 8.2f); verticalLineTo(12.3f); lineTo(14.6f, 13.9f)
        }
    }
    val Queue = strokeIcon("queue") {
        strokePath {
            moveTo(4f, 7f); horizontalLineTo(15f)
            moveTo(4f, 12f); horizontalLineTo(15f)
            moveTo(4f, 17f); horizontalLineTo(11f)
            moveTo(18.5f, 10.5f); verticalLineTo(17.3f)
        }
    }
    val Lyrics = strokeIcon("lyrics") {
        strokePath {
            moveTo(4f, 6.5f); horizontalLineTo(14f)
            moveTo(4f, 12f); horizontalLineTo(20f)
            moveTo(4f, 17.5f); horizontalLineTo(11f)
        }
    }
    val Device = strokeIcon("device") {
        strokePath {
            moveTo(8f, 3.5f); horizontalLineTo(16f); verticalLineTo(20.5f); horizontalLineTo(8f); close()
            moveTo(10.8f, 17.5f); horizontalLineTo(13.2f)
        }
    }
    val Sort = strokeIcon("sort") {
        strokePath {
            moveTo(4.5f, 7f); horizontalLineTo(19.5f)
            moveTo(7f, 12f); horizontalLineTo(17f)
            moveTo(9.5f, 17f); horizontalLineTo(14.5f)
        }
    }
    val Check = strokeIcon("check") {
        strokePath {
            moveTo(5.5f, 12.5f); lineTo(9.5f, 16.5f); lineTo(18.5f, 7.5f)
        }
    }
}
