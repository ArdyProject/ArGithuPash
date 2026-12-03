package com.argithupash.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun ArGitHubLogo(
    modifier: Modifier = Modifier,
    size: Dp = 76.dp
) {
    val octocatPath = remember {
        PathParser().parsePathString(
            "M54,25C38.54,25 26,37.54 26,53C26,65.37 34.02,75.86 45.15,79.57C46.55,79.83 47.06,78.96 47.06,78.22C47.06,77.55 47.04,75.78 47.02,73.44C39.24,75.13 37.6,69.69 37.6,69.69C36.33,66.46 34.49,65.6 34.49,65.6C31.95,63.86 34.68,63.9 34.68,63.9C37.49,64.1 38.97,66.78 38.97,66.78C41.47,71.06 45.53,69.82 47.13,69.11C47.38,67.3 48.11,66.06 48.91,65.36C42.7,64.65 36.17,62.25 36.17,51.54C36.17,48.49 37.26,45.99 39.04,44.04C38.75,43.33 37.8,40.49 39.31,36.64C39.31,36.64 41.65,35.89 47.01,39.52C49.24,38.9 51.62,38.59 54,38.58C56.38,38.59 58.76,38.9 60.99,39.52C66.35,35.89 68.69,36.64 68.69,36.64C70.2,40.49 69.25,43.33 68.96,44.04C70.74,45.99 71.83,48.49 71.83,51.54C71.83,62.28 65.29,64.64 59.06,65.34C60.07,66.21 60.97,67.92 60.97,70.54C60.97,74.29 60.94,77.32 60.94,78.22C60.94,78.97 61.44,79.85 62.87,79.57C73.98,75.85 82,65.37 82,53C82,37.54 69.46,25 54,25Z"
        ).toPath()
    }
    val letterAPath = remember {
        PathParser().parsePathString(
            "M65.8,64.5h2.2l3.7,10.5h-2.1l-0.8,-2.4h-3.8l-0.8,2.4h-2.1L65.8,64.5zM65.6,70.9h2.6l-1.3,-3.9L65.6,70.9z"
        ).toPath()
    }
    val letterRPath = remember {
        PathParser().parsePathString(
            "M73.5,67.5h1.9v1.3c0.5,-0.9 1.3,-1.5 2.4,-1.5c0.3,0 0.6,0.05 0.8,0.12v1.85c-0.3,-0.1 -0.6,-0.15 -1.0,-0.15c-1.2,0 -2.1,0.85 -2.1,2.25V75h-2.0V67.5z"
        ).toPath()
    }

    Canvas(modifier = modifier.size(size)) {
        val scaleFactor = this.size.minDimension / 108f

        // Background rounded squircle
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF161B22), Color(0xFF0D1117))
            ),
            cornerRadius = CornerRadius(24f * scaleFactor, 24f * scaleFactor)
        )
        drawRoundRect(
            color = Color(0xFF30363D),
            cornerRadius = CornerRadius(24f * scaleFactor, 24f * scaleFactor),
            style = Stroke(width = 2f * scaleFactor)
        )

        scale(scale = scaleFactor, pivot = Offset.Zero) {
            // GitHub Octocat Silhouette
            drawPath(
                path = octocatPath,
                color = Color.White
            )

            // Outer cutout behind "Ar" badge
            drawRoundRect(
                color = Color(0xFF0D1117),
                topLeft = Offset(54f, 60f),
                size = Size(36f, 21f),
                cornerRadius = CornerRadius(7f, 7f)
            )

            // Green "Ar" Badge Pill
            drawRoundRect(
                color = Color(0xFF238636),
                topLeft = Offset(56f, 61.5f),
                size = Size(32f, 18f),
                cornerRadius = CornerRadius(5.5f, 5.5f)
            )
            drawRoundRect(
                color = Color(0xFF3FB950),
                topLeft = Offset(56f, 61.5f),
                size = Size(32f, 18f),
                cornerRadius = CornerRadius(5.5f, 5.5f),
                style = Stroke(width = 1.4f)
            )

            // Bold "Ar" letters
            drawPath(path = letterAPath, color = Color.White)
            drawPath(path = letterRPath, color = Color.White)
        }
    }
}
