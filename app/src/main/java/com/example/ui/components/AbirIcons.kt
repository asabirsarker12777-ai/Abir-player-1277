package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

private fun vec(
    name: String,
    autoMirror: Boolean = false,
    block: PathBuilder.() -> Unit
): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
    autoMirror = autoMirror
).apply {
    path(
        fill = SolidColor(Color.Black),
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round
    ) {
        block()
    }
}.build()

private fun vecStroke(
    name: String,
    autoMirror: Boolean = false,
    strokeWidth: Float = 1.9f,
    block: PathBuilder.() -> Unit
): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
    autoMirror = autoMirror
).apply {
    path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = strokeWidth,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round
    ) {
        block()
    }
}.build()

object AbirIcons {
    val ArrowBack by lazy {
        vec("ArrowBack", autoMirror = true) {
            moveTo(19f, 11f); lineTo(7.83f, 11f); lineTo(12.71f, 6.12f)
            curveTo(13.1f, 5.73f, 13.1f, 5.09f, 12.71f, 4.7f)
            curveTo(12.32f, 4.31f, 11.69f, 4.31f, 11.3f, 4.7f)
            lineTo(4.71f, 11.29f); curveTo(4.32f, 11.68f, 4.32f, 12.31f, 4.71f, 12.7f)
            lineTo(11.3f, 19.29f); curveTo(11.69f, 19.68f, 12.32f, 19.68f, 12.71f, 19.29f)
            curveTo(13.1f, 18.9f, 13.1f, 18.27f, 12.71f, 17.88f)
            lineTo(7.83f, 13f); lineTo(19f, 13f)
            curveTo(19.55f, 13f, 20f, 12.55f, 20f, 12f)
            curveTo(20f, 11.45f, 19.55f, 11f, 19f, 11f); close()
        }
    }

    val Home by lazy {
        vec("Home") {
            moveTo(10f, 19f); lineTo(10f, 14f); lineTo(14f, 14f); lineTo(14f, 19f)
            curveTo(14f, 19.55f, 14.45f, 20f, 15f, 20f); lineTo(18f, 20f)
            curveTo(18.55f, 20f, 19f, 19.55f, 19f, 19f); lineTo(19f, 12f)
            lineTo(20.7f, 12f); curveTo(21.16f, 12f, 21.38f, 11.43f, 21.03f, 11.13f)
            lineTo(12.67f, 3.6f); curveTo(12.29f, 3.26f, 11.71f, 3.26f, 11.33f, 3.6f)
            lineTo(2.97f, 11.13f); curveTo(2.63f, 11.43f, 2.84f, 12f, 3.3f, 12f)
            lineTo(5f, 12f); lineTo(5f, 19f); curveTo(5f, 19.55f, 5.45f, 20f, 6f, 20f)
            lineTo(9f, 20f); curveTo(9.55f, 20f, 10f, 19.55f, 10f, 19f); close()
        }
    }

    val MusicNote by lazy {
        vec("MusicNote") {
            moveTo(12f, 3f); lineTo(12f, 13.55f)
            curveTo(11.41f, 13.21f, 10.73f, 13f, 10f, 13f)
            curveTo(7.79f, 13f, 6f, 14.79f, 6f, 17f)
            curveTo(6f, 19.21f, 7.79f, 21f, 10f, 21f)
            curveTo(12.21f, 21f, 14f, 19.21f, 14f, 17f)
            lineTo(14f, 7f); lineTo(18f, 7f)
            curveTo(18.55f, 7f, 19f, 6.55f, 19f, 6f)
            lineTo(19f, 4f); curveTo(19f, 3.45f, 18.55f, 3f, 18f, 3f)
            lineTo(12f, 3f); close()
        }
    }

    val VideoLibrary by lazy {
        vec("VideoLibrary") {
            moveTo(4f, 6f); curveTo(3.45f, 6f, 3f, 6.45f, 3f, 7f)
            lineTo(3f, 19f); curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f)
            lineTo(17f, 21f); curveTo(17.55f, 21f, 18f, 20.55f, 18f, 20f)
            curveTo(18f, 19.45f, 17.55f, 19f, 17f, 19f); lineTo(5f, 19f)
            lineTo(5f, 7f); curveTo(5f, 6.45f, 4.55f, 6f, 4f, 6f); close()
            moveTo(20f, 2f); lineTo(8f, 2f); curveTo(6.9f, 2f, 6f, 2.9f, 6f, 4f)
            lineTo(6f, 16f); curveTo(6f, 17.1f, 6.9f, 18f, 8f, 18f)
            lineTo(20f, 18f); curveTo(21.1f, 18f, 22f, 17.1f, 22f, 16f)
            lineTo(22f, 4f); curveTo(22f, 2.9f, 21.1f, 2f, 20f, 2f); close()
            moveTo(12f, 13.5f); lineTo(12f, 6.5f); lineTo(17.5f, 10f); lineTo(12f, 13.5f); close()
        }
    }

    val Language by lazy {
        vec("Language") {
            moveTo(11.99f, 2f); curveTo(6.47f, 2f, 2f, 6.48f, 2f, 12f)
            curveTo(2f, 17.52f, 6.47f, 22f, 11.99f, 22f)
            curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
            curveTo(22f, 6.48f, 17.52f, 2f, 11.99f, 2f); close()
            moveTo(18.92f, 8f); lineTo(15.97f, 8f)
            curveTo(15.65f, 6.75f, 15.19f, 5.55f, 14.59f, 4.44f)
            curveTo(16.43f, 5.07f, 17.96f, 6.35f, 18.92f, 8f); close()
            moveTo(12f, 4.04f); curveTo(12.83f, 5.24f, 13.48f, 6.57f, 13.91f, 8f)
            lineTo(10.09f, 8f); curveTo(10.52f, 6.57f, 11.17f, 5.24f, 12f, 4.04f); close()
            moveTo(4.26f, 14f); curveTo(4.1f, 13.36f, 4f, 12.69f, 4f, 12f)
            curveTo(4f, 11.31f, 4.1f, 10.64f, 4.26f, 10f); lineTo(7.64f, 10f)
            curveTo(7.56f, 10.66f, 7.5f, 11.32f, 7.5f, 12f)
            curveTo(7.5f, 12.68f, 7.56f, 13.34f, 7.64f, 14f); lineTo(4.26f, 14f); close()
            moveTo(5.08f, 16f); lineTo(8.03f, 16f)
            curveTo(8.35f, 17.25f, 8.81f, 18.45f, 9.41f, 19.56f)
            curveTo(7.57f, 18.93f, 6.04f, 17.66f, 5.08f, 16f); close()
            moveTo(8.03f, 8f); lineTo(5.08f, 8f)
            curveTo(6.04f, 6.34f, 7.57f, 5.07f, 9.41f, 4.44f)
            curveTo(8.81f, 5.55f, 8.35f, 6.75f, 8.03f, 8f); close()
            moveTo(12f, 19.96f); curveTo(11.17f, 18.76f, 10.52f, 17.43f, 10.09f, 16f)
            lineTo(13.91f, 16f); curveTo(13.48f, 17.43f, 12.83f, 18.76f, 12f, 19.96f); close()
            moveTo(14.34f, 14f); lineTo(9.66f, 14f)
            curveTo(9.57f, 13.34f, 9.5f, 12.68f, 9.5f, 12f)
            curveTo(9.5f, 11.32f, 9.57f, 10.65f, 9.66f, 10f); lineTo(14.34f, 10f)
            curveTo(14.43f, 10.65f, 14.5f, 11.32f, 14.5f, 12f)
            curveTo(14.5f, 12.68f, 14.43f, 13.34f, 14.34f, 14f); close()
            moveTo(14.59f, 19.56f); curveTo(15.19f, 18.45f, 15.65f, 17.25f, 15.97f, 16f)
            lineTo(18.92f, 16f); curveTo(17.96f, 17.65f, 16.43f, 18.93f, 14.59f, 19.56f); close()
            moveTo(16.36f, 14f); curveTo(16.44f, 13.34f, 16.5f, 12.68f, 16.5f, 12f)
            curveTo(16.5f, 11.32f, 16.44f, 10.66f, 16.36f, 10f); lineTo(19.74f, 10f)
            curveTo(19.9f, 10.64f, 20f, 11.31f, 20f, 12f)
            curveTo(20f, 12.69f, 19.9f, 13.36f, 19.74f, 14f); lineTo(16.36f, 14f); close()
        }
    }

    val Settings by lazy {
        vec("Settings") {
            moveTo(19.14f, 12.94f); curveTo(19.18f, 12.64f, 19.2f, 12.33f, 19.2f, 12f)
            curveTo(19.2f, 11.67f, 19.18f, 11.36f, 19.13f, 11.06f)
            lineTo(21.16f, 9.48f); curveTo(21.34f, 9.34f, 21.39f, 9.07f, 21.28f, 8.87f)
            lineTo(19.36f, 5.55f); curveTo(19.24f, 5.33f, 18.99f, 5.26f, 18.77f, 5.33f)
            lineTo(16.38f, 6.29f); curveTo(15.88f, 5.91f, 15.35f, 5.59f, 14.76f, 5.35f)
            lineTo(14.4f, 2.81f); curveTo(14.36f, 2.57f, 14.16f, 2.4f, 13.92f, 2.4f)
            lineTo(10.08f, 2.4f); curveTo(9.84f, 2.4f, 9.65f, 2.57f, 9.61f, 2.81f)
            lineTo(9.25f, 5.35f); curveTo(8.66f, 5.59f, 8.12f, 5.92f, 7.63f, 6.29f)
            lineTo(5.24f, 5.33f); curveTo(5.02f, 5.25f, 4.77f, 5.33f, 4.65f, 5.55f)
            lineTo(2.74f, 8.87f); curveTo(2.62f, 9.08f, 2.66f, 9.34f, 2.86f, 9.48f)
            lineTo(4.89f, 11.06f); curveTo(4.84f, 11.36f, 4.8f, 11.69f, 4.8f, 12f)
            curveTo(4.8f, 12.31f, 4.82f, 12.64f, 4.87f, 12.94f)
            lineTo(2.84f, 14.52f); curveTo(2.66f, 14.66f, 2.61f, 14.93f, 2.72f, 15.13f)
            lineTo(4.64f, 18.45f); curveTo(4.76f, 18.67f, 5.01f, 18.74f, 5.23f, 18.67f)
            lineTo(7.62f, 17.71f); curveTo(8.12f, 18.09f, 8.65f, 18.41f, 9.24f, 18.65f)
            lineTo(9.6f, 21.19f); curveTo(9.64f, 21.43f, 9.84f, 21.6f, 10.08f, 21.6f)
            lineTo(13.92f, 21.6f); curveTo(14.16f, 21.6f, 14.36f, 21.43f, 14.4f, 21.19f)
            lineTo(14.76f, 18.65f); curveTo(15.35f, 18.41f, 15.89f, 18.09f, 16.38f, 17.71f)
            lineTo(18.77f, 18.67f); curveTo(18.99f, 18.75f, 19.24f, 18.67f, 19.36f, 18.45f)
            lineTo(21.28f, 15.13f); curveTo(21.4f, 14.91f, 21.34f, 14.66f, 21.16f, 14.52f)
            lineTo(19.14f, 12.94f); close()
            moveTo(12f, 15.6f); curveTo(10.02f, 15.6f, 8.4f, 13.98f, 8.4f, 12f)
            curveTo(8.4f, 10.02f, 10.02f, 8.4f, 12f, 8.4f)
            curveTo(13.98f, 8.4f, 15.6f, 10.02f, 15.6f, 12f)
            curveTo(15.6f, 13.98f, 13.98f, 15.6f, 12f, 15.6f); close()
        }
    }

    val PlayArrow by lazy {
        vec("PlayArrow") {
            moveTo(8f, 6.82f); lineTo(8f, 17.18f)
            curveTo(8f, 17.97f, 8.87f, 18.45f, 9.54f, 18.02f)
            lineTo(17.68f, 12.84f); curveTo(18.3f, 12.45f, 18.3f, 11.55f, 17.68f, 11.15f)
            lineTo(9.54f, 5.98f); curveTo(8.87f, 5.55f, 8f, 6.03f, 8f, 6.82f); close()
        }
    }

    val Pause by lazy {
        vec("Pause") {
            moveTo(8f, 19f); curveTo(9.1f, 19f, 10f, 18.1f, 10f, 17f)
            lineTo(10f, 7f); curveTo(10f, 5.9f, 9.1f, 5f, 8f, 5f)
            curveTo(6.9f, 5f, 6f, 5.9f, 6f, 7f); lineTo(6f, 17f)
            curveTo(6f, 18.1f, 6.9f, 19f, 8f, 19f); close()
            moveTo(14f, 7f); lineTo(14f, 17f)
            curveTo(14f, 18.1f, 14.9f, 19f, 16f, 19f)
            curveTo(17.1f, 19f, 18f, 18.1f, 18f, 17f)
            lineTo(18f, 7f); curveTo(18f, 5.9f, 17.1f, 5f, 16f, 5f)
            curveTo(14.9f, 5f, 14f, 5.9f, 14f, 7f); close()
        }
    }

    val SkipNext by lazy {
        vec("SkipNext") {
            moveTo(7.58f, 16.89f); lineTo(13.35f, 12.82f)
            curveTo(13.91f, 12.42f, 13.91f, 11.58f, 13.35f, 11.18f)
            lineTo(7.58f, 7.11f); curveTo(6.91f, 6.65f, 6f, 7.12f, 6f, 7.93f)
            lineTo(6f, 16.07f); curveTo(6f, 16.88f, 6.91f, 17.35f, 7.58f, 16.89f); close()
            moveTo(16f, 7f); lineTo(16f, 17f)
            curveTo(16f, 17.55f, 16.45f, 18f, 17f, 18f)
            curveTo(17.55f, 18f, 18f, 17.55f, 18f, 17f)
            lineTo(18f, 7f); curveTo(18f, 6.45f, 17.55f, 6f, 17f, 6f)
            curveTo(16.45f, 6f, 16f, 6.45f, 16f, 7f); close()
        }
    }

    val SkipPrevious by lazy {
        vec("SkipPrevious") {
            moveTo(7f, 6f); curveTo(7.55f, 6f, 8f, 6.45f, 8f, 7f)
            lineTo(8f, 17f); curveTo(8f, 17.55f, 7.55f, 18f, 7f, 18f)
            curveTo(6.45f, 18f, 6f, 17.55f, 6f, 17f); lineTo(6f, 7f)
            curveTo(6f, 6.45f, 6.45f, 6f, 7f, 6f); close()
            moveTo(10.66f, 12.82f); lineTo(16.43f, 16.89f)
            curveTo(17.09f, 17.36f, 18f, 16.88f, 18f, 16.07f)
            lineTo(18f, 7.93f); curveTo(18f, 7.12f, 17.09f, 6.65f, 16.43f, 7.11f)
            lineTo(10.66f, 11.18f); curveTo(10.09f, 11.58f, 10.09f, 12.42f, 10.66f, 12.82f); close()
        }
    }

    val Shuffle by lazy {
        vec("Shuffle") {
            moveTo(10.59f, 9.17f); lineTo(5.41f, 4f); lineTo(4f, 5.41f)
            lineTo(9.17f, 10.58f); lineTo(10.59f, 9.17f); close()
            moveTo(14.5f, 4f); lineTo(16.54f, 6.04f); lineTo(4f, 18.59f)
            lineTo(5.41f, 20f); lineTo(17.96f, 7.46f); lineTo(20f, 9.5f)
            lineTo(20f, 4f); lineTo(14.5f, 4f); close()
            moveTo(14.83f, 13.41f); lineTo(13.42f, 14.82f); lineTo(16.55f, 17.95f)
            lineTo(14.5f, 20f); lineTo(20f, 20f); lineTo(20f, 14.5f)
            lineTo(17.96f, 16.54f); lineTo(14.83f, 13.41f); close()
        }
    }

    val Repeat by lazy {
        vec("Repeat") {
            moveTo(7f, 7f); lineTo(17f, 7f); lineTo(17f, 10f); lineTo(21f, 6f)
            lineTo(17f, 2f); lineTo(17f, 5f); lineTo(5f, 5f); lineTo(5f, 11f)
            lineTo(7f, 11f); lineTo(7f, 7f); close()
            moveTo(17f, 17f); lineTo(7f, 17f); lineTo(7f, 14f); lineTo(3f, 18f)
            lineTo(7f, 22f); lineTo(7f, 19f); lineTo(19f, 19f); lineTo(19f, 13f)
            lineTo(17f, 13f); lineTo(17f, 17f); close()
        }
    }

    val RepeatOne by lazy {
        vec("RepeatOne") {
            moveTo(7f, 7f); lineTo(17f, 7f); lineTo(17f, 10f); lineTo(21f, 6f)
            lineTo(17f, 2f); lineTo(17f, 5f); lineTo(5f, 5f); lineTo(5f, 11f)
            lineTo(7f, 11f); lineTo(7f, 7f); close()
            moveTo(17f, 17f); lineTo(7f, 17f); lineTo(7f, 14f); lineTo(3f, 18f)
            lineTo(7f, 22f); lineTo(7f, 19f); lineTo(19f, 19f); lineTo(19f, 13f)
            lineTo(17f, 13f); lineTo(17f, 17f); close()
            moveTo(13f, 15f); lineTo(13f, 9f); lineTo(12f, 9f); lineTo(10f, 10f)
            lineTo(10f, 11f); lineTo(11.5f, 11f); lineTo(11.5f, 15f); lineTo(13f, 15f); close()
        }
    }

    val Favorite by lazy {
        vec("Favorite") {
            moveTo(13.35f, 20.13f); lineTo(12f, 21.35f); lineTo(10.55f, 20.03f)
            curveTo(5.4f, 15.36f, 2f, 12.27f, 2f, 8.5f)
            curveTo(2f, 5.41f, 4.42f, 3f, 7.5f, 3f)
            curveTo(9.24f, 3f, 10.91f, 3.81f, 12f, 5.08f)
            curveTo(13.09f, 3.81f, 14.76f, 3f, 16.5f, 3f)
            curveTo(19.58f, 3f, 22f, 5.41f, 22f, 8.5f)
            curveTo(22f, 12.27f, 18.6f, 15.36f, 13.35f, 20.13f); close()
        }
    }

    val FavoriteBorder by lazy {
        vec("FavoriteBorder") {
            moveTo(16.5f, 3f); curveTo(14.76f, 3f, 13.09f, 3.81f, 12f, 5.09f)
            curveTo(10.91f, 3.81f, 9.24f, 3f, 7.5f, 3f)
            curveTo(4.42f, 3f, 2f, 5.42f, 2f, 8.5f)
            curveTo(2f, 12.28f, 5.4f, 15.36f, 10.55f, 20.04f)
            lineTo(12f, 21.35f); lineTo(13.45f, 20.03f)
            curveTo(18.6f, 15.36f, 22f, 12.28f, 22f, 8.5f)
            curveTo(22f, 5.42f, 19.58f, 3f, 16.5f, 3f); close()
            moveTo(12.1f, 18.55f); lineTo(12f, 18.65f); lineTo(11.9f, 18.55f)
            curveTo(7.14f, 14.24f, 4f, 11.39f, 4f, 8.5f)
            curveTo(4f, 6.5f, 5.5f, 5f, 7.5f, 5f)
            curveTo(9.04f, 5f, 10.54f, 5.99f, 11.07f, 7.36f)
            lineTo(12.94f, 7.36f); curveTo(13.46f, 5.99f, 14.96f, 5f, 16.5f, 5f)
            curveTo(18.5f, 5f, 20f, 6.5f, 20f, 8.5f)
            curveTo(20f, 11.39f, 16.86f, 14.24f, 12.1f, 18.55f); close()
        }
    }

    val Add by lazy {
        vec("Add") {
            moveTo(18f, 13f); lineTo(13f, 13f); lineTo(13f, 18f)
            curveTo(13f, 18.55f, 12.55f, 19f, 12f, 19f)
            curveTo(11.45f, 19f, 11f, 18.55f, 11f, 18f); lineTo(11f, 13f)
            lineTo(6f, 13f); curveTo(5.45f, 13f, 5f, 12.55f, 5f, 12f)
            curveTo(5f, 11.45f, 5.45f, 11f, 6f, 11f); lineTo(11f, 11f)
            lineTo(11f, 6f); curveTo(11f, 5.45f, 11.45f, 5f, 12f, 5f)
            curveTo(12.55f, 5f, 13f, 5.45f, 13f, 6f); lineTo(13f, 11f)
            lineTo(18f, 11f); curveTo(18.55f, 11f, 19f, 11.45f, 19f, 12f)
            curveTo(19f, 12.55f, 18.55f, 13f, 18f, 13f); close()
        }
    }

    val Check by lazy {
        vec("Check") {
            moveTo(9f, 16.17f); lineTo(5.53f, 12.7f)
            curveTo(5.14f, 12.31f, 4.51f, 12.31f, 4.12f, 12.7f)
            curveTo(3.73f, 13.09f, 3.73f, 13.72f, 4.12f, 14.11f)
            lineTo(8.3f, 18.29f); curveTo(8.69f, 18.68f, 9.32f, 18.68f, 9.71f, 18.29f)
            lineTo(20.29f, 7.71f); curveTo(20.68f, 7.32f, 20.68f, 6.69f, 20.29f, 6.3f)
            curveTo(19.9f, 5.91f, 19.27f, 5.91f, 18.88f, 6.3f)
            lineTo(9f, 16.17f); close()
        }
    }

    val Search by lazy {
        vec("Search") {
            moveTo(15.5f, 14f); lineTo(14.71f, 14f); lineTo(14.43f, 13.73f)
            curveTo(15.41f, 12.59f, 16f, 11.11f, 16f, 9.5f)
            curveTo(16f, 5.91f, 13.09f, 3f, 9.5f, 3f)
            curveTo(5.91f, 3f, 3f, 5.91f, 3f, 9.5f)
            curveTo(3f, 13.09f, 5.91f, 16f, 9.5f, 16f)
            curveTo(11.11f, 16f, 12.59f, 15.41f, 13.73f, 14.43f)
            lineTo(14f, 14.71f); lineTo(14f, 15.5f); lineTo(19f, 20.49f)
            lineTo(20.49f, 19f); lineTo(15.5f, 14f); close()
            moveTo(9.5f, 14f); curveTo(7.01f, 14f, 5f, 11.99f, 5f, 9.5f)
            curveTo(5f, 7.01f, 7.01f, 5f, 9.5f, 5f)
            curveTo(11.99f, 5f, 14f, 7.01f, 14f, 9.5f)
            curveTo(14f, 11.99f, 11.99f, 14f, 9.5f, 14f); close()
        }
    }

    val Refresh by lazy {
        vec("Refresh") {
            moveTo(17.65f, 6.35f); curveTo(16.2f, 4.9f, 14.21f, 4f, 12f, 4f)
            curveTo(7.58f, 4f, 4.01f, 7.58f, 4.01f, 12f)
            curveTo(4.01f, 16.42f, 7.58f, 20f, 12f, 20f)
            curveTo(15.73f, 20f, 18.84f, 17.45f, 19.73f, 14f)
            lineTo(17.65f, 14f); curveTo(16.83f, 16.33f, 14.61f, 18f, 12f, 18f)
            curveTo(8.69f, 18f, 6f, 15.31f, 6f, 12f)
            curveTo(6f, 8.69f, 8.69f, 6f, 12f, 6f)
            curveTo(13.66f, 6f, 15.14f, 6.69f, 16.22f, 7.78f)
            lineTo(13f, 11f); lineTo(20f, 11f); lineTo(20f, 4f); lineTo(17.65f, 6.35f); close()
        }
    }

    val DarkMode by lazy {
        vec("DarkMode") {
            moveTo(11.57f, 2.3f); curveTo(6.09f, 2.55f, 1.84f, 7.19f, 2.01f, 12.71f)
            curveTo(2.19f, 18.23f, 6.81f, 22.5f, 12.33f, 22f)
            curveTo(16.3f, 21.64f, 19.65f, 19.01f, 20.99f, 15.46f)
            curveTo(21.21f, 14.87f, 20.66f, 14.28f, 20.06f, 14.48f)
            curveTo(18.59f, 14.97f, 16.95f, 14.91f, 15.39f, 14.16f)
            curveTo(12.16f, 12.61f, 10.75f, 8.61f, 12.46f, 5.29f)
            curveTo(12.66f, 4.9f, 12.91f, 4.55f, 13.19f, 4.24f)
            curveTo(13.66f, 3.72f, 13.31f, 2.86f, 12.61f, 2.4f)
            curveTo(12.29f, 2.28f, 11.93f, 2.28f, 11.57f, 2.3f); close()
        }
    }

    val LightMode by lazy {
        vec("LightMode") {
            moveTo(12f, 7f); curveTo(9.24f, 7f, 7f, 9.24f, 7f, 12f)
            curveTo(7f, 14.76f, 9.24f, 17f, 12f, 17f)
            curveTo(14.76f, 17f, 17f, 14.76f, 17f, 12f)
            curveTo(17f, 9.24f, 14.76f, 7f, 12f, 7f); close()
            moveTo(12f, 1f); lineTo(12f, 4f); lineTo(12f, 1f); close()
            moveTo(11f, 1f); lineTo(13f, 1f); lineTo(13f, 4f); lineTo(11f, 4f); close()
            moveTo(11f, 20f); lineTo(13f, 20f); lineTo(13f, 23f); lineTo(11f, 23f); close()
            moveTo(1f, 11f); lineTo(4f, 11f); lineTo(4f, 13f); lineTo(1f, 13f); close()
            moveTo(20f, 11f); lineTo(23f, 11f); lineTo(23f, 13f); lineTo(20f, 13f); close()
            moveTo(4.22f, 5.64f); lineTo(5.64f, 4.22f); lineTo(7.76f, 6.34f); lineTo(6.34f, 7.76f); close()
            moveTo(16.24f, 17.66f); lineTo(17.66f, 16.24f); lineTo(19.78f, 18.36f); lineTo(18.36f, 19.78f); close()
            moveTo(18.36f, 4.22f); lineTo(19.78f, 5.64f); lineTo(17.66f, 7.76f); lineTo(16.24f, 6.34f); close()
            moveTo(6.34f, 16.24f); lineTo(7.76f, 17.66f); lineTo(5.64f, 19.78f); lineTo(4.22f, 18.36f); close()
        }
    }

    val Folder by lazy {
        vec("Folder") {
            moveTo(10f, 4f); lineTo(4f, 4f); curveTo(2.9f, 4f, 2.01f, 4.9f, 2.01f, 6f)
            lineTo(2f, 18f); curveTo(2f, 19.1f, 2.9f, 20f, 4f, 20f)
            lineTo(20f, 20f); curveTo(21.1f, 20f, 22f, 19.1f, 22f, 18f)
            lineTo(22f, 8f); curveTo(22f, 6.9f, 21.1f, 6f, 20f, 6f)
            lineTo(12f, 6f); lineTo(10f, 4f); close()
        }
    }

    val FolderOpen by lazy {
        vec("FolderOpen") {
            moveTo(20f, 6f); lineTo(12f, 6f); lineTo(10f, 4f); lineTo(4f, 4f)
            curveTo(2.9f, 4f, 2.01f, 4.9f, 2.01f, 6f); lineTo(2f, 18f)
            curveTo(2f, 19.1f, 2.9f, 20f, 4f, 20f); lineTo(20f, 20f)
            curveTo(21.1f, 20f, 22f, 19.1f, 22f, 18f); lineTo(22f, 8f)
            curveTo(22f, 6.9f, 21.1f, 6f, 20f, 6f); close()
            moveTo(20f, 18f); lineTo(4f, 18f); lineTo(4f, 8f); lineTo(20f, 8f)
            lineTo(20f, 18f); close()
        }
    }

    val AudioFile by lazy {
        vec("AudioFile") {
            moveTo(14f, 2f); lineTo(6f, 2f); curveTo(4.9f, 2f, 4f, 2.9f, 4f, 4f)
            lineTo(4f, 20f); curveTo(4f, 21.1f, 4.9f, 22f, 6f, 22f)
            lineTo(18f, 22f); curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f)
            lineTo(20f, 8f); lineTo(14f, 2f); close()
            moveTo(16f, 13f); lineTo(13f, 13f); lineTo(13f, 16.75f)
            curveTo(13f, 18f, 12f, 19f, 10.75f, 19f)
            curveTo(9.51f, 19f, 8.5f, 17.99f, 8.5f, 16.75f)
            curveTo(8.5f, 15.51f, 9.51f, 14.5f, 10.75f, 14.5f)
            curveTo(11.16f, 14.5f, 11.54f, 14.61f, 11.88f, 14.81f)
            lineTo(11.88f, 11f); lineTo(16f, 11f); lineTo(16f, 13f); close()
            moveTo(13f, 9f); lineTo(13f, 3.5f); lineTo(18.5f, 9f); lineTo(13f, 9f); close()
        }
    }

    val VideoFile by lazy {
        vec("VideoFile") {
            moveTo(14f, 2f); lineTo(6f, 2f); curveTo(4.9f, 2f, 4.01f, 2.9f, 4.01f, 4f)
            lineTo(4f, 20f); curveTo(4f, 21.1f, 4.89f, 22f, 5.99f, 22f)
            lineTo(18f, 22f); curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f)
            lineTo(20f, 8f); lineTo(14f, 2f); close()
            moveTo(14f, 16f); lineTo(14f, 17f); curveTo(14f, 17.55f, 13.55f, 18f, 13f, 18f)
            lineTo(9f, 18f); curveTo(8.45f, 18f, 8f, 17.55f, 8f, 17f)
            lineTo(8f, 13f); curveTo(8f, 12.45f, 8.45f, 12f, 9f, 12f)
            lineTo(13f, 12f); curveTo(13.55f, 12f, 14f, 12.45f, 14f, 13f)
            lineTo(14f, 14f); lineTo(16f, 12.94f); lineTo(16f, 17.06f); lineTo(14f, 16f); close()
            moveTo(13f, 9f); lineTo(13f, 3.5f); lineTo(18.5f, 9f); lineTo(13f, 9f); close()
        }
    }

    val Album by lazy {
        vec("Album") {
            moveTo(12f, 2f); curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
            curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
            curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
            curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f); close()
            moveTo(12f, 16.5f); curveTo(9.51f, 16.5f, 7.5f, 14.49f, 7.5f, 12f)
            curveTo(7.5f, 9.51f, 9.51f, 7.5f, 12f, 7.5f)
            curveTo(14.49f, 7.5f, 16.5f, 9.51f, 16.5f, 12f)
            curveTo(16.5f, 14.49f, 14.49f, 16.5f, 12f, 16.5f); close()
            moveTo(12f, 11f); curveTo(11.45f, 11f, 11f, 11.45f, 11f, 12f)
            curveTo(11f, 12.55f, 11.45f, 13f, 12f, 13f)
            curveTo(12.55f, 13f, 13f, 12.55f, 13f, 12f)
            curveTo(13f, 11.45f, 12.55f, 11f, 12f, 11f); close()
        }
    }

    val Person by lazy {
        vec("Person") {
            moveTo(12f, 12f); curveTo(14.21f, 12f, 16f, 10.21f, 16f, 8f)
            curveTo(16f, 5.79f, 14.21f, 4f, 12f, 4f)
            curveTo(9.79f, 4f, 8f, 5.79f, 8f, 8f)
            curveTo(8f, 10.21f, 9.79f, 12f, 12f, 12f); close()
            moveTo(12f, 14f); curveTo(9.33f, 14f, 4f, 15.34f, 4f, 18f)
            lineTo(4f, 19f); curveTo(4f, 19.55f, 4.45f, 20f, 5f, 20f)
            lineTo(19f, 20f); curveTo(19.55f, 20f, 20f, 19.55f, 20f, 19f)
            lineTo(20f, 18f); curveTo(20f, 15.34f, 14.67f, 14f, 12f, 14f); close()
        }
    }

    val QueueMusic by lazy {
        vec("QueueMusic", autoMirror = true) {
            moveTo(15f, 6f); lineTo(3f, 6f); lineTo(3f, 8f); lineTo(15f, 8f); lineTo(15f, 6f); close()
            moveTo(15f, 10f); lineTo(3f, 10f); lineTo(3f, 12f); lineTo(15f, 12f); lineTo(15f, 10f); close()
            moveTo(3f, 16f); lineTo(11f, 16f); lineTo(11f, 14f); lineTo(3f, 14f); lineTo(3f, 16f); close()
            moveTo(17f, 6f); lineTo(17f, 14.18f); curveTo(16.69f, 14.07f, 16.35f, 14f, 16f, 14f)
            curveTo(14.34f, 14f, 13f, 15.34f, 13f, 17f)
            curveTo(13f, 18.66f, 14.34f, 20f, 16f, 20f)
            curveTo(17.66f, 20f, 19f, 18.66f, 19f, 17f)
            lineTo(19f, 8f); lineTo(22f, 8f); lineTo(22f, 6f); lineTo(17f, 6f); close()
        }
    }

    val PlaylistAdd by lazy {
        vec("PlaylistAdd", autoMirror = true) {
            moveTo(14f, 10f); lineTo(3f, 10f); lineTo(3f, 12f); lineTo(14f, 12f); lineTo(14f, 10f); close()
            moveTo(14f, 6f); lineTo(3f, 6f); lineTo(3f, 8f); lineTo(14f, 8f); lineTo(14f, 6f); close()
            moveTo(18f, 14f); lineTo(18f, 10f); lineTo(16f, 10f); lineTo(16f, 14f)
            lineTo(12f, 14f); lineTo(12f, 16f); lineTo(16f, 16f); lineTo(16f, 20f)
            lineTo(18f, 20f); lineTo(18f, 16f); lineTo(22f, 16f); lineTo(22f, 14f)
            lineTo(18f, 14f); close()
            moveTo(3f, 16f); lineTo(10f, 16f); lineTo(10f, 14f); lineTo(3f, 14f); lineTo(3f, 16f); close()
        }
    }

    val DeleteOutline by lazy {
        vec("DeleteOutline") {
            moveTo(6f, 19f); curveTo(6f, 20.1f, 6.9f, 21f, 8f, 21f)
            lineTo(16f, 21f); curveTo(17.1f, 21f, 18f, 20.1f, 18f, 19f)
            lineTo(18f, 7f); lineTo(6f, 7f); lineTo(6f, 19f); close()
            moveTo(8f, 9f); lineTo(16f, 9f); lineTo(16f, 19f); lineTo(8f, 19f); lineTo(8f, 9f); close()
            moveTo(15.5f, 4f); lineTo(14.5f, 3f); lineTo(9.5f, 3f); lineTo(8.5f, 4f)
            lineTo(5f, 4f); lineTo(5f, 6f); lineTo(19f, 6f); lineTo(19f, 4f)
            lineTo(15.5f, 4f); close()
        }
    }

    val KeyboardArrowDown by lazy {
        vec("KeyboardArrowDown") {
            moveTo(8.12f, 9.29f); lineTo(12f, 13.17f); lineTo(15.88f, 9.29f)
            curveTo(16.27f, 8.9f, 16.9f, 8.9f, 17.29f, 9.29f)
            curveTo(17.68f, 9.68f, 17.68f, 10.31f, 17.29f, 10.7f)
            lineTo(12.7f, 15.29f); curveTo(12.31f, 15.68f, 11.68f, 15.68f, 11.29f, 15.29f)
            lineTo(6.7f, 10.7f); curveTo(6.31f, 10.31f, 6.31f, 9.68f, 6.7f, 9.29f)
            curveTo(7.09f, 8.91f, 7.73f, 8.9f, 8.12f, 9.29f); close()
        }
    }

    val Security by lazy {
        vec("Security") {
            moveTo(12f, 1f); lineTo(3f, 5f); lineTo(3f, 11f)
            curveTo(3f, 16.55f, 6.84f, 21.74f, 12f, 23f)
            curveTo(17.16f, 21.74f, 21f, 16.55f, 21f, 11f)
            lineTo(21f, 5f); lineTo(12f, 1f); close()
            moveTo(12f, 11.99f); lineTo(19f, 11.99f)
            curveTo(18.47f, 16.11f, 15.72f, 19.78f, 12f, 20.93f)
            lineTo(12f, 12f); lineTo(5f, 12f); lineTo(5f, 6.3f)
            lineTo(12f, 3.19f); lineTo(12f, 11.99f); close()
        }
    }

    val Link by lazy {
        vec("Link") {
            moveTo(3.9f, 12f); curveTo(3.9f, 10.29f, 5.29f, 8.9f, 7f, 8.9f)
            lineTo(11f, 8.9f); lineTo(11f, 7f); lineTo(7f, 7f)
            curveTo(4.24f, 7f, 2f, 9.24f, 2f, 12f)
            curveTo(2f, 14.76f, 4.24f, 17f, 7f, 17f); lineTo(11f, 17f)
            lineTo(11f, 15.1f); lineTo(7f, 15.1f)
            curveTo(5.29f, 15.1f, 3.9f, 13.71f, 3.9f, 12f); close()
            moveTo(8f, 13f); lineTo(16f, 13f); lineTo(16f, 11f); lineTo(8f, 11f); lineTo(8f, 13f); close()
            moveTo(17f, 7f); lineTo(13f, 7f); lineTo(13f, 8.9f); lineTo(17f, 8.9f)
            curveTo(18.71f, 8.9f, 20.1f, 10.29f, 20.1f, 12f)
            curveTo(20.1f, 13.71f, 18.71f, 15.1f, 17f, 15.1f)
            lineTo(13f, 15.1f); lineTo(13f, 17f); lineTo(17f, 17f)
            curveTo(19.76f, 17f, 22f, 14.76f, 22f, 12f)
            curveTo(22f, 9.24f, 19.76f, 7f, 17f, 7f); close()
        }
    }

    val BookmarkAdd by lazy {
        vec("BookmarkAdd") {
            moveTo(21f, 7f); lineTo(19f, 7f); lineTo(19f, 9f); lineTo(17f, 9f)
            lineTo(17f, 7f); lineTo(15f, 7f); lineTo(15f, 5f); lineTo(17f, 5f)
            lineTo(17f, 3f); lineTo(19f, 3f); lineTo(19f, 5f); lineTo(21f, 5f); lineTo(21f, 7f); close()
            moveTo(19f, 21f); lineTo(12f, 18f); lineTo(5f, 21f); lineTo(5f, 5f)
            curveTo(5f, 3.9f, 5.9f, 3f, 7f, 3f); lineTo(13f, 3f)
            curveTo(13f, 4.1f, 13f, 5f, 13f, 5f); lineTo(7f, 5f); lineTo(7f, 18f)
            lineTo(12f, 15.82f); lineTo(17f, 18f); lineTo(17f, 11f)
            lineTo(19f, 11f); lineTo(19f, 21f); close()
        }
    }

    val History by lazy {
        vec("History") {
            moveTo(13f, 3f); curveTo(8.03f, 3f, 4f, 7.03f, 4f, 12f); lineTo(1f, 12f)
            lineTo(4.89f, 15.89f); lineTo(4.96f, 16.03f); lineTo(9f, 12f); lineTo(6f, 12f)
            curveTo(6f, 8.13f, 9.13f, 5f, 13f, 5f)
            curveTo(16.87f, 5f, 20f, 8.13f, 20f, 12f)
            curveTo(20f, 15.87f, 16.87f, 19f, 13f, 19f)
            curveTo(11.07f, 19f, 9.32f, 18.21f, 8.06f, 16.94f)
            lineTo(6.64f, 18.36f); curveTo(8.27f, 19.99f, 10.51f, 21f, 13f, 21f)
            curveTo(17.97f, 21f, 22f, 16.97f, 22f, 12f)
            curveTo(22f, 7.03f, 17.97f, 3f, 13f, 3f); close()
            moveTo(12f, 8f); lineTo(12f, 13f); lineTo(16.28f, 15.54f)
            lineTo(17f, 14.33f); lineTo(13.5f, 12.25f); lineTo(13.5f, 8f); lineTo(12f, 8f); close()
        }
    }

    val ErrorOutline by lazy {
        vec("ErrorOutline") {
            moveTo(11f, 15f); lineTo(13f, 15f); lineTo(13f, 17f); lineTo(11f, 17f); close()
            moveTo(11f, 7f); lineTo(13f, 7f); lineTo(13f, 13f); lineTo(11f, 13f); close()
            moveTo(11.99f, 2f); curveTo(6.47f, 2f, 2f, 6.48f, 2f, 12f)
            curveTo(2f, 17.52f, 6.47f, 22f, 11.99f, 22f)
            curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
            curveTo(22f, 6.48f, 17.52f, 2f, 11.99f, 2f); close()
            moveTo(12f, 20f); curveTo(7.58f, 20f, 4f, 16.42f, 4f, 12f)
            curveTo(4f, 7.58f, 7.58f, 4f, 12f, 4f)
            curveTo(16.42f, 4f, 20f, 7.58f, 20f, 12f)
            curveTo(20f, 16.42f, 16.42f, 20f, 12f, 20f); close()
        }
    }

    val Replay10 by lazy {
        vec("Replay10") {
            moveTo(11.99f, 5f); lineTo(11.99f, 1f); lineTo(7f, 6f); lineTo(11.99f, 11f)
            lineTo(11.99f, 7f); curveTo(15.3f, 7f, 18f, 9.7f, 18f, 13f)
            curveTo(18f, 16.3f, 15.3f, 19f, 12f, 19f)
            curveTo(8.7f, 19f, 6f, 16.3f, 6f, 13f); lineTo(4f, 13f)
            curveTo(4f, 17.4f, 7.6f, 21f, 12f, 21f)
            curveTo(16.4f, 21f, 20f, 17.4f, 20f, 13f)
            curveTo(20f, 8.6f, 16.4f, 5f, 11.99f, 5f); close()
            moveTo(10.89f, 16f); lineTo(10.04f, 16f); lineTo(10.04f, 12.73f)
            lineTo(9.03f, 13.04f); lineTo(9.03f, 12.35f); lineTo(10.8f, 11.72f)
            lineTo(10.89f, 11.72f); lineTo(10.89f, 16f); close()
            moveTo(15.17f, 14.23f); curveTo(15.17f, 15.42f, 14.62f, 16.07f, 13.69f, 16.07f)
            curveTo(12.76f, 16.07f, 12.22f, 15.42f, 12.22f, 14.23f)
            lineTo(12.22f, 13.52f); curveTo(12.22f, 12.34f, 12.77f, 11.69f, 13.69f, 11.69f)
            curveTo(14.62f, 11.69f, 15.17f, 12.34f, 15.17f, 13.52f)
            lineTo(15.17f, 14.23f); close()
            moveTo(14.32f, 13.4f); curveTo(14.32f, 12.74f, 14.08f, 12.39f, 13.69f, 12.39f)
            curveTo(13.3f, 12.39f, 13.07f, 12.73f, 13.07f, 13.38f); lineTo(13.07f, 14.35f)
            curveTo(13.07f, 15.01f, 13.3f, 15.37f, 13.69f, 15.37f)
            curveTo(14.08f, 15.37f, 14.32f, 15.02f, 14.32f, 14.37f)
            lineTo(14.32f, 13.4f); close()
        }
    }

    val Forward10 by lazy {
        vec("Forward10") {
            moveTo(18f, 13f); curveTo(18f, 16.31f, 15.31f, 19f, 12f, 19f)
            curveTo(8.69f, 19f, 6f, 16.31f, 6f, 13f)
            curveTo(6f, 9.69f, 8.69f, 7f, 12f, 7f)
            lineTo(12f, 11f); lineTo(17f, 6f); lineTo(12f, 1f); lineTo(12f, 5f)
            curveTo(7.58f, 5f, 4f, 8.58f, 4f, 13f)
            curveTo(4f, 17.42f, 7.58f, 21f, 12f, 21f)
            curveTo(16.42f, 21f, 20f, 17.42f, 20f, 13f); lineTo(18f, 13f); close()
            moveTo(10.86f, 15.9f); lineTo(10.01f, 15.9f); lineTo(10.01f, 12.63f)
            lineTo(9f, 12.94f); lineTo(9f, 12.25f); lineTo(10.77f, 11.62f)
            lineTo(10.86f, 11.62f); lineTo(10.86f, 15.9f); close()
            moveTo(15.14f, 14.13f); curveTo(15.14f, 15.32f, 14.59f, 15.97f, 13.66f, 15.97f)
            curveTo(12.73f, 15.97f, 12.19f, 15.32f, 12.19f, 14.13f)
            lineTo(12.19f, 13.42f); curveTo(12.19f, 12.24f, 12.74f, 11.59f, 13.66f, 11.59f)
            curveTo(14.59f, 11.59f, 15.14f, 12.24f, 15.14f, 13.42f)
            lineTo(15.14f, 14.13f); close()
            moveTo(14.29f, 13.3f); curveTo(14.29f, 12.64f, 14.05f, 12.29f, 13.66f, 12.29f)
            curveTo(13.27f, 12.29f, 13.04f, 12.63f, 13.04f, 13.28f); lineTo(13.04f, 14.25f)
            curveTo(13.04f, 14.91f, 13.27f, 15.27f, 13.66f, 15.27f)
            curveTo(14.05f, 15.27f, 14.29f, 14.92f, 14.29f, 14.27f)
            lineTo(14.29f, 13.3f); close()
        }
    }

    val Fullscreen by lazy {
        vec("Fullscreen") {
            moveTo(7f, 14f); lineTo(5f, 14f); lineTo(5f, 19f); lineTo(10f, 19f)
            lineTo(10f, 17f); lineTo(7f, 17f); lineTo(7f, 14f); close()
            moveTo(5f, 10f); lineTo(7f, 10f); lineTo(7f, 7f); lineTo(10f, 7f)
            lineTo(10f, 5f); lineTo(5f, 5f); lineTo(5f, 10f); close()
            moveTo(17f, 17f); lineTo(14f, 17f); lineTo(14f, 19f); lineTo(19f, 19f)
            lineTo(19f, 14f); lineTo(17f, 14f); lineTo(17f, 17f); close()
            moveTo(14f, 5f); lineTo(14f, 7f); lineTo(17f, 7f); lineTo(17f, 10f)
            lineTo(19f, 10f); lineTo(19f, 5f); lineTo(14f, 5f); close()
        }
    }

    val FullscreenExit by lazy {
        vec("FullscreenExit") {
            moveTo(5f, 16f); lineTo(8f, 16f); lineTo(8f, 19f); lineTo(10f, 19f)
            lineTo(10f, 14f); lineTo(5f, 14f); lineTo(5f, 16f); close()
            moveTo(8f, 8f); lineTo(5f, 8f); lineTo(5f, 10f); lineTo(10f, 10f)
            lineTo(10f, 5f); lineTo(8f, 5f); lineTo(8f, 8f); close()
            moveTo(14f, 19f); lineTo(16f, 19f); lineTo(16f, 16f); lineTo(19f, 16f)
            lineTo(19f, 14f); lineTo(14f, 14f); lineTo(14f, 19f); close()
            moveTo(16f, 8f); lineTo(16f, 5f); lineTo(14f, 5f); lineTo(14f, 10f)
            lineTo(19f, 10f); lineTo(19f, 8f); lineTo(16f, 8f); close()
        }
    }

    val AspectRatio by lazy {
        vec("AspectRatio") {
            moveTo(19f, 12f); lineTo(17f, 12f); lineTo(17f, 15f); lineTo(14f, 15f)
            lineTo(14f, 17f); lineTo(19f, 17f); lineTo(19f, 12f); close()
            moveTo(7f, 9f); lineTo(10f, 9f); lineTo(10f, 7f); lineTo(5f, 7f)
            lineTo(5f, 12f); lineTo(7f, 12f); lineTo(7f, 9f); close()
            moveTo(21f, 3f); lineTo(3f, 3f); curveTo(1.9f, 3f, 1f, 3.9f, 1f, 5f)
            lineTo(1f, 19f); curveTo(1f, 20.1f, 1.9f, 21f, 3f, 21f)
            lineTo(21f, 21f); curveTo(22.1f, 21f, 23f, 20.1f, 23f, 19f)
            lineTo(23f, 5f); curveTo(23f, 3.9f, 22.1f, 3f, 21f, 3f); close()
            moveTo(21f, 19.01f); lineTo(3f, 19.01f); lineTo(3f, 4.99f)
            lineTo(21f, 4.99f); lineTo(21f, 19.01f); close()
        }
    }

    val Speed by lazy {
        vec("Speed") {
            moveTo(20.38f, 8.57f); lineTo(19.15f, 10.42f)
            curveTo(19.67f, 11.46f, 20f, 12.64f, 20f, 14f)
            curveTo(20f, 15.1f, 19.72f, 16.14f, 19.24f, 17.05f)
            lineTo(4.76f, 17.05f); curveTo(4.28f, 16.14f, 4f, 15.1f, 4f, 14f)
            curveTo(4f, 9.58f, 7.58f, 6f, 12f, 6f)
            curveTo(13.38f, 6f, 14.68f, 6.35f, 15.81f, 6.97f)
            lineTo(17.66f, 5.74f); curveTo(16.02f, 4.65f, 14.08f, 4f, 12f, 4f)
            curveTo(6.48f, 4f, 2f, 8.48f, 2f, 14f)
            curveTo(2f, 15.72f, 2.44f, 17.34f, 3.21f, 18.75f)
            curveTo(3.57f, 19.4f, 4.25f, 19.8f, 5f, 19.8f); lineTo(19f, 19.8f)
            curveTo(19.75f, 19.8f, 20.43f, 19.4f, 20.79f, 18.75f)
            curveTo(21.56f, 17.34f, 22f, 15.72f, 22f, 14f)
            curveTo(22f, 11.98f, 21.4f, 10.11f, 20.38f, 8.57f); close()
            moveTo(10.59f, 15.41f); curveTo(11.37f, 16.19f, 12.63f, 16.19f, 13.41f, 15.41f)
            lineTo(19.07f, 6.93f); lineTo(10.59f, 12.59f)
            curveTo(9.81f, 13.37f, 9.81f, 14.63f, 10.59f, 15.41f); close()
        }
    }

    val Subtitles by lazy {
        vec("Subtitles") {
            moveTo(20f, 4f); lineTo(4f, 4f); curveTo(2.9f, 4f, 2f, 4.9f, 2f, 6f)
            lineTo(2f, 18f); curveTo(2f, 19.1f, 2.9f, 20f, 4f, 20f)
            lineTo(20f, 20f); curveTo(21.1f, 20f, 22f, 19.1f, 22f, 18f)
            lineTo(22f, 6f); curveTo(22f, 4.9f, 21.1f, 4f, 20f, 4f); close()
            moveTo(4f, 12f); lineTo(8f, 12f); lineTo(8f, 14f); lineTo(4f, 14f); lineTo(4f, 12f); close()
            moveTo(14f, 18f); lineTo(4f, 18f); lineTo(4f, 16f); lineTo(14f, 16f); lineTo(14f, 18f); close()
            moveTo(20f, 18f); lineTo(16f, 18f); lineTo(16f, 16f); lineTo(20f, 16f); lineTo(20f, 18f); close()
            moveTo(20f, 14f); lineTo(10f, 14f); lineTo(10f, 12f); lineTo(20f, 12f); lineTo(20f, 14f); close()
        }
    }

    val ClosedCaption by lazy {
        vec("ClosedCaption") {
            moveTo(19f, 4f); lineTo(5f, 4f); curveTo(3.89f, 4f, 3f, 4.9f, 3f, 6f)
            lineTo(3f, 18f); curveTo(3f, 19.1f, 3.89f, 20f, 5f, 20f)
            lineTo(19f, 20f); curveTo(20.1f, 20f, 21f, 19.1f, 21f, 18f)
            lineTo(21f, 6f); curveTo(21f, 4.9f, 20.1f, 4f, 19f, 4f); close()
            moveTo(11f, 11f); lineTo(9.5f, 11f); lineTo(9.5f, 10.5f); lineTo(7.5f, 10.5f)
            lineTo(7.5f, 13.5f); lineTo(9.5f, 13.5f); lineTo(9.5f, 13f); lineTo(11f, 13f)
            lineTo(11f, 14f); curveTo(11f, 14.55f, 10.55f, 15f, 10f, 15f)
            lineTo(7f, 15f); curveTo(6.45f, 15f, 6f, 14.55f, 6f, 14f)
            lineTo(6f, 10f); curveTo(6f, 9.45f, 6.45f, 9f, 7f, 9f)
            lineTo(10f, 9f); curveTo(10.55f, 9f, 11f, 9.45f, 11f, 10f); lineTo(11f, 11f); close()
            moveTo(18f, 11f); lineTo(16.5f, 11f); lineTo(16.5f, 10.5f); lineTo(14.5f, 10.5f)
            lineTo(14.5f, 13.5f); lineTo(16.5f, 13.5f); lineTo(16.5f, 13f); lineTo(18f, 13f)
            lineTo(18f, 14f); curveTo(18f, 14.55f, 17.55f, 15f, 17f, 15f)
            lineTo(14f, 15f); curveTo(13.45f, 15f, 13f, 14.55f, 13f, 14f)
            lineTo(13f, 10f); curveTo(13f, 9.45f, 13.45f, 9f, 14f, 9f)
            lineTo(17f, 9f); curveTo(17.55f, 9f, 18f, 9.45f, 18f, 10f); lineTo(18f, 11f); close()
        }
    }

    val ClosedCaptionDisabled by lazy {
        vec("ClosedCaptionDisabled") {
            moveTo(6.83f, 4f); lineTo(19f, 4f); curveTo(20.1f, 4f, 21f, 4.9f, 21f, 6f)
            lineTo(21f, 18.17f); lineTo(18f, 15.17f); lineTo(18f, 13f); lineTo(16.5f, 13f)
            lineTo(16.5f, 13.5f); lineTo(16.33f, 13.5f); lineTo(13.33f, 10.5f)
            lineTo(14.5f, 10.5f); lineTo(16.5f, 10.5f); lineTo(16.5f, 11f); lineTo(18f, 11f)
            lineTo(18f, 10f); curveTo(18f, 9.45f, 17.55f, 9f, 17f, 9f)
            lineTo(14f, 9f); curveTo(13.55f, 9f, 13.17f, 9.31f, 13.05f, 9.72f)
            lineTo(6.83f, 4f); close()
            moveTo(2.81f, 2.81f); lineTo(1.39f, 4.22f); lineTo(3.04f, 5.87f)
            curveTo(3.02f, 5.91f, 3f, 5.95f, 3f, 6f); lineTo(3f, 18f)
            curveTo(3f, 19.1f, 3.89f, 20f, 5f, 20f); lineTo(17.17f, 20f)
            lineTo(19.78f, 22.61f); lineTo(21.19f, 21.19f); lineTo(2.81f, 2.81f); close()
            moveTo(11f, 14f); curveTo(11f, 14.55f, 10.55f, 15f, 10f, 15f)
            lineTo(7f, 15f); curveTo(6.45f, 15f, 6f, 14.55f, 6f, 14f)
            lineTo(6f, 10f); curveTo(6f, 9.74f, 6.1f, 9.5f, 6.26f, 9.33f)
            lineTo(11f, 14.07f); lineTo(11f, 14f); close()
        }
    }

    val BrightnessHigh by lazy {
        vec("BrightnessHigh") {
            moveTo(20f, 8.69f); lineTo(20f, 4f); lineTo(15.31f, 4f)
            lineTo(12f, 0.69f); lineTo(8.69f, 4f); lineTo(4f, 4f); lineTo(4f, 8.69f)
            lineTo(0.69f, 12f); lineTo(4f, 15.31f); lineTo(4f, 20f); lineTo(8.69f, 20f)
            lineTo(12f, 23.31f); lineTo(15.31f, 20f); lineTo(20f, 20f); lineTo(20f, 15.31f)
            lineTo(23.31f, 12f); lineTo(20f, 8.69f); close()
            moveTo(12f, 18f); curveTo(8.69f, 18f, 6f, 15.31f, 6f, 12f)
            curveTo(6f, 8.69f, 8.69f, 6f, 12f, 6f)
            curveTo(15.31f, 6f, 18f, 8.69f, 18f, 12f)
            curveTo(18f, 15.31f, 15.31f, 18f, 12f, 18f); close()
            moveTo(12f, 8f); curveTo(9.79f, 8f, 8f, 9.79f, 8f, 12f)
            curveTo(8f, 14.21f, 9.79f, 16f, 12f, 16f)
            curveTo(14.21f, 16f, 16f, 14.21f, 16f, 12f)
            curveTo(16f, 9.79f, 14.21f, 8f, 12f, 8f); close()
        }
    }

    val VolumeUp by lazy {
        vec("VolumeUp", autoMirror = true) {
            moveTo(3f, 9f); lineTo(3f, 15f); lineTo(7f, 15f); lineTo(12f, 20f)
            lineTo(12f, 4f); lineTo(7f, 9f); lineTo(3f, 9f); close()
            moveTo(16.5f, 12f); curveTo(16.5f, 10.23f, 15.48f, 8.71f, 14f, 7.97f)
            lineTo(14f, 16.02f); curveTo(15.48f, 15.29f, 16.5f, 13.77f, 16.5f, 12f); close()
            moveTo(14f, 3.23f); lineTo(14f, 5.29f)
            curveTo(16.89f, 6.15f, 19f, 8.83f, 19f, 12f)
            curveTo(19f, 15.17f, 16.89f, 17.85f, 14f, 18.71f)
            lineTo(14f, 20.77f); curveTo(18.01f, 19.86f, 21f, 16.28f, 21f, 12f)
            curveTo(21f, 7.72f, 18.01f, 4.14f, 14f, 3.23f); close()
        }
    }

    val Download by lazy {
        vec("Download") {
            moveTo(16.59f, 9f); lineTo(15f, 9f); lineTo(15f, 4f)
            curveTo(15f, 3.45f, 14.55f, 3f, 14f, 3f); lineTo(10f, 3f)
            curveTo(9.45f, 3f, 9f, 3.45f, 9f, 4f); lineTo(9f, 9f); lineTo(7.41f, 9f)
            curveTo(6.52f, 9f, 6.07f, 10.08f, 6.7f, 10.71f)
            lineTo(11.29f, 15.3f); curveTo(11.68f, 15.69f, 12.31f, 15.69f, 12.7f, 15.3f)
            lineTo(17.29f, 10.71f); curveTo(17.92f, 10.08f, 17.48f, 9f, 16.59f, 9f); close()
            moveTo(5f, 19f); curveTo(5f, 19.55f, 5.45f, 20f, 6f, 20f); lineTo(18f, 20f)
            curveTo(18.55f, 20f, 19f, 19.55f, 19f, 19f)
            curveTo(19f, 18.45f, 18.55f, 18f, 18f, 18f); lineTo(6f, 18f)
            curveTo(5.45f, 18f, 5f, 18.45f, 5f, 19f); close()
        }
    }

    val Close by lazy {
        vec("Close") {
            moveTo(18.3f, 5.71f); curveTo(17.91f, 5.32f, 17.28f, 5.32f, 16.89f, 5.71f)
            lineTo(12f, 10.59f); lineTo(7.11f, 5.7f)
            curveTo(6.72f, 5.31f, 6.09f, 5.31f, 5.7f, 5.7f)
            curveTo(5.31f, 6.09f, 5.31f, 6.72f, 5.7f, 7.11f)
            lineTo(10.59f, 12f); lineTo(5.7f, 16.89f)
            curveTo(5.31f, 17.28f, 5.31f, 17.91f, 5.7f, 18.3f)
            curveTo(6.09f, 18.69f, 6.72f, 18.69f, 7.11f, 18.3f)
            lineTo(12f, 13.41f); lineTo(16.89f, 18.3f)
            curveTo(17.28f, 18.69f, 17.91f, 18.69f, 18.3f, 18.3f)
            curveTo(18.69f, 17.91f, 18.69f, 17.28f, 18.3f, 16.89f)
            lineTo(13.41f, 12f); lineTo(18.3f, 7.11f)
            curveTo(18.68f, 6.73f, 18.68f, 6.09f, 18.3f, 5.71f); close()
        }
    }

    val OpenInNew by lazy {
        vec("OpenInNew") {
            moveTo(18f, 19f); lineTo(6f, 19f); curveTo(5.45f, 19f, 5f, 18.55f, 5f, 18f)
            lineTo(5f, 6f); curveTo(5f, 5.45f, 5.45f, 5f, 6f, 5f); lineTo(11f, 5f)
            curveTo(11.55f, 5f, 12f, 4.55f, 12f, 4f); curveTo(12f, 3.45f, 11.55f, 3f, 11f, 3f)
            lineTo(5f, 3f); curveTo(3.89f, 3f, 3f, 3.9f, 3f, 5f); lineTo(3f, 19f)
            curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f); lineTo(19f, 21f)
            curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f); lineTo(21f, 13f)
            curveTo(21f, 12.45f, 20.55f, 12f, 20f, 12f); curveTo(19.45f, 12f, 19f, 12.45f, 19f, 13f)
            lineTo(19f, 18f); curveTo(19f, 18.55f, 18.55f, 19f, 18f, 19f); close()
            moveTo(14f, 4f); curveTo(14f, 4.55f, 14.45f, 5f, 15f, 5f)
            lineTo(17.59f, 5f); lineTo(8.46f, 14.13f)
            curveTo(8.07f, 14.52f, 8.07f, 15.15f, 8.46f, 15.54f)
            curveTo(8.85f, 15.93f, 9.48f, 15.93f, 9.87f, 15.54f)
            lineTo(19f, 6.41f); lineTo(19f, 9f); curveTo(19f, 9.55f, 19.45f, 10f, 20f, 10f)
            curveTo(20.55f, 10f, 21f, 9.55f, 21f, 9f); lineTo(21f, 4f)
            curveTo(21f, 3.45f, 20.55f, 3f, 20f, 3f); lineTo(15f, 3f)
            curveTo(14.45f, 3f, 14f, 3.45f, 14f, 4f); close()
        }
    }

    val ContentPaste by lazy {
        vec("ContentPaste") {
            moveTo(19f, 2f); lineTo(14.82f, 2f)
            curveTo(14.4f, 0.84f, 13.3f, 0f, 12f, 0f)
            curveTo(10.7f, 0f, 9.6f, 0.84f, 9.18f, 2f); lineTo(5f, 2f)
            curveTo(3.9f, 2f, 3f, 2.9f, 3f, 4f); lineTo(3f, 20f)
            curveTo(3f, 21.1f, 3.9f, 22f, 5f, 22f); lineTo(19f, 22f)
            curveTo(20.1f, 22f, 21f, 21.1f, 21f, 20f); lineTo(21f, 4f)
            curveTo(21f, 2.9f, 20.1f, 2f, 19f, 2f); close()
            moveTo(12f, 2f); curveTo(12.55f, 2f, 13f, 2.45f, 13f, 3f)
            curveTo(13f, 3.55f, 12.55f, 4f, 12f, 4f)
            curveTo(11.45f, 4f, 11f, 3.55f, 11f, 3f)
            curveTo(11f, 2.45f, 11.45f, 2f, 12f, 2f); close()
            moveTo(18f, 20f); lineTo(6f, 20f); curveTo(5.45f, 20f, 5f, 19.55f, 5f, 19f)
            lineTo(5f, 5f); curveTo(5f, 4.45f, 5.45f, 4f, 6f, 4f); lineTo(7f, 4f)
            lineTo(7f, 6f); curveTo(7f, 6.55f, 7.45f, 7f, 8f, 7f); lineTo(16f, 7f)
            curveTo(16.55f, 7f, 17f, 6.55f, 17f, 6f); lineTo(17f, 4f); lineTo(18f, 4f)
            curveTo(18.55f, 4f, 19f, 4.45f, 19f, 5f); lineTo(19f, 19f)
            curveTo(19f, 19.55f, 18.55f, 20f, 18f, 20f); close()
        }
    }

    val Share by lazy {
        vec("Share") {
            moveTo(18f, 16.08f); curveTo(17.24f, 16.08f, 16.56f, 16.38f, 16.04f, 16.85f)
            lineTo(8.91f, 12.7f); curveTo(8.96f, 12.47f, 9f, 12.24f, 9f, 12f)
            curveTo(9f, 11.76f, 8.96f, 11.53f, 8.91f, 11.3f)
            lineTo(15.96f, 7.19f); curveTo(16.5f, 7.69f, 17.21f, 8f, 18f, 8f)
            curveTo(19.66f, 8f, 21f, 6.66f, 21f, 5f)
            curveTo(21f, 3.34f, 19.66f, 2f, 18f, 2f)
            curveTo(16.34f, 2f, 15f, 3.34f, 15f, 5f)
            curveTo(15f, 5.24f, 15.04f, 5.47f, 15.09f, 5.7f)
            lineTo(8.04f, 9.81f); curveTo(7.5f, 9.31f, 6.79f, 9f, 6f, 9f)
            curveTo(4.34f, 9f, 3f, 10.34f, 3f, 12f)
            curveTo(3f, 13.66f, 4.34f, 15f, 6f, 15f)
            curveTo(6.79f, 15f, 7.5f, 14.69f, 8.04f, 14.19f)
            lineTo(15.16f, 18.35f); curveTo(15.11f, 18.56f, 15.08f, 18.78f, 15.08f, 19f)
            curveTo(15.08f, 20.61f, 16.39f, 21.92f, 18f, 21.92f)
            curveTo(19.61f, 21.92f, 20.92f, 20.61f, 20.92f, 19f)
            curveTo(20.92f, 17.39f, 19.61f, 16.08f, 18f, 16.08f); close()
        }
    }

    val Speaker by lazy {
        vec("Speaker") {
            moveTo(17f, 2f); lineTo(7f, 2f); curveTo(5.9f, 2f, 5f, 2.9f, 5f, 4f)
            lineTo(5f, 20f); curveTo(5f, 21.1f, 5.9f, 21.99f, 7f, 21.99f)
            lineTo(17f, 22f); curveTo(18.1f, 22f, 19f, 21.1f, 19f, 20f)
            lineTo(19f, 4f); curveTo(19f, 2.9f, 18.1f, 2f, 17f, 2f); close()
            moveTo(12f, 4f); curveTo(13.1f, 4f, 14f, 4.9f, 14f, 6f)
            curveTo(14f, 7.1f, 13.1f, 8f, 12f, 8f)
            curveTo(10.89f, 8f, 10f, 7.1f, 10f, 6f)
            curveTo(10f, 4.9f, 10.89f, 4f, 12f, 4f); close()
            moveTo(12f, 19f); curveTo(9.79f, 19f, 8f, 17.21f, 8f, 15f)
            curveTo(8f, 12.79f, 9.79f, 11f, 12f, 11f)
            curveTo(14.21f, 11f, 16f, 12.79f, 16f, 15f)
            curveTo(16f, 17.21f, 14.21f, 19f, 12f, 19f); close()
            moveTo(12f, 13f); curveTo(10.9f, 13f, 10f, 13.9f, 10f, 15f)
            curveTo(10f, 16.1f, 10.9f, 17f, 12f, 17f)
            curveTo(13.1f, 17f, 14f, 16.1f, 14f, 15f)
            curveTo(14f, 13.9f, 13.1f, 13f, 12f, 13f); close()
        }
    }

    val Bluetooth by lazy {
        vec("Bluetooth") {
            moveTo(17.71f, 7.71f); lineTo(12f, 2f); lineTo(11f, 2f)
            lineTo(11f, 9.59f); lineTo(6.41f, 5f); lineTo(5f, 6.41f)
            lineTo(10.59f, 12f); lineTo(5f, 17.59f); lineTo(6.41f, 19f)
            lineTo(11f, 14.41f); lineTo(11f, 22f); lineTo(12f, 22f)
            lineTo(17.71f, 16.29f); lineTo(13.41f, 12f); lineTo(17.71f, 7.71f); close()
            moveTo(13f, 5.83f); lineTo(14.88f, 7.71f); lineTo(13f, 9.59f); lineTo(13f, 5.83f); close()
            moveTo(14.88f, 16.29f); lineTo(13f, 18.17f); lineTo(13f, 14.41f); lineTo(14.88f, 16.29f); close()
        }
    }

    val Headphones by lazy {
        vec("Headphones") {
            moveTo(12f, 3f); curveTo(7.03f, 3f, 3f, 7.03f, 3f, 12f)
            lineTo(3f, 19f); curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f)
            lineTo(9f, 21f); lineTo(9f, 13f); lineTo(5f, 13f); lineTo(5f, 12f)
            curveTo(5f, 8.13f, 8.13f, 5f, 12f, 5f)
            curveTo(15.87f, 5f, 19f, 8.13f, 19f, 12f)
            lineTo(19f, 13f); lineTo(15f, 13f); lineTo(15f, 21f)
            lineTo(19f, 21f); curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f)
            lineTo(21f, 12f); curveTo(21f, 7.03f, 16.97f, 3f, 12f, 3f); close()
        }
    }

    val Timer by lazy {
        vec("Timer") {
            moveTo(9f, 1f); lineTo(15f, 1f); lineTo(15f, 3f); lineTo(9f, 3f); close()
            moveTo(11f, 8f); lineTo(13f, 8f); lineTo(13f, 14f); lineTo(11f, 14f); close()
            moveTo(19.03f, 7.39f); lineTo(20.45f, 5.97f)
            curveTo(20.02f, 5.46f, 19.55f, 4.98f, 19.04f, 4.56f)
            lineTo(17.62f, 5.98f); curveTo(16.07f, 4.74f, 14.12f, 4f, 12f, 4f)
            curveTo(7.03f, 4f, 3f, 8.03f, 3f, 13f)
            curveTo(3f, 17.97f, 7.02f, 22f, 12f, 22f)
            curveTo(16.98f, 22f, 21f, 17.97f, 21f, 13f)
            curveTo(21f, 10.88f, 20.26f, 8.93f, 19.03f, 7.39f); close()
            moveTo(12f, 20f); curveTo(8.13f, 20f, 5f, 16.87f, 5f, 13f)
            curveTo(5f, 9.13f, 8.13f, 6f, 12f, 6f)
            curveTo(15.87f, 6f, 19f, 9.13f, 19f, 13f)
            curveTo(19f, 16.87f, 15.87f, 20f, 12f, 20f); close()
        }
    }

    val Lock by lazy {
        vec("Lock") {
            moveTo(18f, 8f); lineTo(17f, 8f); lineTo(17f, 6f)
            curveTo(17f, 3.24f, 14.76f, 1f, 12f, 1f)
            curveTo(9.24f, 1f, 7f, 3.24f, 7f, 6f); lineTo(7f, 8f); lineTo(6f, 8f)
            curveTo(4.9f, 8f, 4f, 8.9f, 4f, 10f); lineTo(4f, 20f)
            curveTo(4f, 21.1f, 4.9f, 22f, 6f, 22f); lineTo(18f, 22f)
            curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f); lineTo(20f, 10f)
            curveTo(20f, 8.9f, 19.1f, 8f, 18f, 8f); close()
            moveTo(12f, 17f); curveTo(10.9f, 17f, 10f, 16.1f, 10f, 15f)
            curveTo(10f, 13.9f, 10.9f, 13f, 12f, 13f)
            curveTo(13.1f, 13f, 14f, 13.9f, 14f, 15f)
            curveTo(14f, 16.1f, 13.1f, 17f, 12f, 17f); close()
            moveTo(15.1f, 8f); lineTo(8.9f, 8f); lineTo(8.9f, 6f)
            curveTo(8.9f, 4.29f, 10.29f, 2.9f, 12f, 2.9f)
            curveTo(13.71f, 2.9f, 15.1f, 4.29f, 15.1f, 6f); lineTo(15.1f, 8f); close()
        }
    }

    val LockOpen by lazy {
        vec("LockOpen") {
            moveTo(12f, 17f); curveTo(13.1f, 17f, 14f, 16.1f, 14f, 15f)
            curveTo(14f, 13.9f, 13.1f, 13f, 12f, 13f)
            curveTo(10.9f, 13f, 10f, 13.9f, 10f, 15f)
            curveTo(10f, 16.1f, 10.9f, 17f, 12f, 17f); close()
            moveTo(18f, 8f); lineTo(17f, 8f); lineTo(17f, 6f)
            curveTo(17f, 3.24f, 14.76f, 1f, 12f, 1f)
            curveTo(9.72f, 1f, 7.81f, 2.52f, 7.21f, 4.6f)
            lineTo(9.13f, 5.15f); curveTo(9.5f, 3.85f, 10.64f, 2.9f, 12f, 2.9f)
            curveTo(13.66f, 2.9f, 15f, 4.24f, 15f, 5.9f); lineTo(15f, 8f); lineTo(6f, 8f)
            curveTo(4.9f, 8f, 4f, 8.9f, 4f, 10f); lineTo(4f, 20f)
            curveTo(4f, 21.1f, 4.9f, 22f, 6f, 22f); lineTo(18f, 22f)
            curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f); lineTo(20f, 10f)
            curveTo(20f, 8.9f, 19.1f, 8f, 18f, 8f); close()
            moveTo(18f, 20f); lineTo(6f, 20f); lineTo(6f, 10f); lineTo(18f, 10f); lineTo(18f, 20f); close()
        }
    }

    val Info by lazy {
        vec("Info") {
            moveTo(12f, 2f); curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
            curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
            curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
            curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f); close()
            moveTo(13f, 17f); lineTo(11f, 17f); lineTo(11f, 11f); lineTo(13f, 11f); lineTo(13f, 17f); close()
            moveTo(13f, 9f); lineTo(11f, 9f); lineTo(11f, 7f); lineTo(13f, 7f); lineTo(13f, 9f); close()
        }
    }

    val Sort by lazy {
        vec("Sort", autoMirror = true) {
            moveTo(3f, 18f); lineTo(9f, 18f); lineTo(9f, 16f); lineTo(3f, 16f); lineTo(3f, 18f); close()
            moveTo(3f, 6f); lineTo(3f, 8f); lineTo(21f, 8f); lineTo(21f, 6f); lineTo(3f, 6f); close()
            moveTo(3f, 13f); lineTo(15f, 13f); lineTo(15f, 11f); lineTo(3f, 11f); lineTo(3f, 13f); close()
        }
    }

    val Tune by lazy {
        vec("Tune") {
            moveTo(3f, 17f); lineTo(3f, 19f); lineTo(9f, 19f); lineTo(9f, 17f); lineTo(3f, 17f); close()
            moveTo(3f, 5f); lineTo(3f, 7f); lineTo(13f, 7f); lineTo(13f, 5f); lineTo(3f, 5f); close()
            moveTo(13f, 21f); lineTo(13f, 19f); lineTo(21f, 19f); lineTo(21f, 17f)
            lineTo(13f, 17f); lineTo(13f, 15f); lineTo(11f, 15f); lineTo(11f, 21f); lineTo(13f, 21f); close()
            moveTo(7f, 9f); lineTo(7f, 11f); lineTo(3f, 11f); lineTo(3f, 13f)
            lineTo(7f, 13f); lineTo(7f, 15f); lineTo(9f, 15f); lineTo(9f, 9f); lineTo(7f, 9f); close()
            moveTo(21f, 13f); lineTo(21f, 11f); lineTo(11f, 11f); lineTo(11f, 13f); lineTo(21f, 13f); close()
            moveTo(15f, 9f); lineTo(17f, 9f); lineTo(17f, 7f); lineTo(21f, 7f)
            lineTo(21f, 5f); lineTo(17f, 5f); lineTo(17f, 3f); lineTo(15f, 3f); lineTo(15f, 9f); close()
        }
    }

    val Audiotrack by lazy {
        vec("Audiotrack") {
            moveTo(12f, 3f); lineTo(12f, 13.55f)
            curveTo(11.41f, 13.21f, 10.73f, 13f, 10f, 13f)
            curveTo(7.79f, 13f, 6f, 14.79f, 6f, 17f)
            curveTo(6f, 19.21f, 7.79f, 21f, 10f, 21f)
            curveTo(12.21f, 21f, 14f, 19.21f, 14f, 17f)
            lineTo(14f, 7f); lineTo(18f, 7f); lineTo(18f, 3f); lineTo(12f, 3f); close()
        }
    }

    val Backspace by lazy {
        vec("Backspace", autoMirror = true) {
            moveTo(22f, 3f); lineTo(7f, 3f); curveTo(6.31f, 3f, 5.77f, 3.35f, 5.41f, 3.88f)
            lineTo(0f, 12f); lineTo(5.41f, 20.11f)
            curveTo(5.77f, 20.64f, 6.31f, 21f, 7f, 21f); lineTo(22f, 21f)
            curveTo(23.1f, 21f, 24f, 20.1f, 24f, 19f); lineTo(24f, 5f)
            curveTo(24f, 3.9f, 23.1f, 3f, 22f, 3f); close()
            moveTo(19f, 15.59f); lineTo(17.59f, 17f); lineTo(14f, 13.41f)
            lineTo(10.41f, 17f); lineTo(9f, 15.59f); lineTo(12.59f, 12f)
            lineTo(9f, 8.41f); lineTo(10.41f, 7f); lineTo(14f, 10.59f)
            lineTo(17.59f, 7f); lineTo(19f, 8.41f); lineTo(15.41f, 12f)
            lineTo(19f, 15.59f); close()
        }
    }

    val MoreVert by lazy {
        vec("MoreVert") {
            moveTo(12f, 8f); curveTo(13.1f, 8f, 14f, 7.1f, 14f, 6f)
            curveTo(14f, 4.9f, 13.1f, 4f, 12f, 4f)
            curveTo(10.9f, 4f, 10f, 4.9f, 10f, 6f)
            curveTo(10f, 7.1f, 10.9f, 8f, 12f, 8f); close()
            moveTo(12f, 10f); curveTo(10.9f, 10f, 10f, 10.9f, 10f, 12f)
            curveTo(10f, 13.1f, 10.9f, 14f, 12f, 14f)
            curveTo(13.1f, 14f, 14f, 13.1f, 14f, 12f)
            curveTo(14f, 10.9f, 13.1f, 10f, 12f, 10f); close()
            moveTo(12f, 16f); curveTo(10.9f, 16f, 10f, 16.9f, 10f, 18f)
            curveTo(10f, 19.1f, 10.9f, 20f, 12f, 20f)
            curveTo(13.1f, 20f, 14f, 19.1f, 14f, 18f)
            curveTo(14f, 16.9f, 13.1f, 16f, 12f, 16f); close()
        }
    }

    val Palette by lazy {
        vec("Palette") {
            moveTo(12f, 3f)
            curveTo(7.03f, 3f, 3f, 6.81f, 3f, 11.5f)
            curveTo(3f, 15.09f, 5.91f, 18f, 9.5f, 18f)
            lineTo(11.1f, 18f)
            curveTo(11.65f, 18f, 12.1f, 18.45f, 12.1f, 19f)
            curveTo(12.1f, 19.25f, 12f, 19.5f, 11.83f, 19.68f)
            curveTo(11.67f, 19.86f, 11.58f, 20.11f, 11.58f, 20.38f)
            curveTo(11.58f, 20.93f, 12.03f, 21.38f, 12.58f, 21.38f)
            lineTo(13.5f, 21.38f)
            curveTo(18.19f, 21.38f, 21f, 17.56f, 21f, 12.5f)
            curveTo(21f, 7.25f, 16.97f, 3f, 12f, 3f); close()
            moveTo(7.5f, 12f); curveTo(6.67f, 12f, 6f, 11.33f, 6f, 10.5f)
            curveTo(6f, 9.67f, 6.67f, 9f, 7.5f, 9f); curveTo(8.33f, 9f, 9f, 9.67f, 9f, 10.5f)
            curveTo(9f, 11.33f, 8.33f, 12f, 7.5f, 12f); close()
            moveTo(10.5f, 8f); curveTo(9.67f, 8f, 9f, 7.33f, 9f, 6.5f)
            curveTo(9f, 5.67f, 9.67f, 5f, 10.5f, 5f); curveTo(11.33f, 5f, 12f, 5.67f, 12f, 6.5f)
            curveTo(12f, 7.33f, 11.33f, 8f, 10.5f, 8f); close()
            moveTo(15.5f, 8f); curveTo(14.67f, 8f, 14f, 7.33f, 14f, 6.5f)
            curveTo(14f, 5.67f, 14.67f, 5f, 15.5f, 5f); curveTo(16.33f, 5f, 17f, 5.67f, 17f, 6.5f)
            curveTo(17f, 7.33f, 16.33f, 8f, 15.5f, 8f); close()
            moveTo(17.5f, 12f); curveTo(16.67f, 12f, 16f, 11.33f, 16f, 10.5f)
            curveTo(16f, 9.67f, 16.67f, 9f, 17.5f, 9f); curveTo(18.33f, 9f, 19f, 9.67f, 19f, 10.5f)
            curveTo(19f, 11.33f, 18.33f, 12f, 17.5f, 12f); close()
        }
    }

    val Wallpaper by lazy {
        vec("Wallpaper") {
            moveTo(21f, 19f); lineTo(21f, 5f); curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f)
            lineTo(5f, 3f); curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f)
            lineTo(3f, 19f); curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f)
            lineTo(19f, 21f); curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f); close()
            moveTo(8.5f, 13.5f); lineTo(11f, 16.51f); lineTo(14.5f, 12f)
            lineTo(19f, 18f); lineTo(5f, 18f); lineTo(8.5f, 13.5f); close()
        }
    }

    val HelpOutline by lazy {
        vec("HelpOutline") {
            moveTo(11f, 18f); lineTo(13f, 18f); lineTo(13f, 16f); lineTo(11f, 16f); close()
            moveTo(12f, 2f); curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
            curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
            curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
            curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f); close()
            moveTo(12f, 20f); curveTo(7.59f, 20f, 4f, 16.41f, 4f, 12f)
            curveTo(4f, 7.59f, 7.59f, 4f, 12f, 4f)
            curveTo(16.41f, 4f, 20f, 7.59f, 20f, 12f)
            curveTo(20f, 16.41f, 16.41f, 20f, 12f, 20f); close()
            moveTo(12f, 6f); curveTo(9.79f, 6f, 8f, 7.79f, 8f, 10f); lineTo(10f, 10f)
            curveTo(10f, 8.9f, 10.9f, 8f, 12f, 8f)
            curveTo(13.1f, 8f, 14f, 8.9f, 14f, 10f)
            curveTo(14f, 12f, 11f, 11.75f, 11f, 15f); lineTo(13f, 15f)
            curveTo(13f, 12.75f, 16f, 12.5f, 16f, 10f)
            curveTo(16f, 7.79f, 14.21f, 6f, 12f, 6f); close()
        }
    }

    val Fingerprint by lazy {
        vec("Fingerprint") {
            moveTo(17.81f, 4.47f); curveTo(17.6f, 4.47f, 17.4f, 4.4f, 17.24f, 4.29f)
            curveTo(15.63f, 3.22f, 13.86f, 2.68f, 12f, 2.68f)
            curveTo(10.14f, 2.68f, 8.37f, 3.22f, 6.76f, 4.29f)
            curveTo(6.3f, 4.6f, 5.68f, 4.47f, 5.38f, 4.01f)
            curveTo(5.07f, 3.55f, 5.2f, 2.93f, 5.66f, 2.63f)
            curveTo(7.58f, 1.35f, 9.72f, 0.7f, 12f, 0.7f)
            curveTo(14.28f, 0.7f, 16.42f, 1.35f, 18.34f, 2.63f)
            curveTo(18.8f, 2.93f, 18.93f, 3.55f, 18.62f, 4.01f)
            curveTo(18.43f, 4.3f, 18.12f, 4.47f, 17.81f, 4.47f); close()
            moveTo(3.5f, 9.72f); curveTo(3.31f, 9.72f, 3.12f, 9.66f, 2.96f, 9.54f)
            curveTo(2.53f, 9.21f, 2.45f, 8.59f, 2.78f, 8.16f)
            curveTo(4.92f, 5.36f, 8.35f, 3.74f, 12f, 3.74f)
            curveTo(15.65f, 3.74f, 19.08f, 5.36f, 21.22f, 8.16f)
            curveTo(21.55f, 8.59f, 21.47f, 9.21f, 21.04f, 9.54f)
            curveTo(20.61f, 9.87f, 19.99f, 9.79f, 19.66f, 9.36f)
            curveTo(17.91f, 7.06f, 15.05f, 5.71f, 12f, 5.71f)
            curveTo(8.95f, 5.71f, 6.09f, 7.06f, 4.34f, 9.36f)
            curveTo(4.14f, 9.6f, 3.82f, 9.72f, 3.5f, 9.72f); close()
            moveTo(9.75f, 21.79f); curveTo(9.49f, 21.79f, 9.23f, 21.69f, 9.03f, 21.49f)
            curveTo(7.49f, 19.94f, 6.64f, 17.87f, 6.64f, 15.67f)
            curveTo(6.64f, 12.71f, 9.04f, 10.3f, 12f, 10.3f)
            curveTo(14.96f, 10.3f, 17.36f, 12.71f, 17.36f, 15.67f)
            curveTo(17.36f, 16.22f, 16.92f, 16.66f, 16.37f, 16.66f)
            curveTo(15.82f, 16.66f, 15.38f, 16.22f, 15.38f, 15.67f)
            curveTo(15.38f, 13.8f, 13.86f, 12.28f, 12f, 12.28f)
            curveTo(10.14f, 12.28f, 8.62f, 13.8f, 8.62f, 15.67f)
            curveTo(8.62f, 17.34f, 9.27f, 18.91f, 10.45f, 20.09f)
            curveTo(10.84f, 20.48f, 10.84f, 21.11f, 10.45f, 21.49f)
            curveTo(10.26f, 21.69f, 10f, 21.79f, 9.75f, 21.79f); close()
            moveTo(14.21f, 20.98f); curveTo(11.9f, 20.98f, 10.02f, 19.1f, 10.02f, 16.79f)
            curveTo(10.02f, 15.7f, 10.91f, 14.81f, 12f, 14.81f)
            curveTo(13.09f, 14.81f, 13.98f, 15.7f, 13.98f, 16.79f)
            curveTo(13.98f, 17.6f, 14.64f, 18.26f, 15.45f, 18.26f)
            curveTo(16.26f, 18.26f, 16.92f, 17.6f, 16.92f, 16.79f)
            curveTo(16.92f, 14.08f, 14.71f, 11.87f, 12f, 11.87f)
            curveTo(9.29f, 11.87f, 7.08f, 14.08f, 7.08f, 16.79f)
            curveTo(7.08f, 17.34f, 6.64f, 17.78f, 6.09f, 17.78f)
            curveTo(5.54f, 17.78f, 5.1f, 17.34f, 5.1f, 16.79f)
            curveTo(5.1f, 12.99f, 8.2f, 9.89f, 12f, 9.89f)
            curveTo(15.8f, 9.89f, 18.9f, 12.99f, 18.9f, 16.79f)
            curveTo(18.9f, 18.69f, 17.35f, 20.24f, 15.45f, 20.24f)
            curveTo(15.04f, 20.24f, 14.62f, 20.98f, 14.21f, 20.98f); close()
        }
    }

    val PatternGrid by lazy {
        vec("PatternGrid") {
            // 3x3 circles representing a pattern lock pad
            val coords = listOf(5.5f, 12f, 18.5f)
            for (y in coords) {
                for (x in coords) {
                    moveTo(x - 1.7f, y)
                    curveTo(x - 1.7f, y - 0.94f, x - 0.94f, y - 1.7f, x, y - 1.7f)
                    curveTo(x + 0.94f, y - 1.7f, x + 1.7f, y - 0.94f, x + 1.7f, y)
                    curveTo(x + 1.7f, y + 0.94f, x + 0.94f, y + 1.7f, x, y + 1.7f)
                    curveTo(x - 0.94f, y + 1.7f, x - 1.7f, y + 0.94f, x - 1.7f, y)
                    close()
                }
            }
        }
    }

    val Key by lazy {
        vec("Key") {
            moveTo(12.65f, 10f); curveTo(11.83f, 7.67f, 9.61f, 6f, 7f, 6f)
            curveTo(3.69f, 6f, 1f, 8.69f, 1f, 12f)
            curveTo(1f, 15.31f, 3.69f, 18f, 7f, 18f)
            curveTo(9.61f, 18f, 11.83f, 16.33f, 12.65f, 14f)
            lineTo(17f, 14f); lineTo(17f, 18f); lineTo(21f, 18f)
            lineTo(21f, 14f); lineTo(23f, 14f); lineTo(23f, 10f)
            lineTo(12.65f, 10f); close()
            moveTo(7f, 14f); curveTo(5.9f, 14f, 5f, 13.1f, 5f, 12f)
            curveTo(5f, 10.9f, 5.9f, 10f, 7f, 10f)
            curveTo(8.1f, 10f, 9f, 10.9f, 9f, 12f)
            curveTo(9f, 13.1f, 8.1f, 14f, 7f, 14f); close()
        }
    }

    val Visibility by lazy {
        vec("Visibility") {
            moveTo(12f, 4.5f); curveTo(7f, 4.5f, 2.73f, 7.61f, 1f, 12f)
            curveTo(2.73f, 16.39f, 7f, 19.5f, 12f, 19.5f)
            curveTo(17f, 19.5f, 21.27f, 16.39f, 23f, 12f)
            curveTo(21.27f, 7.61f, 17f, 4.5f, 12f, 4.5f); close()
            moveTo(12f, 17f); curveTo(9.24f, 17f, 7f, 14.76f, 7f, 12f)
            curveTo(7f, 9.24f, 9.24f, 7f, 12f, 7f)
            curveTo(14.76f, 7f, 17f, 9.24f, 17f, 12f)
            curveTo(17f, 14.76f, 14.76f, 17f, 12f, 17f); close()
            moveTo(12f, 9f); curveTo(10.34f, 9f, 9f, 10.34f, 9f, 12f)
            curveTo(9f, 13.66f, 10.34f, 15f, 12f, 15f)
            curveTo(13.66f, 15f, 15f, 13.66f, 15f, 12f)
            curveTo(15f, 10.34f, 13.66f, 9f, 12f, 9f); close()
        }
    }

    val VisibilityOff by lazy {
        vec("VisibilityOff") {
            moveTo(12f, 7f); curveTo(14.76f, 7f, 17f, 9.24f, 17f, 12f)
            curveTo(17f, 12.65f, 16.87f, 13.26f, 16.64f, 13.83f)
            lineTo(19.56f, 16.75f); curveTo(21.07f, 15.49f, 22.26f, 13.86f, 22.99f, 12f)
            curveTo(21.26f, 7.61f, 16.99f, 4.5f, 11.99f, 4.5f)
            curveTo(10.59f, 4.5f, 9.25f, 4.75f, 8.01f, 5.2f)
            lineTo(10.17f, 7.36f); curveTo(10.74f, 7.13f, 11.35f, 7f, 12f, 7f); close()
            moveTo(2f, 4.27f); lineTo(4.28f, 6.55f); lineTo(4.74f, 7.01f)
            curveTo(3.08f, 8.3f, 1.78f, 10.02f, 1f, 12f)
            curveTo(2.73f, 16.39f, 7f, 19.5f, 12f, 19.5f)
            curveTo(13.55f, 19.5f, 15.03f, 19.2f, 16.38f, 18.66f)
            lineTo(16.8f, 19.08f); lineTo(19.73f, 22f); lineTo(21f, 20.73f)
            lineTo(3.27f, 3f); lineTo(2f, 4.27f); close()
        }
    }

    val TouchLock by lazy {
        vec("TouchLock") {
            moveTo(18f, 8f); lineTo(17f, 8f); lineTo(17f, 6f)
            curveTo(17f, 3.24f, 14.76f, 1f, 12f, 1f)
            curveTo(9.24f, 1f, 7f, 3.24f, 7f, 6f); lineTo(7f, 8f); lineTo(6f, 8f)
            curveTo(4.9f, 8f, 4f, 8.9f, 4f, 10f); lineTo(4f, 20f)
            curveTo(4f, 21.1f, 4.9f, 22f, 6f, 22f); lineTo(18f, 22f)
            curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f); lineTo(20f, 10f)
            curveTo(20f, 8.9f, 19.1f, 8f, 18f, 8f); close()
            moveTo(9f, 6f); curveTo(9f, 4.34f, 10.34f, 3f, 12f, 3f)
            curveTo(13.66f, 3f, 15f, 4.34f, 15f, 6f); lineTo(15f, 8f); lineTo(9f, 8f); close()
            moveTo(12f, 12f); curveTo(13.1f, 12f, 14f, 12.9f, 14f, 14f)
            lineTo(14f, 17f); curveTo(14f, 18.1f, 13.1f, 19f, 12f, 19f)
            curveTo(10.9f, 19f, 10f, 18.1f, 10f, 17f); lineTo(10f, 14f)
            curveTo(10f, 12.9f, 10.9f, 12f, 12f, 12f); close()
        }
    }

    val GraphicEq by lazy {
        vec("GraphicEq") {
            moveTo(7f, 18f); lineTo(9f, 18f); lineTo(9f, 6f); lineTo(7f, 6f); lineTo(7f, 18f); close()
            moveTo(11f, 22f); lineTo(13f, 22f); lineTo(13f, 2f); lineTo(11f, 2f); lineTo(11f, 22f); close()
            moveTo(3f, 14f); lineTo(5f, 14f); lineTo(5f, 10f); lineTo(3f, 10f); lineTo(3f, 14f); close()
            moveTo(15f, 18f); lineTo(17f, 18f); lineTo(17f, 6f); lineTo(15f, 6f); lineTo(15f, 18f); close()
            moveTo(19f, 10f); lineTo(19f, 14f); lineTo(21f, 14f); lineTo(21f, 10f); lineTo(19f, 10f); close()
        }
    }

    val Edit by lazy {
        vec("Edit") {
            moveTo(3f, 17.25f); lineTo(3f, 21f); lineTo(6.75f, 21f)
            lineTo(17.81f, 9.94f); lineTo(14.06f, 6.19f); lineTo(3f, 17.25f); close()
            moveTo(20.71f, 7.04f)
            curveTo(21.1f, 6.65f, 21.1f, 6.02f, 20.71f, 5.63f)
            lineTo(18.37f, 3.29f)
            curveTo(17.98f, 2.9f, 17.35f, 2.9f, 16.96f, 3.29f)
            lineTo(15.13f, 5.12f); lineTo(18.88f, 8.87f); lineTo(20.71f, 7.04f); close()
        }
    }

    val CheckCircle by lazy {
        vec("CheckCircle") {
            moveTo(12f, 2f)
            curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
            curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
            curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
            curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f); close()
            moveTo(10f, 17f); lineTo(5f, 12f); lineTo(6.41f, 10.59f)
            lineTo(10f, 14.17f); lineTo(17.59f, 6.58f); lineTo(19f, 8f)
            lineTo(10f, 17f); close()
        }
    }

    val RadioButtonUnchecked by lazy {
        vec("RadioButtonUnchecked") {
            moveTo(12f, 2f)
            curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
            curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
            curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
            curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f); close()
            moveTo(12f, 20f)
            curveTo(7.58f, 20f, 4f, 16.42f, 4f, 12f)
            curveTo(4f, 7.58f, 7.58f, 4f, 12f, 4f)
            curveTo(16.42f, 4f, 20f, 7.58f, 20f, 12f)
            curveTo(20f, 16.42f, 16.42f, 20f, 12f, 20f); close()
        }
    }

    val SelectAll by lazy {
        vec("SelectAll") {
            moveTo(18f, 7f); lineTo(16.59f, 5.59f); lineTo(10.25f, 11.93f)
            lineTo(7.41f, 9.09f); lineTo(6f, 10.5f); lineTo(10.25f, 14.75f); close()
            moveTo(22.24f, 5.59f); lineTo(11.66f, 16.17f); lineTo(7.48f, 12f)
            lineTo(6.07f, 13.41f); lineTo(11.66f, 19f); lineTo(23.66f, 7f); close()
            moveTo(0.41f, 13.41f); lineTo(6f, 19f); lineTo(7.41f, 17.59f)
            lineTo(1.83f, 12f); lineTo(0.41f, 13.41f); close()
        }
    }

    val ChevronRight by lazy {
        vec("ChevronRight", autoMirror = true) {
            moveTo(9.29f, 6.71f); curveTo(8.9f, 7.1f, 8.9f, 7.73f, 9.29f, 8.12f)
            lineTo(13.17f, 12f); lineTo(9.29f, 15.88f)
            curveTo(8.9f, 16.27f, 8.9f, 16.9f, 9.29f, 17.29f)
            curveTo(9.68f, 17.68f, 10.31f, 17.68f, 10.7f, 17.29f)
            lineTo(15.29f, 12.7f); curveTo(15.68f, 12.31f, 15.68f, 11.68f, 15.29f, 11.29f)
            lineTo(10.7f, 6.7f); curveTo(10.32f, 6.32f, 9.68f, 6.32f, 9.29f, 6.71f); close()
        }
    }

    val Contrast by lazy {
        vec("Contrast") {
            moveTo(12f, 2f)
            curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
            curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
            curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
            curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f); close()
            moveTo(12f, 20f)
            lineTo(12f, 4f)
            curveTo(16.41f, 4f, 20f, 7.59f, 20f, 12f)
            curveTo(20f, 16.41f, 16.41f, 20f, 12f, 20f); close()
        }
    }

    val Sparkles by lazy {
        vec("Sparkles") {
            moveTo(19f, 9f); lineTo(20.25f, 6.25f); lineTo(23f, 5f); lineTo(20.25f, 3.75f)
            lineTo(19f, 1f); lineTo(17.75f, 3.75f); lineTo(15f, 5f); lineTo(17.75f, 6.25f); close()
            moveTo(11.5f, 9.5f); lineTo(9f, 4f); lineTo(6.5f, 9.5f); lineTo(1f, 12f)
            lineTo(6.5f, 14.5f); lineTo(9f, 20f); lineTo(11.5f, 14.5f); lineTo(17f, 12f); close()
            moveTo(19f, 15f); lineTo(17.75f, 17.75f); lineTo(15f, 19f); lineTo(17.75f, 20.25f)
            lineTo(19f, 23f); lineTo(20.25f, 20.25f); lineTo(23f, 19f); lineTo(20.25f, 17.75f); close()
        }
    }

    val GridView by lazy {
        vec("GridView") {
            moveTo(4f, 4f); lineTo(10.5f, 4f); lineTo(10.5f, 10.5f); lineTo(4f, 10.5f); close()
            moveTo(13.5f, 4f); lineTo(20f, 4f); lineTo(20f, 10.5f); lineTo(13.5f, 10.5f); close()
            moveTo(4f, 13.5f); lineTo(10.5f, 13.5f); lineTo(10.5f, 20f); lineTo(4f, 20f); close()
            moveTo(13.5f, 13.5f); lineTo(20f, 13.5f); lineTo(20f, 20f); lineTo(13.5f, 20f); close()
        }
    }

    val InfoOutline by lazy {
        vec("InfoOutline") {
            moveTo(11f, 7f); lineTo(13f, 7f); lineTo(13f, 9f); lineTo(11f, 9f); close()
            moveTo(11f, 11f); lineTo(13f, 11f); lineTo(13f, 17f); lineTo(11f, 17f); close()
            moveTo(12f, 2f); curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
            curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
            curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
            curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f); close()
            moveTo(12f, 20f); curveTo(7.59f, 20f, 4f, 16.41f, 4f, 12f)
            curveTo(4f, 7.59f, 7.59f, 4f, 12f, 4f)
            curveTo(16.41f, 4f, 20f, 7.59f, 20f, 12f)
            curveTo(20f, 16.41f, 16.41f, 20f, 12f, 20f); close()
        }
    }

    val SystemUpdate by lazy {
        vec("SystemUpdate") {
            moveTo(12f, 2f); curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
            curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
            curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
            curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f); close()
            moveTo(12f, 20f); curveTo(7.59f, 20f, 4f, 16.41f, 4f, 12f)
            curveTo(4f, 7.59f, 7.59f, 4f, 12f, 4f)
            curveTo(16.41f, 4f, 20f, 7.59f, 20f, 12f)
            curveTo(20f, 16.41f, 16.41f, 20f, 12f, 20f); close()
            moveTo(13f, 12f); lineTo(16f, 12f); lineTo(12f, 8f); lineTo(8f, 12f)
            lineTo(11f, 12f); lineTo(11f, 16f); lineTo(13f, 16f); close()
        }
    }

    val Swipe by lazy {
        vec("Swipe") {
            moveTo(7f, 15f); lineTo(2.5f, 10.5f); lineTo(7f, 6f); lineTo(8.41f, 7.41f)
            lineTo(6.33f, 9.5f); lineTo(17.67f, 9.5f); lineTo(15.59f, 7.41f); lineTo(17f, 6f)
            lineTo(21.5f, 10.5f); lineTo(17f, 15f); lineTo(15.59f, 13.59f)
            lineTo(17.67f, 11.5f); lineTo(6.33f, 11.5f); lineTo(8.41f, 13.59f); close()
            moveTo(6f, 17f); lineTo(18f, 17f); lineTo(18f, 19f); lineTo(6f, 19f); close()
        }
    }

    val Facebook by lazy {
        vec("Facebook") {
            moveTo(22f, 12f)
            curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f)
            curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
            curveTo(2f, 16.84f, 5.44f, 20.87f, 10f, 21.8f)
            lineTo(10f, 15f)
            lineTo(8f, 15f)
            lineTo(8f, 12f)
            lineTo(10f, 12f)
            lineTo(10f, 9.5f)
            curveTo(10f, 7.57f, 11.57f, 6f, 13.5f, 6f)
            lineTo(16f, 6f)
            lineTo(16f, 9f)
            lineTo(14f, 9f)
            curveTo(13.45f, 9f, 13f, 9.45f, 13f, 10f)
            lineTo(13f, 12f)
            lineTo(16f, 12f)
            lineTo(15.5f, 15f)
            lineTo(13f, 15f)
            lineTo(13f, 21.95f)
            curveTo(18.05f, 21.45f, 22f, 17.19f, 22f, 12f)
            close()
        }
    }

    val Gmail by lazy {
        vec("Gmail") {
            moveTo(20f, 4f); lineTo(4f, 4f)
            curveTo(2.9f, 4f, 2f, 4.9f, 2f, 6f)
            lineTo(2f, 18f)
            curveTo(2f, 19.1f, 2.9f, 20f, 4f, 20f)
            lineTo(20f, 20f)
            curveTo(21.1f, 20f, 22f, 19.1f, 22f, 18f)
            lineTo(22f, 6f)
            curveTo(22f, 4.9f, 21.1f, 4f, 20f, 4f); close()
            moveTo(20f, 18f); lineTo(18f, 18f); lineTo(18f, 9.2f)
            lineTo(12f, 13.5f); lineTo(6f, 9.2f); lineTo(6f, 18f)
            lineTo(4f, 18f); lineTo(4f, 6f); lineTo(5.2f, 6f)
            lineTo(12f, 11.25f); lineTo(18.8f, 6f); lineTo(20f, 6f)
            lineTo(20f, 18f); close()
        }
    }

    val Clock by lazy {
        vecStroke("Clock") {
            moveTo(12f, 2f)
            curveTo(17.52f, 2f, 22f, 6.48f, 22f, 12f)
            curveTo(22f, 17.52f, 17.52f, 22f, 12f, 22f)
            curveTo(6.48f, 22f, 2f, 17.52f, 2f, 12f)
            curveTo(2f, 6.48f, 6.48f, 2f, 12f, 2f); close()
            moveTo(12f, 6f); lineTo(12f, 12f); lineTo(16f, 14f)
        }
    }

    val Tv by lazy {
        vecStroke("Tv") {
            moveTo(4f, 7f); lineTo(20f, 7f)
            curveTo(21.1f, 7f, 22f, 7.9f, 22f, 9f)
            lineTo(22f, 18f)
            curveTo(22f, 19.1f, 21.1f, 20f, 20f, 20f)
            lineTo(4f, 20f)
            curveTo(2.9f, 20f, 2f, 19.1f, 2f, 18f)
            lineTo(2f, 9f)
            curveTo(2f, 7.9f, 2.9f, 7f, 4f, 7f); close()
            moveTo(8f, 3f); lineTo(12f, 7f); lineTo(16f, 3f)
        }
    }

    val Radio by lazy {
        vecStroke("Radio") {
            moveTo(4.9f, 19.1f)
            curveTo(1f, 15.2f, 1f, 8.8f, 4.9f, 4.9f)
            moveTo(7.8f, 16.2f)
            curveTo(5.4f, 13.9f, 5.4f, 10.1f, 7.8f, 7.8f)
            moveTo(16.2f, 7.8f)
            curveTo(18.6f, 10.1f, 18.6f, 13.9f, 16.2f, 16.2f)
            moveTo(19.1f, 4.9f)
            curveTo(23f, 8.8f, 23f, 15.2f, 19.1f, 19.1f)
            moveTo(12f, 10.5f)
            curveTo(12.83f, 10.5f, 13.5f, 11.17f, 13.5f, 12f)
            curveTo(13.5f, 12.83f, 12.83f, 13.5f, 12f, 13.5f)
            curveTo(11.17f, 13.5f, 10.5f, 12.83f, 10.5f, 12f)
            curveTo(10.5f, 11.17f, 11.17f, 10.5f, 12f, 10.5f); close()
        }
    }

    val SpeedGauge by lazy {
        vecStroke("SpeedGauge") {
            moveTo(12f, 14f); lineTo(16f, 10f)
            moveTo(3.34f, 19f)
            curveTo(2.48f, 17.55f, 2f, 15.83f, 2f, 14f)
            curveTo(2f, 8.48f, 6.48f, 4f, 12f, 4f)
            curveTo(17.52f, 4f, 22f, 8.48f, 22f, 14f)
            curveTo(22f, 15.83f, 21.52f, 17.55f, 20.66f, 19f)
        }
    }

    val ListView by lazy {
        vecStroke("ListView") {
            moveTo(8f, 6f); lineTo(21f, 6f)
            moveTo(8f, 12f); lineTo(21f, 12f)
            moveTo(8f, 18f); lineTo(21f, 18f)
            moveTo(3f, 6f); lineTo(3.01f, 6f)
            moveTo(3f, 12f); lineTo(3.01f, 12f)
            moveTo(3f, 18f); lineTo(3.01f, 18f)
        }
    }

    val Sliders by lazy {
        vecStroke("Sliders") {
            moveTo(4f, 21f); lineTo(4f, 14f)
            moveTo(4f, 10f); lineTo(4f, 3f)
            moveTo(12f, 21f); lineTo(12f, 12f)
            moveTo(12f, 8f); lineTo(12f, 3f)
            moveTo(20f, 21f); lineTo(20f, 16f)
            moveTo(20f, 12f); lineTo(20f, 3f)
            moveTo(1f, 14f); lineTo(7f, 14f)
            moveTo(9f, 8f); lineTo(15f, 8f)
            moveTo(17f, 16f); lineTo(23f, 16f)
        }
    }

    val Zap by lazy {
        vecStroke("Zap") {
            moveTo(13f, 2f); lineTo(3f, 14f); lineTo(12f, 14f)
            lineTo(11f, 22f); lineTo(21f, 10f); lineTo(12f, 10f); lineTo(13f, 2f); close()
        }
    }
}

