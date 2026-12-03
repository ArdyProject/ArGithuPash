package com.argithupash.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.argithupash.app.data.model.TreeNodeUi
import com.argithupash.app.ui.theme.GhAccentBlue
import com.argithupash.app.ui.theme.GhAccentGreen
import com.argithupash.app.ui.theme.GhAccentOrange
import com.argithupash.app.ui.theme.GhAccentPurple

@Composable
fun TreeItemRow(
    node: TreeNodeUi,
    isCollapsed: Boolean,
    onToggleFolder: (String) -> Unit,
    onFileClick: (TreeNodeUi) -> Unit,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    onToggleSelection: () -> Unit = {}
) {
    val guideColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val indentWidth = remember(node.depth) { (node.depth * 18).dp }
    val (fileIcon, fileTint) = remember(node.name, node.isFolder) {
        if (node.isFolder) Icons.Default.Folder to GhAccentBlue else resolveFileIconAndColor(node.name)
    }
    val formattedSize = remember(node.size, node.isFolder) {
        if (!node.isFolder && node.size != null) formatBytes(node.size) else null
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                if (selectionMode) {
                    onToggleSelection()
                } else if (node.isFolder) {
                    onToggleFolder(node.fullPath)
                } else {
                    onFileClick(node)
                }
            }
            .drawBehind {
                if (node.depth > 0) {
                    val stepPx = 18.dp.toPx()
                    val startOffsetPx = 12.dp.toPx()
                    for (i in 0 until node.depth) {
                        val x = startOffsetPx + i * stepPx + stepPx / 2f
                        drawLine(
                            color = guideColor,
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                }
            }
            .padding(vertical = 8.dp, horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (node.depth > 0) {
            Spacer(modifier = Modifier.width(indentWidth))
        }

        if (node.isFolder) {
            Icon(
                imageVector = if (isCollapsed) Icons.Default.KeyboardArrowRight else Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(2.dp))
            Icon(
                imageVector = if (isCollapsed) Icons.Default.Folder else Icons.Default.FolderOpen,
                contentDescription = "Folder",
                tint = GhAccentBlue,
                modifier = Modifier.size(20.dp)
            )
        } else {
            Spacer(modifier = Modifier.width(20.dp))
            Icon(
                imageVector = fileIcon,
                contentDescription = "File",
                tint = fileTint,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = node.name,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = if (node.isFolder) FontWeight.SemiBold else FontWeight.Normal,
                fontSize = 13.sp
            ),
            color = if (node.isFolder) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        if (formattedSize != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = formattedSize,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (selectionMode) {
            Checkbox(checked = isSelected, onCheckedChange = { onToggleSelection() })
        }
    }
}

private fun resolveFileIconAndColor(fileName: String): Pair<androidx.compose.ui.graphics.vector.ImageVector, Color> {
    val lower = fileName.lowercase()
    return when {
        lower.endsWith(".kt") || lower.endsWith(".java") -> Icons.Default.Code to GhAccentPurple
        lower.endsWith(".xml") || lower.endsWith(".html") -> Icons.Default.Code to GhAccentOrange
        lower.endsWith(".yml") || lower.endsWith(".yaml") || lower.endsWith(".gradle") || lower.endsWith(".kts") || lower.endsWith(".properties") ->
            Icons.Default.Settings to GhAccentGreen
        lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".webp") || lower.endsWith(".svg") ->
            Icons.Default.Image to GhAccentBlue
        else -> Icons.Default.Description to Color(0xFF8B949E)
    }
}

private fun formatBytes(bytes: Long): String {
    return when {
        bytes < 1024 -> "${bytes}B"
        bytes < 1024 * 1024 -> String.format("%.1fKB", bytes / 1024.0)
        else -> String.format("%.1fMB", bytes / (1024.0 * 1024.0))
    }
}
