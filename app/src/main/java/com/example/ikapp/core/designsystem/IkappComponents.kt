package com.example.ikapp.core.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ikapp.core.util.MediaHelper
import com.example.ikapp.ui.theme.AccentBlush
import com.example.ikapp.ui.theme.AccentLavender
import com.example.ikapp.ui.theme.BackgroundBottom
import com.example.ikapp.ui.theme.BackgroundMid
import com.example.ikapp.ui.theme.BackgroundTop
import com.example.ikapp.ui.theme.InkPrimary
import com.example.ikapp.ui.theme.InkSecondary
import com.example.ikapp.ui.theme.InkTertiary
import com.example.ikapp.ui.theme.OrbitalStroke
import com.example.ikapp.ui.theme.PrimaryCoral
import com.example.ikapp.ui.theme.PrimaryCoralSoft
import com.example.ikapp.ui.theme.SurfaceCard
import com.example.ikapp.ui.theme.SurfacePill
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.launch

/**
 * Referans görseldeki yumuşak lavanta-pembe → krem-gül dikey gradyan arka plan.
 */
@Composable
fun PastelGradientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(BackgroundTop, BackgroundMid, BackgroundBottom)
                )
            )
    ) {
        // Hafif atmosferik ışık lekeleri
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x55FFFFFF), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.08f),
                    radius = size.width * 0.65f
                ),
                radius = size.width * 0.65f,
                center = Offset(size.width * 0.85f, size.height * 0.08f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x40F5B8C4), Color.Transparent),
                    center = Offset(size.width * 0.12f, size.height * 0.58f),
                    radius = size.width * 0.55f
                ),
                radius = size.width * 0.55f,
                center = Offset(size.width * 0.12f, size.height * 0.58f)
            )
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    backgroundColor: Color = SurfaceCard,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = Color(0x1AC88EA6),
                spotColor = Color(0x1AC88EA6)
            )
            .then(
                if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier
            ),
        shape = shape,
        color = backgroundColor,
        border = BorderStroke(1.dp, Color(0x99FFFFFF))
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun CoralPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 54.dp,
    leadingIcon: ImageVector? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 24.dp)
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = PrimaryCoral,
            contentColor = Color.White,
            disabledContainerColor = PrimaryCoral.copy(alpha = 0.45f),
            disabledContentColor = Color.White.copy(alpha = 0.85f)
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 4.dp,
            pressedElevation = 1.dp
        ),
        contentPadding = contentPadding,
        modifier = modifier
            .height(height)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                color = Color.White
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun SecondaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 50.dp,
    leadingIcon: ImageVector? = null,
    horizontalPadding: Dp = 20.dp
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(28.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, Color(0xCCFFFFFF)),
        modifier = modifier.height(height)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = horizontalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = PrimaryCoral,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(color = InkPrimary),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun PillTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    isPassword: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 5,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    var passwordVisible by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(if (singleLine) 28.dp else 22.dp)

    Surface(
        shape = shape,
        color = SurfacePill,
        border = BorderStroke(1.dp, Color(0xCCFFFFFF)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = if (singleLine) 14.dp else 14.dp),
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = InkSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(12.dp))
            }
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyLarge.copy(color = InkTertiary),
                        maxLines = maxLines
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = singleLine,
                    minLines = minLines,
                    maxLines = maxLines,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = InkPrimary),
                    cursorBrush = SolidColor(PrimaryCoral),
                    visualTransformation = if (isPassword && !passwordVisible) {
                        PasswordVisualTransformation()
                    } else {
                        VisualTransformation.None
                    },
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (isPassword) {
                IconButton(
                    onClick = { passwordVisible = !passwordVisible },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = if (passwordVisible) IkappIcons.EyeOff else IkappIcons.Eye,
                        contentDescription = if (passwordVisible) "Şifreyi gizle" else "Şifreyi göster",
                        tint = InkSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/**
 * Referans görseldeki etkileşimli "Kaydırarak başla" hap butonu.
 */
@Composable
fun SwipeToStartButton(
    text: String,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val dragOffset = remember { Animatable(0f) }
    var completed by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(62.dp)
            .shadow(8.dp, RoundedCornerShape(32.dp), ambientColor = PrimaryCoral.copy(alpha = 0.25f))
            .clip(RoundedCornerShape(32.dp))
            .background(PrimaryCoral)
            .padding(6.dp)
    ) {
        val thumbSize = 50.dp
        val maxOffsetPx = with(density) { (maxWidth - thumbSize).toPx().coerceAtLeast(1f) }
        val progress = (dragOffset.value / maxOffsetPx).coerceIn(0f, 1f)

        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(
                color = Color.White,
                fontWeight = FontWeight.Bold
            ),
            modifier = Modifier
                .align(Alignment.Center)
                .alpha(1f - progress * 0.7f)
                .padding(end = 30.dp)
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(dragOffset.value.roundToInt(), 0) }
                .size(thumbSize)
                .align(Alignment.CenterStart)
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White)
                .clickable {
                    if (!completed) {
                        completed = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        scope.launch {
                            dragOffset.animateTo(maxOffsetPx, tween(220))
                            onComplete()
                        }
                    }
                }
                .pointerInput(maxOffsetPx) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (!completed) {
                                scope.launch {
                                    if (dragOffset.value >= maxOffsetPx * 0.65f) {
                                        completed = true
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        dragOffset.animateTo(maxOffsetPx, tween(160))
                                        onComplete()
                                    } else {
                                        dragOffset.animateTo(
                                            0f,
                                            spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                                        )
                                    }
                                }
                            }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            if (!completed) {
                                change.consume()
                                scope.launch {
                                    dragOffset.snapTo(
                                        (dragOffset.value + dragAmount).coerceIn(0f, maxOffsetPx)
                                    )
                                }
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = IkappIcons.DoubleChevronRight,
                contentDescription = text,
                tint = PrimaryCoral,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/**
 * 6 kutulu tek kullanımlık eşleşme kodu giriş alanı.
 */
@Composable
fun OtpCodeInput(
    code: String,
    onCodeChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BasicTextField(
        value = code,
        onValueChange = { raw ->
            val filtered = raw.filter { it.isDigit() }.take(6)
            onCodeChange(filtered)
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        modifier = modifier.fillMaxWidth(),
        decorationBox = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                repeat(6) { index ->
                    val char = code.getOrNull(index)?.toString().orEmpty()
                    val isFocused = index == code.length.coerceAtMost(5)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(SurfaceCard)
                            .border(
                                width = if (isFocused) 2.dp else 1.dp,
                                color = if (isFocused) PrimaryCoral else Color(0xCCFFFFFF),
                                shape = RoundedCornerShape(18.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = char,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                color = InkPrimary,
                                textAlign = TextAlign.Center
                            )
                        )
                    }
                }
            }
        }
    )
}

/**
 * Onboarding 1 ve Ana Sayfa için konsantrik yörünge halkalı anı bileşeni.
 */
@Composable
fun OrbitalMemoriesView(
    centerContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 290.dp
) {
    val infinite = rememberInfiniteTransition(label = "orbital")
    val angleDeg by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 28000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "angle"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    BoxWithConstraints(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        val boxPx = with(LocalDensity.current) { maxWidth.toPx() }
        val radii = listOf(0.24f, 0.35f, 0.46f)

        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            radii.forEach { ratio ->
                drawCircle(
                    color = OrbitalStroke,
                    radius = this.size.minDimension * ratio,
                    center = center,
                    style = Stroke(width = 1.6f)
                )
            }
            // Yörünge üzerindeki minik pembe yaprak/noktalar
            val dots = listOf(
                Triple(0.35f, 20f, PrimaryCoral.copy(alpha = 0.55f)),
                Triple(0.46f, 145f, AccentBlush.copy(alpha = 0.85f)),
                Triple(0.46f, 300f, PrimaryCoral.copy(alpha = 0.4f)),
                Triple(0.24f, 230f, Color.White.copy(alpha = 0.9f))
            )
            dots.forEach { (r, baseAngle, color) ->
                val rad = ((baseAngle + angleDeg * 0.4f) * PI / 180.0)
                val pos = Offset(
                    center.x + (this.size.minDimension * r * cos(rad)).toFloat(),
                    center.y + (this.size.minDimension * r * sin(rad)).toFloat()
                )
                drawCircle(color = color, radius = 6f * pulse, center = pos)
            }
        }

        // Yörüngede dönen sevimli ikon rozetleri
        val badges = listOf(
            Triple(0.46f, -110f, IkappIcons.Heart to Color(0xFFFFE5E8)),
            Triple(0.35f, 32f, IkappIcons.Calendar to Color(0xFFE7EEFC)),
            Triple(0.46f, 118f, IkappIcons.Camera to Color(0xFFF3E4FC)),
            Triple(0.35f, 210f, IkappIcons.Location to Color(0xFFE4F6ED)),
            Triple(0.46f, -20f, IkappIcons.Gift to Color(0xFFFFF0D8))
        )

        badges.forEachIndexed { idx, (r, baseDeg, pair) ->
            val direction = if (idx % 2 == 0) 0.25f else -0.18f
            val rad = ((baseDeg + angleDeg * direction) * PI / 180.0)
            val offsetX = (boxPx * r * cos(rad)).roundToInt()
            val offsetY = (boxPx * r * sin(rad)).roundToInt()
            Box(
                modifier = Modifier
                    .offset { IntOffset(offsetX, offsetY) }
                    .size(38.dp)
                    .shadow(6.dp, CircleShape, ambientColor = Color(0x22C88EA6))
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.94f))
                    .border(2.dp, pair.second, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = pair.first,
                    contentDescription = null,
                    tint = if (idx == 0) PrimaryCoral else InkPrimary.copy(alpha = 0.78f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Merkez içerik (çift avatarı)
        Box(
            modifier = Modifier
                .size(size * 0.34f)
                .shadow(12.dp, CircleShape, ambientColor = PrimaryCoral.copy(alpha = 0.25f))
                .clip(CircleShape)
                .background(Color.White)
                .border(3.5.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            centerContent()
        }
    }
}

@Composable
fun CategoryChipBadge(
    label: String,
    modifier: Modifier = Modifier,
    backgroundColor: Color = PrimaryCoralSoft,
    contentColor: Color = PrimaryCoral
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = backgroundColor,
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                color = contentColor,
                fontWeight = FontWeight.Bold
            ),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun SocialRoundButton(
    label: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.White,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, Color(0xFFF3E7EE)),
        modifier = modifier.size(52.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accentColor
            )
        }
    }
}

@Composable
fun ProgressDots(
    total: Int,
    currentIndex: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(total) { index ->
            val selected = index == currentIndex
            Box(
                modifier = Modifier
                    .height(7.dp)
                    .width(if (selected) 24.dp else 7.dp)
                    .clip(CircleShape)
                    .background(if (selected) PrimaryCoral else AccentLavender)
            )
        }
    }
}

@Composable
fun SettingsCircleButton(
    onClick: () -> Unit,
    accentColor: Color = PrimaryCoral,
    isSelected: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (isSelected) accentColor else Color.White.copy(alpha = 0.88f),
        shadowElevation = 4.dp,
        modifier = modifier.size(44.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = IkappIcons.Settings,
                contentDescription = "Ayarlar",
                tint = if (isSelected) Color.White else accentColor,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun ProfileAvatarCircle(
    displayName: String,
    avatarBase64: String?,
    size: Dp,
    accentColor: Color = PrimaryCoral,
    softColor: Color = PrimaryCoralSoft,
    borderColor: Color? = Color.White,
    borderWidth: Dp = 2.dp,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(avatarBase64) {
        avatarBase64?.let(MediaHelper::decodeBase64ToBitmap)
    }
    val borderModifier = if (borderColor != null && borderWidth > 0.dp) {
        Modifier.border(borderWidth, borderColor, CircleShape)
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .then(borderModifier)
            .background(softColor),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = displayName.trim().take(1).uppercase().ifEmpty { "?" },
                style = MaterialTheme.typography.headlineMedium.copy(
                    color = accentColor,
                    fontSize = (size.value * 0.42f).sp
                )
            )
        }
    }
}
