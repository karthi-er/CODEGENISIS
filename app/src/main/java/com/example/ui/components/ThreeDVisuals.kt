package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AgentRole
import com.example.data.model.AgentStatus
import com.example.data.model.AgentTask
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.CoralError
import com.example.ui.theme.DeepSlateNavy
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private data class Vec3(val x: Float, val y: Float, val z: Float)

private data class ProjectedNode(
    val role: AgentRole,
    val status: AgentStatus,
    val screenX: Float,
    val screenY: Float,
    val depthZ: Float,
    val scale: Float
)

private fun rotateVec(v: Vec3, pitch: Float, yaw: Float): Vec3 {
    val cosY = cos(yaw)
    val sinY = sin(yaw)
    val x1 = v.x * cosY - v.z * sinY
    val z1 = v.x * sinY + v.z * cosY

    val cosP = cos(pitch)
    val sinP = sin(pitch)
    val y2 = v.y * cosP - z1 * sinP
    val z2 = v.y * sinP + z1 * cosP
    return Vec3(x1, y2, z2)
}

private fun projectVec(v: Vec3, cx: Float, cy: Float, focal: Float): Pair<Offset, Float> {
    val denom = (focal + v.z).coerceAtLeast(120f)
    val scale = focal / denom
    return Offset(cx + v.x * scale, cy + v.y * scale) to scale
}

@Composable
fun NeuralAgentPipeline3D(
    tasks: List<AgentTask>,
    selectedAgentId: String? = null,
    onSelectAgent: (AgentRole) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "3d_orbit")
    val autoYaw by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 24000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "auto_yaw"
    )
    val pulseProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "packet_pulse"
    )
    val coreBreath by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "core_breath"
    )

    var dragYawOffset by remember { mutableFloatStateOf(0.35f) }
    var dragPitch by remember { mutableFloatStateOf(0.42f) }
    val textMeasurer = rememberTextMeasurer()

    val statusById = remember(tasks) {
        tasks.associate { it.agentId to AgentStatus.fromRaw(it.status) }
    }

    var projectedCache by remember { mutableStateOf<List<ProjectedNode>>(emptyList()) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = DeepSlateNavy,
        border = BorderStroke(1.dp, BorderNavy)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "3D MULTI-AGENT TOPOLOGY",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan
                    )
                    Text(
                        text = "Drag to orbit • Tap node to inspect",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                val activeCount = statusById.values.count { it == AgentStatus.COMPLETED }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ElectricCyan.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "$activeCount/8 ACTIVE",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF0E1D42),
                                MidnightNavy
                            )
                        )
                    )
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            dragYawOffset += dragAmount.x * 0.008f
                            dragPitch = (dragPitch + dragAmount.y * 0.006f).coerceIn(-0.95f, 0.95f)
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures { tapOffset ->
                            val hit = projectedCache
                                .sortedBy { it.depthZ }
                                .firstOrNull { node ->
                                    val dx = tapOffset.x - node.screenX
                                    val dy = tapOffset.y - node.screenY
                                    sqrt(dx * dx + dy * dy) <= 44f
                                }
                            if (hit != null) {
                                onSelectAgent(hit.role)
                            }
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val radius = minOf(size.width, size.height) * 0.36f
                    val focal = minOf(size.width, size.height) * 1.45f
                    val totalYaw = autoYaw + dragYawOffset

                    // Background 3D holographic grid rings
                    for (ringIdx in 1..3) {
                        val ringRadius = radius * (0.45f + ringIdx * 0.25f)
                        val pts = 36
                        val path = Path()
                        for (i in 0..pts) {
                            val theta = (i.toFloat() / pts) * 2f * PI.toFloat()
                            val v = rotateVec(
                                Vec3(cos(theta) * ringRadius, 0f, sin(theta) * ringRadius),
                                dragPitch,
                                totalYaw * 0.5f
                            )
                            val (p, _) = projectVec(v, cx, cy, focal)
                            if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                        }
                        drawPath(
                            path = path,
                            color = CobaltBlue.copy(alpha = 0.16f),
                            style = Stroke(width = 1.2f)
                        )
                    }

                    // Central 3D Rotating Neural Cube (Octahedron + Wireframe Cube)
                    val cubeSize = radius * 0.24f * coreBreath
                    val cubeVerts = listOf(
                        Vec3(-cubeSize, -cubeSize, -cubeSize),
                        Vec3(cubeSize, -cubeSize, -cubeSize),
                        Vec3(cubeSize, cubeSize, -cubeSize),
                        Vec3(-cubeSize, cubeSize, -cubeSize),
                        Vec3(-cubeSize, -cubeSize, cubeSize),
                        Vec3(cubeSize, -cubeSize, cubeSize),
                        Vec3(cubeSize, cubeSize, cubeSize),
                        Vec3(-cubeSize, cubeSize, cubeSize)
                    ).map { rotateVec(it, dragPitch + 0.3f, -totalYaw * 1.4f) }
                    val cubeProj = cubeVerts.map { projectVec(it, cx, cy, focal).first }
                    val cubeEdges = listOf(
                        0 to 1, 1 to 2, 2 to 3, 3 to 0,
                        4 to 5, 5 to 6, 6 to 7, 7 to 4,
                        0 to 4, 1 to 5, 2 to 6, 3 to 7
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(ElectricCyan.copy(alpha = 0.28f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = radius * 0.55f
                        ),
                        center = Offset(cx, cy),
                        radius = radius * 0.55f
                    )
                    cubeEdges.forEach { (a, b) ->
                        drawLine(
                            color = ElectricCyan.copy(alpha = 0.72f),
                            start = cubeProj[a],
                            end = cubeProj[b],
                            strokeWidth = 2.2f,
                            cap = StrokeCap.Round
                        )
                    }

                    // Project all 8 Agent Nodes arranged in a tilted 3D helix ring
                    val roles = AgentRole.entries
                    val nodes = roles.mapIndexed { idx, role ->
                        val angle = (idx.toFloat() / roles.size) * (2f * PI.toFloat())
                        val waveY = sin(angle * 2f) * (radius * 0.18f)
                        val local = Vec3(
                            x = cos(angle) * radius,
                            y = waveY,
                            z = sin(angle) * radius
                        )
                        val rotated = rotateVec(local, dragPitch, totalYaw)
                        val (screenPos, scale) = projectVec(rotated, cx, cy, focal)
                        val st = statusById[role.id] ?: AgentStatus.PENDING
                        ProjectedNode(
                            role = role,
                            status = st,
                            screenX = screenPos.x,
                            screenY = screenPos.y,
                            depthZ = rotated.z,
                            scale = scale
                        )
                    }
                    projectedCache = nodes

                    // Draw pipeline edges 0->1->2...->7->0 + spokes to central core
                    for (i in nodes.indices) {
                        val curr = nodes[i]
                        val next = nodes[(i + 1) % nodes.size]
                        val edgeActive = curr.status == AgentStatus.COMPLETED || curr.status == AgentStatus.RUNNING
                        val edgeColor = when {
                            curr.status == AgentStatus.COMPLETED -> EmeraldSuccess.copy(alpha = 0.55f)
                            curr.status == AgentStatus.RUNNING -> ElectricCyan.copy(alpha = 0.85f)
                            else -> CobaltBlue.copy(alpha = 0.25f)
                        }
                        drawLine(
                            color = edgeColor,
                            start = Offset(curr.screenX, curr.screenY),
                            end = Offset(next.screenX, next.screenY),
                            strokeWidth = if (edgeActive) 2.8f else 1.4f
                        )
                        // Spoke to central cube
                        drawLine(
                            color = ElectricCyan.copy(alpha = if (edgeActive) 0.28f else 0.08f),
                            start = Offset(cx, cy),
                            end = Offset(curr.screenX, curr.screenY),
                            strokeWidth = 1.2f
                        )

                        // Animated traveling data packet along active edges
                        if (edgeActive || i == 0) {
                            val t = (pulseProgress + i * 0.125f) % 1f
                            val px = curr.screenX + (next.screenX - curr.screenX) * t
                            val py = curr.screenY + (next.screenY - curr.screenY) * t
                            drawCircle(
                                color = ElectricCyan,
                                radius = 4.2f,
                                center = Offset(px, py)
                            )
                        }
                    }

                    // Depth-sorted rendering (far to near)
                    nodes.sortedByDescending { it.depthZ }.forEach { node ->
                        val isSelected = node.role.id == selectedAgentId
                        val nodeColor = when (node.status) {
                            AgentStatus.COMPLETED -> EmeraldSuccess
                            AgentStatus.RUNNING -> ElectricCyan
                            AgentStatus.AWAITING_APPROVAL -> AmberWarning
                            AgentStatus.FAILED -> CoralError
                            AgentStatus.PENDING -> Color(0xFF475569)
                        }
                        val baseR = (15f * node.scale).coerceIn(10f, 24f)
                        // Outer glow halo
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(nodeColor.copy(alpha = 0.45f), Color.Transparent),
                                center = Offset(node.screenX, node.screenY),
                                radius = baseR * 2.1f
                            ),
                            center = Offset(node.screenX, node.screenY),
                            radius = baseR * 2.1f
                        )
                        // Core sphere with specular 3D highlight
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White.copy(alpha = 0.85f), nodeColor, MidnightNavy),
                                center = Offset(node.screenX - baseR * 0.3f, node.screenY - baseR * 0.3f),
                                radius = baseR * 1.2f
                            ),
                            center = Offset(node.screenX, node.screenY),
                            radius = baseR
                        )
                        if (isSelected || node.status == AgentStatus.RUNNING) {
                            drawCircle(
                                color = ElectricCyan,
                                radius = baseR + 4.5f,
                                center = Offset(node.screenX, node.screenY),
                                style = Stroke(width = 2.2f)
                            )
                        }

                        drawNodeLabel(
                            textMeasurer = textMeasurer,
                            label = "${node.role.stageOrder}.${node.role.shortLabel}",
                            x = node.screenX,
                            y = node.screenY + baseR + 4f,
                            alpha = (0.55f + (node.scale - 0.7f)).coerceIn(0.45f, 1f)
                        )
                    }
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawNodeLabel(
    textMeasurer: TextMeasurer,
    label: String,
    x: Float,
    y: Float,
    alpha: Float
) {
    val result = textMeasurer.measure(
        text = label,
        style = TextStyle(
            color = TextPrimary.copy(alpha = alpha),
            fontSize = 10.sp,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Medium
        )
    )
    val drawX = (x - result.size.width / 2f).coerceIn(4f, size.width - result.size.width - 4f)
    val drawY = y.coerceIn(4f, size.height - result.size.height - 4f)
    drawText(result, topLeft = Offset(drawX, drawY))
}

data class IsometricMetricBar(
    val label: String,
    val valuePercent: Float,
    val displayValue: String,
    val color: Color
)

@Composable
fun IsometricMetricsChart3D(
    metrics: List<IsometricMetricBar>,
    modifier: Modifier = Modifier
) {
    val animatedValues = metrics.map { metric ->
        val animated by animateFloatAsState(
            targetValue = metric.valuePercent.coerceIn(0.05f, 1f),
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 220f),
            label = "iso_bar_${metric.label}"
        )
        animated
    }
    val textMeasurer = rememberTextMeasurer()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = DeepSlateNavy,
        border = BorderStroke(1.dp, BorderNavy)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "ISOMETRIC 3D TELEMETRY",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan
                    )
                    Text(
                        text = "Live Engineering Quality & Automation Metrics",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
            ) {
                val count = metrics.size.coerceAtLeast(1)
                val slotW = size.width / count
                val baseY = size.height - 34f
                val maxBarH = size.height - 62f
                val halfW = (slotW * 0.24f).coerceAtMost(28f)
                val isoDy = halfW * 0.52f

                // Subtle isometric floor grid lines
                for (g in 0..3) {
                    val gy = baseY - (maxBarH * g / 3f)
                    drawLine(
                        color = BorderNavy.copy(alpha = 0.45f),
                        start = Offset(12f, gy),
                        end = Offset(size.width - 12f, gy),
                        strokeWidth = 1f
                    )
                }

                metrics.forEachIndexed { i, bar ->
                    val cx = slotW * (i + 0.5f)
                    val h = maxBarH * animatedValues[i]
                    val topY = baseY - h

                    // Top Diamond Face
                    val topPath = Path().apply {
                        moveTo(cx, topY - isoDy)
                        lineTo(cx + halfW, topY)
                        lineTo(cx, topY + isoDy)
                        lineTo(cx - halfW, topY)
                        close()
                    }
                    // Left Shaded Face
                    val leftPath = Path().apply {
                        moveTo(cx - halfW, topY)
                        lineTo(cx, topY + isoDy)
                        lineTo(cx, baseY + isoDy)
                        lineTo(cx - halfW, baseY)
                        close()
                    }
                    // Right Deeper Face
                    val rightPath = Path().apply {
                        moveTo(cx, topY + isoDy)
                        lineTo(cx + halfW, topY)
                        lineTo(cx + halfW, baseY)
                        lineTo(cx, baseY + isoDy)
                        close()
                    }

                    drawPath(leftPath, color = bar.color.copy(alpha = 0.72f))
                    drawPath(rightPath, color = bar.color.copy(alpha = 0.44f))
                    drawPath(topPath, color = bar.color.copy(alpha = 0.98f))
                    drawPath(topPath, color = Color.White.copy(alpha = 0.45f), style = Stroke(width = 1.2f))

                    // Value label above bar
                    val valMeasure = textMeasurer.measure(
                        bar.displayValue,
                        TextStyle(
                            color = TextPrimary,
                            fontSize = 11.sp,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Medium
                        )
                    )
                    drawText(
                        valMeasure,
                        topLeft = Offset(cx - valMeasure.size.width / 2f, (topY - isoDy - 18f).coerceAtLeast(2f))
                    )

                    // Category label below bar
                    val lblMeasure = textMeasurer.measure(
                        bar.label,
                        TextStyle(
                            color = TextSecondary,
                            fontSize = 10.sp,
                            fontFamily = JetBrainsMonoFontFamily
                        )
                    )
                    drawText(
                        lblMeasure,
                        topLeft = Offset(cx - lblMeasure.size.width / 2f, baseY + isoDy + 6f)
                    )
                }
            }
        }
    }
}

@Composable
fun HolographicMetricCard3D(
    title: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    tiltDirection: Float = 1f,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "card_tilt")
    val tilt by infinite.animateFloat(
        initialValue = -2.2f * tiltDirection,
        targetValue = 2.2f * tiltDirection,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tilt_y"
    )

    Surface(
        modifier = modifier
            .graphicsLayer {
                rotationY = tilt
                rotationX = 1.8f
                cameraDistance = 14f * density
            },
        shape = RoundedCornerShape(18.dp),
        color = SurfaceNavy,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(accentColor.copy(alpha = 0.55f), BorderNavy)
            )
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = accentColor,
                maxLines = 1
            )
        }
    }
}
