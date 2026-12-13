package app.bordas.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.bordas.core.Action
import app.bordas.core.ActionType
import app.bordas.core.Config
import app.bordas.core.Gesture
import app.bordas.core.Side

private data class DiagramSlot(
    val gesture: Gesture,
    val offsetX: Dp,
    val offsetY: Dp
)

private val DIAGRAM_HEIGHT = 324.dp
private val NODE_SIZE = 46.dp

private val DIAGRAM_SLOTS = listOf(
    DiagramSlot(Gesture.UP, 18.dp, (-126).dp),
    DiagramSlot(Gesture.DIAGONAL_UP, 68.dp, (-64).dp),
    DiagramSlot(Gesture.STRAIGHT, 94.dp, 0.dp),
    DiagramSlot(Gesture.DIAGONAL_DOWN, 68.dp, 64.dp),
    DiagramSlot(Gesture.DOWN, 18.dp, 126.dp)
)

@Composable
fun ActionIconBadge(
    action: Action,
    enabled: Boolean,
    size: Dp = NODE_SIZE,
    accentTertiary: Boolean = false
) {
    val isNone = action.type == ActionType.NONE
    val containerColor = when {
        !enabled -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f)
        isNone -> MaterialTheme.colorScheme.surfaceContainerHighest
        accentTertiary -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val contentColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
        isNone -> MaterialTheme.colorScheme.onSurfaceVariant
        accentTertiary -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }
    val border = if (isNone) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f))
    } else {
        null
    }

    Surface(
        modifier = Modifier.size(size),
        shape = CircleShape,
        color = containerColor,
        border = border,
        tonalElevation = if (!isNone && enabled) 2.dp else 0.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            ActionIconContent(
                action = action,
                tint = contentColor,
                iconSize = size * 0.48f,
                appIconSize = size * 0.64f
            )
        }
    }
}

@Composable
fun ActionIconContent(
    action: Action,
    tint: Color,
    iconSize: Dp = 22.dp,
    appIconSize: Dp = 28.dp
) {
    val targetPkg = action.associatedPackageName()
    if (!targetPkg.isNullOrBlank()) {
        val appBitmap by rememberAppIcon(targetPkg)
        if (appBitmap != null) {
            Image(
                bitmap = appBitmap!!,
                contentDescription = null,
                modifier = Modifier
                    .size(appIconSize)
                    .clip(RoundedCornerShape(8.dp))
            )
            return
        }
    }
    Icon(
        imageVector = ActionMetadata.iconFor(action.type),
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(iconSize)
    )
}

@Composable
fun GestureFanDiagram(
    side: Side,
    sideEnabled: Boolean,
    actions: Map<Pair<Side, Gesture>, Action>,
    onGestureClick: (Gesture) -> Unit,
    modifier: Modifier = Modifier
) {
    val isLeft = side == Side.LEFT
    val primaryColor = MaterialTheme.colorScheme.primary
    val guideColor = MaterialTheme.colorScheme.outlineVariant
    val activeGuideColor = primaryColor.copy(alpha = if (sideEnabled) 0.42f else 0.18f)
    val glowColor = primaryColor.copy(alpha = if (sideEnabled) 0.16f else 0.05f)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(DIAGRAM_HEIGHT)
                .padding(horizontal = 4.dp)
        ) {
            val totalWidth = maxWidth
            val centerY = DIAGRAM_HEIGHT / 2

            Canvas(modifier = Modifier.fillMaxSize()) {
                val cy = centerY.toPx()
                val edgeX = if (isLeft) 0f else size.width

                // Subtle radial guide arc behind the gesture fan
                val arcRadius = 96.dp.toPx()
                drawCircle(
                    color = guideColor.copy(alpha = 0.28f),
                    radius = arcRadius,
                    center = Offset(edgeX, cy),
                    style = Stroke(width = 1.dp.toPx())
                )

                // Soft glow halo around the handle bar
                drawCircle(
                    color = glowColor,
                    radius = 44.dp.toPx(),
                    center = Offset(edgeX, cy)
                )

                val dashEffect = PathEffect.dashPathEffect(
                    floatArrayOf(5.dp.toPx(), 5.dp.toPx()),
                    0f
                )

                for (slot in DIAGRAM_SLOTS) {
                    val action = actions[side to slot.gesture] ?: Action.NONE
                    val hasAction = action.type != ActionType.NONE && sideEnabled
                    val targetX = (slot.offsetX + NODE_SIZE / 2).toPx()
                    val nodeX = if (isLeft) targetX else size.width - targetX
                    val nodeY = cy + slot.offsetY.toPx()
                    drawLine(
                        color = if (hasAction) activeGuideColor else guideColor.copy(alpha = 0.4f),
                        start = Offset(edgeX, cy),
                        end = Offset(nodeX, nodeY),
                        strokeWidth = if (hasAction) 1.75.dp.toPx() else 1.25.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = dashEffect
                    )
                }

                // Stylized edge handle pill on the active side
                val barW = 5.5.dp.toPx()
                val barH = 76.dp.toPx()
                val barX = if (isLeft) 0f else size.width - barW
                drawRoundRect(
                    color = if (sideEnabled) primaryColor else guideColor,
                    topLeft = Offset(barX, cy - barH / 2f),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                )
            }

            for (slot in DIAGRAM_SLOTS) {
                val action = actions[side to slot.gesture] ?: Action.NONE
                val rowWidth = (totalWidth - slot.offsetX).coerceAtLeast(120.dp)
                val rowX = if (isLeft) slot.offsetX else 0.dp
                val rowY = centerY + slot.offsetY - NODE_SIZE / 2

                Row(
                    modifier = Modifier
                        .offset(x = rowX, y = rowY)
                        .width(rowWidth)
                        .clip(RoundedCornerShape(NODE_SIZE / 2))
                        .clickable(enabled = sideEnabled) { onGestureClick(slot.gesture) }
                        .padding(vertical = 2.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (isLeft) Arrangement.Start else Arrangement.End
                ) {
                    if (isLeft) {
                        ActionIconBadge(action = action, enabled = sideEnabled)
                        GestureSlotLabel(
                            side = side,
                            gesture = slot.gesture,
                            action = action,
                            enabled = sideEnabled,
                            alignEnd = false,
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 10.dp, end = 8.dp)
                        )
                    } else {
                        GestureSlotLabel(
                            side = side,
                            gesture = slot.gesture,
                            action = action,
                            enabled = sideEnabled,
                            alignEnd = true,
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 8.dp, end = 10.dp)
                        )
                        ActionIconBadge(action = action, enabled = sideEnabled)
                    }
                }
            }
        }
    }
}

@Composable
private fun GestureSlotLabel(
    side: Side,
    gesture: Gesture,
    action: Action,
    enabled: Boolean,
    alignEnd: Boolean,
    modifier: Modifier = Modifier
) {
    val isNone = action.type == ActionType.NONE
    val alignment = if (alignEnd) TextAlign.End else TextAlign.Start
    val actionColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        isNone -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onSurface
    }

    Column(modifier = modifier) {
        Text(
            text = "${gesture.arrow(side)}  ${gesture.label}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = alignment,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = action.displayLabel(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isNone) FontWeight.Normal else FontWeight.SemiBold,
            color = actionColor,
            textAlign = alignment,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun PhoneHandlePreview(
    config: Config,
    modifier: Modifier = Modifier
) {
    val configuration = LocalConfiguration.current
    val screenH = maxOf(configuration.screenHeightDp, configuration.screenWidthDp).coerceAtLeast(1).toFloat()
    val screenW = minOf(configuration.screenHeightDp, configuration.screenWidthDp).coerceAtLeast(1).toFloat()

    val screenTop = MaterialTheme.colorScheme.surfaceContainerHigh
    val screenBottom = MaterialTheme.colorScheme.surfaceContainerLowest
    val frameStroke = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val accent = if (config.heightDp > 200) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.primary
    }

    Canvas(
        modifier = modifier
            .width(92.dp)
            .height(184.dp)
    ) {
        val corner = 16.dp.toPx()
        val cornerRadius = CornerRadius(corner, corner)

        // Subtle wallpaper-like vertical gradient
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(screenTop, screenBottom)),
            cornerRadius = cornerRadius
        )

        // Phone bezel outline
        drawRoundRect(
            color = frameStroke,
            cornerRadius = cornerRadius,
            style = Stroke(width = 2.dp.toPx())
        )

        // Top speaker / camera pill
        val notchW = size.width * 0.26f
        val notchH = 3.5.dp.toPx()
        drawRoundRect(
            color = frameStroke.copy(alpha = 0.55f),
            topLeft = Offset((size.width - notchW) / 2f, 7.dp.toPx()),
            size = Size(notchW, notchH),
            cornerRadius = CornerRadius(notchH / 2f, notchH / 2f)
        )

        // Bottom gesture indicator bar
        val homeBarW = size.width * 0.32f
        val homeBarH = 2.5.dp.toPx()
        drawRoundRect(
            color = frameStroke.copy(alpha = 0.4f),
            topLeft = Offset((size.width - homeBarW) / 2f, size.height - 8.dp.toPx()),
            size = Size(homeBarW, homeBarH),
            cornerRadius = CornerRadius(homeBarH / 2f, homeBarH / 2f)
        )

        // Handle dimensions mapped proportionally to phone mockup
        val hPx = (size.height * (config.heightDp / screenH)).coerceIn(6.dp.toPx(), size.height - 8.dp.toPx())
        val touchWPx = (size.width * (config.widthDp / screenW)).coerceIn(4.dp.toPx(), size.width * 0.35f)
        val visualWPx = 3.5.dp.toPx()
        val topY = ((size.height * config.position / 100f) - (hPx / 2f))
            .coerceIn(4.dp.toPx(), (size.height - hPx - 4.dp.toPx()).coerceAtLeast(4.dp.toPx()))

        val baseAlpha = if (config.enabled) {
            (0.28f + (config.handleAlpha / 100f) * 0.72f)
        } else {
            0.22f
        }
        val haloColor = accent.copy(alpha = if (config.enabled) 0.20f else 0.08f)
        val pillColor = accent.copy(alpha = baseAlpha)

        if (config.leftOn) {
            // Touch capture zone halo
            drawRoundRect(
                color = haloColor,
                topLeft = Offset(1.dp.toPx(), topY),
                size = Size(touchWPx, hPx),
                cornerRadius = CornerRadius(touchWPx / 2f, touchWPx / 2f)
            )
            // Visual edge pill
            drawRoundRect(
                color = pillColor,
                topLeft = Offset(1.5.dp.toPx(), topY),
                size = Size(visualWPx, hPx),
                cornerRadius = CornerRadius(visualWPx / 2f, visualWPx / 2f)
            )
        }

        if (config.rightOn) {
            drawRoundRect(
                color = haloColor,
                topLeft = Offset(size.width - touchWPx - 1.dp.toPx(), topY),
                size = Size(touchWPx, hPx),
                cornerRadius = CornerRadius(touchWPx / 2f, touchWPx / 2f)
            )
            drawRoundRect(
                color = pillColor,
                topLeft = Offset(size.width - visualWPx - 1.5.dp.toPx(), topY),
                size = Size(visualWPx, hPx),
                cornerRadius = CornerRadius(visualWPx / 2f, visualWPx / 2f)
            )
        }
    }
}
