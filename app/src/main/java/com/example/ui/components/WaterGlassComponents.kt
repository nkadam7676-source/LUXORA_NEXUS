package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.TransactionStatus
import com.example.ui.theme.GlassBorderGlow
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassBorderViolet
import com.example.ui.theme.GlassFillDeep
import com.example.ui.theme.GlassFillLight
import com.example.ui.theme.LuxoraCyan
import com.example.ui.theme.LuxoraDeepNavy
import com.example.ui.theme.LuxoraElectricBlue
import com.example.ui.theme.LuxoraMidnight
import com.example.ui.theme.LuxoraObsidian
import com.example.ui.theme.LuxoraPurple
import com.example.ui.theme.LuxoraTextMuted
import com.example.ui.theme.LuxoraTextSecondary
import com.example.ui.theme.LuxoraViolet
import com.example.ui.theme.LuxoraWhite
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusNeutral
import com.example.ui.theme.StatusNeutralBg
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LuxoraBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(LuxoraObsidian, LuxoraDeepNavy, Color(0xFF060A1B))
                )
            )
            .drawBehind {
                // Soft ambient RGB water-glass caustics (GPU cheap, zero blur overhead)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(LuxoraElectricBlue.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * 0.15f, size.height * 0.08f),
                        radius = size.width * 0.72f
                    ),
                    radius = size.width * 0.72f,
                    center = Offset(size.width * 0.15f, size.height * 0.08f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(LuxoraViolet.copy(alpha = 0.20f), Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.28f),
                        radius = size.width * 0.65f
                    ),
                    radius = size.width * 0.65f,
                    center = Offset(size.width * 0.88f, size.height * 0.28f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(LuxoraCyan.copy(alpha = 0.12f), Color.Transparent),
                        center = Offset(size.width * 0.45f, size.height * 0.90f),
                        radius = size.width * 0.75f
                    ),
                    radius = size.width * 0.75f,
                    center = Offset(size.width * 0.45f, size.height * 0.90f)
                )
            }
    ) {
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    highlightBorder: Boolean = false,
    padding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val borderBrush = if (highlightBorder) {
        Brush.linearGradient(listOf(LuxoraCyan.copy(alpha = 0.65f), LuxoraElectricBlue.copy(alpha = 0.35f), LuxoraViolet.copy(alpha = 0.55f)))
    } else {
        Brush.linearGradient(listOf(GlassBorderGlow.copy(alpha = 0.32f), GlassBorderSubtle, GlassBorderViolet.copy(alpha = 0.26f)))
    }
    val clickMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(color = LuxoraCyan.copy(alpha = 0.2f)),
            onClick = onClick
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        GlassFillLight,
                        GlassFillDeep.copy(alpha = 0.78f),
                        LuxoraMidnight.copy(alpha = 0.65f)
                    )
                )
            )
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .then(clickMod)
    ) {
        Column(modifier = Modifier.padding(padding), content = content)
    }
}

@Composable
fun GlowButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    testTag: String = "glow_button"
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale = if (pressed && enabled) 0.98f else 1f
    val shape = RoundedCornerShape(16.dp)
    val gradient = if (enabled) {
        Brush.horizontalGradient(listOf(LuxoraElectricBlue, LuxoraCyan.copy(alpha = 0.9f), LuxoraViolet))
    } else {
        Brush.horizontalGradient(listOf(LuxoraTextMuted.copy(alpha = 0.35f), LuxoraTextMuted.copy(alpha = 0.25f)))
    }

    Box(
        modifier = modifier
            .testTag(testTag)
            .scale(scale)
            .height(52.dp)
            .clip(shape)
            .background(gradient)
            .border(
                width = 1.dp,
                color = if (enabled) LuxoraWhite.copy(alpha = 0.28f) else Color.Transparent,
                shape = shape
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = LuxoraWhite.copy(alpha = 0.3f)),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 20.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) LuxoraObsidian else LuxoraTextSecondary,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = if (enabled) LuxoraObsidian else LuxoraTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun GlassOutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    testTag: String = "outline_button"
) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        onClick = onClick,
        shape = shape,
        color = GlassFillLight.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, GlassBorderGlow.copy(alpha = 0.5f)),
        modifier = modifier
            .testTag(testTag)
            .height(50.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = LuxoraCyan,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = LuxoraWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun LuxoraTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePasswordVisibility: (() -> Unit)? = null,
    showPasswordDesc: String = "Show password",
    hidePasswordDesc: String = "Hide password",
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    singleLine: Boolean = true,
    isError: Boolean = false,
    supportingText: String? = null,
    testTag: String = "luxora_input"
) {
    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label, style = MaterialTheme.typography.bodyMedium) },
            leadingIcon = leadingIcon?.let {
                {
                    Icon(
                        imageVector = it,
                        contentDescription = null,
                        tint = if (isError) StatusError else LuxoraCyan.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            },
            trailingIcon = if (isPassword && onTogglePasswordVisibility != null) {
                {
                    IconButton(
                        onClick = onTogglePasswordVisibility,
                        modifier = Modifier.testTag("${testTag}_toggle_visibility")
                    ) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (passwordVisible) hidePasswordDesc else showPasswordDesc,
                            tint = LuxoraTextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            } else null,
            visualTransformation = if (isPassword && !passwordVisible) {
                PasswordVisualTransformation()
            } else {
                VisualTransformation.None
            },
            singleLine = singleLine,
            isError = isError,
            keyboardOptions = keyboardOptions,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = LuxoraMidnight.copy(alpha = 0.72f),
                unfocusedContainerColor = LuxoraDeepNavy.copy(alpha = 0.6f),
                errorContainerColor = StatusErrorBg.copy(alpha = 0.14f),
                focusedBorderColor = LuxoraCyan,
                unfocusedBorderColor = GlassBorderSubtle,
                errorBorderColor = StatusError,
                focusedLabelColor = LuxoraCyan,
                unfocusedLabelColor = LuxoraTextSecondary,
                focusedTextColor = LuxoraWhite,
                unfocusedTextColor = LuxoraWhite,
                cursorColor = LuxoraCyan
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
        if (!supportingText.isNullOrBlank()) {
            Text(
                text = supportingText,
                style = MaterialTheme.typography.labelMedium,
                color = if (isError) StatusError else LuxoraTextSecondary,
                modifier = Modifier.padding(start = 12.dp, top = 4.dp)
            )
        }
    }
}

@Composable
fun StatusPill(
    status: String,
    modifier: Modifier = Modifier
) {
    val (fg, bg) = when (status.uppercase()) {
        TransactionStatus.COMPLETED, TransactionStatus.APPROVED, "ACTIVE", "REWARDED", "QUALIFIED" ->
            StatusSuccess to StatusSuccessBg
        TransactionStatus.PENDING, TransactionStatus.PROCESSING, "PENDING_VERIFICATION" ->
            StatusWarning to StatusWarningBg
        TransactionStatus.CREATED, "OPEN" ->
            StatusInfo to StatusInfoBg
        TransactionStatus.FAILED, TransactionStatus.REJECTED, "SUSPENDED" ->
            StatusError to StatusErrorBg
        TransactionStatus.CANCELLED ->
            StatusNeutral to StatusNeutralBg
        else -> StatusInfo to StatusInfoBg
    }
    Surface(
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Text(
            text = status.replace("_", " "),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun SandboxBadge(text: String, modifier: Modifier = Modifier) {
    Surface(
        shape = CircleShape,
        color = StatusWarningBg,
        border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = StatusWarning,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp),
                color = StatusWarning
            )
        }
    }
}

@Composable
fun BrandLogoEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
    animated: Boolean = true
) {
    val transition = rememberInfiniteTransition(label = "luxora_logo")
    val pulse by if (animated) {
        transition.animateFloat(
            initialValue = 0.92f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(
                animation = tween(1800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse"
        )
    } else remember { androidx.compose.runtime.mutableFloatStateOf(1f) }

    val angle by if (animated) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(9000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "orbit"
        )
    } else remember { androidx.compose.runtime.mutableFloatStateOf(0f) }

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize().scale(pulse)) {
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            val outerR = this.size.minDimension * 0.44f
            val innerR = outerR * 0.56f

            // Ambient halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(LuxoraCyan.copy(alpha = 0.28f), LuxoraViolet.copy(alpha = 0.14f), Color.Transparent),
                    center = c,
                    radius = this.size.minDimension * 0.55f
                ),
                radius = this.size.minDimension * 0.55f,
                center = c
            )

            // Outer hexagon prism
            val outerHex = Path()
            for (i in 0..5) {
                val rad = ((i * 60 - 90) * PI / 180.0)
                val x = c.x + (outerR * cos(rad)).toFloat()
                val y = c.y + (outerR * sin(rad)).toFloat()
                if (i == 0) outerHex.moveTo(x, y) else outerHex.lineTo(x, y)
            }
            outerHex.close()
            drawPath(
                path = outerHex,
                brush = Brush.linearGradient(
                    colors = listOf(LuxoraCyan, LuxoraElectricBlue, LuxoraPurple),
                    start = Offset(0f, 0f),
                    end = Offset(this.size.width, this.size.height)
                ),
                style = Stroke(width = outerR * 0.14f, cap = StrokeCap.Round)
            )

            // Inner glowing diamond core
            val diamond = Path().apply {
                moveTo(c.x, c.y - innerR)
                lineTo(c.x + innerR, c.y)
                lineTo(c.x, c.y + innerR)
                lineTo(c.x - innerR, c.y)
                close()
            }
            drawPath(
                path = diamond,
                brush = Brush.linearGradient(listOf(LuxoraCyan.copy(alpha = 0.85f), LuxoraViolet.copy(alpha = 0.85f))),
                style = Stroke(width = outerR * 0.10f)
            )

            // Orbiting light spark
            val sparkRad = angle * PI / 180.0
            val sparkX = c.x + (outerR * 1.05f * cos(sparkRad)).toFloat()
            val sparkY = c.y + (outerR * 1.05f * sin(sparkRad)).toFloat()
            drawCircle(color = LuxoraCyan, radius = outerR * 0.08f, center = Offset(sparkX, sparkY))
        }
    }
}

@Composable
fun LuxoraAreaChart(
    points: List<Float>,
    modifier: Modifier = Modifier
) {
    val safePoints = remember(points) {
        when {
            points.isEmpty() -> listOf(0f, 120f, 180f, 250f, 250f)
            points.size == 1 -> listOf(0f, points.first())
            else -> points
        }
    }

    Canvas(modifier = modifier.fillMaxWidth().height(128.dp)) {
        val padTop = 14.dp.toPx()
        val padBottom = 14.dp.toPx()
        val chartH = size.height - padTop - padBottom
        val maxVal = (safePoints.maxOrNull() ?: 1f).coerceAtLeast(10f)
        val minVal = (safePoints.minOrNull() ?: 0f).coerceAtMost(0f)
        val span = (maxVal - minVal).coerceAtLeast(1f)
        val stepX = size.width / (safePoints.size - 1).coerceAtLeast(1)

        // Subtle horizontal grid lines
        repeat(3) { i ->
            val y = padTop + chartH * (i / 2f)
            drawLine(
                color = LuxoraWhite.copy(alpha = 0.07f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        val coords = safePoints.mapIndexed { idx, v ->
            val x = idx * stepX
            val normalized = (v - minVal) / span
            val y = padTop + chartH * (1f - normalized)
            Offset(x, y)
        }

        val linePath = Path().apply {
            moveTo(coords.first().x, coords.first().y)
            for (i in 0 until coords.lastIndex) {
                val p0 = coords[i]
                val p1 = coords[i + 1]
                val cx = (p0.x + p1.x) / 2f
                cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
            }
        }

        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(coords.last().x, size.height)
            lineTo(coords.first().x, size.height)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(LuxoraCyan.copy(alpha = 0.30f), LuxoraElectricBlue.copy(alpha = 0.08f), Color.Transparent),
                startY = padTop,
                endY = size.height
            )
        )

        drawPath(
            path = linePath,
            brush = Brush.horizontalGradient(listOf(LuxoraElectricBlue, LuxoraCyan, LuxoraViolet)),
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
        )

        // Highlight latest point with luminous halo
        val last = coords.last()
        drawCircle(color = LuxoraCyan.copy(alpha = 0.28f), radius = 10.dp.toPx(), center = last)
        drawCircle(color = LuxoraCyan, radius = 4.5.dp.toPx(), center = last)
        drawCircle(color = LuxoraWhite, radius = 2.dp.toPx(), center = last)
    }
}
