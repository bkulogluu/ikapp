package com.example.ikapp.core.designsystem

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ikapp.ui.theme.PrimaryCoral

/**
 * Pastel vektörel çift illüstrasyonları (referans görsel stiline uyumlu).
 * İleride PNG/WebP illüstrasyonlar üretildiğinde yalnızca bu dosyadan değiştirilebilir.
 */
@Composable
fun CoupleAvatarIllustration(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFFFFDCE5), Color(0xFFE7D4F5))
                )
            )
    ) {
        val w = size.width
        val h = size.height

        // Yumuşak arka plan güneşi
        drawCircle(
            color = Color(0x88FFF6DC),
            radius = w * 0.36f,
            center = Offset(w * 0.5f, h * 0.34f)
        )

        // Sol figür (krem kazak)
        drawRoundRect(
            color = Color(0xFFF3E6E0),
            topLeft = Offset(w * 0.14f, h * 0.58f),
            size = Size(w * 0.38f, h * 0.45f),
            cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
        )
        // Sağ figür (pudra pembe kazak)
        drawRoundRect(
            color = Color(0xFFF5BAC8),
            topLeft = Offset(w * 0.48f, h * 0.62f),
            size = Size(w * 0.38f, h * 0.42f),
            cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
        )

        // Saçlar arka plan
        drawCircle(color = Color(0xFF4A2E2A), radius = w * 0.19f, center = Offset(w * 0.36f, h * 0.40f))
        drawCircle(color = Color(0xFF6B3E33), radius = w * 0.18f, center = Offset(w * 0.62f, h * 0.45f))

        // Yüzler
        drawCircle(color = Color(0xFFFFDEC9), radius = w * 0.145f, center = Offset(w * 0.37f, h * 0.44f))
        drawCircle(color = Color(0xFFFFE4D2), radius = w * 0.135f, center = Offset(w * 0.61f, h * 0.48f))

        // Kahküller
        drawArc(
            color = Color(0xFF4A2E2A),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(w * 0.22f, h * 0.29f),
            size = Size(w * 0.29f, h * 0.17f)
        )
        drawArc(
            color = Color(0xFF6B3E33),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(w * 0.47f, h * 0.34f),
            size = Size(w * 0.28f, h * 0.15f)
        )

        // Mutlu kapalı gözler ve yanak allıkları
        val eyeStroke = Stroke(width = w * 0.02f, cap = StrokeCap.Round)
        drawArc(
            color = Color(0xFF3E2623),
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(w * 0.33f, h * 0.43f),
            size = Size(w * 0.07f, h * 0.04f),
            style = eyeStroke
        )
        drawArc(
            color = Color(0xFF3E2623),
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(w * 0.57f, h * 0.47f),
            size = Size(w * 0.07f, h * 0.04f),
            style = eyeStroke
        )
        drawCircle(color = Color(0x66EF7479), radius = w * 0.032f, center = Offset(w * 0.31f, h * 0.48f))
        drawCircle(color = Color(0x66EF7479), radius = w * 0.032f, center = Offset(w * 0.66f, h * 0.52f))

        // Küçük kalp üstte
        drawMiniHeart(
            center = Offset(w * 0.50f, h * 0.20f),
            size = w * 0.13f,
            color = PrimaryCoral
        )
    }
}

/**
 * Onboarding 2 için sarılan çift + yörünge ikon rozetleri sahnesi.
 */
@Composable
fun EmbracingCoupleHero(
    modifier: Modifier = Modifier,
    size: Dp = 285.dp
) {
    val infinite = rememberInfiniteTransition(label = "heroFloat")
    val bob by infinite.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(2400), RepeatMode.Reverse),
        label = "bob"
    )

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        // Hafif halo ve orbital çizgiler
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x99FFFFFF), Color(0x22FFFFFF), Color.Transparent),
                    center = c,
                    radius = this.size.minDimension * 0.48f
                ),
                radius = this.size.minDimension * 0.48f,
                center = c
            )
            drawCircle(
                color = Color(0x99FFFFFF),
                radius = this.size.minDimension * 0.42f,
                center = c,
                style = Stroke(width = 2f)
            )
            // Çiftin sıcak gövde çizimi
            val w = this.size.width
            val h = this.size.height

            // Sol karakter gövde (krem kazak)
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFF3E4DE), Color(0xFFE0CFC8))),
                topLeft = Offset(w * 0.24f, h * 0.46f),
                size = Size(w * 0.28f, h * 0.40f),
                cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
            )
            // Sağ karakter gövde (pastel pembe kazak)
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFF8BAC9), Color(0xFFEFA1B5))),
                topLeft = Offset(w * 0.46f, h * 0.50f),
                size = Size(w * 0.28f, h * 0.36f),
                cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
            )
            // Sarılan kol
            drawRoundRect(
                color = Color(0xFFEEE0DA),
                topLeft = Offset(w * 0.44f, h * 0.60f),
                size = Size(w * 0.24f, h * 0.09f),
                cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
            )
            // Birleşen eller
            drawCircle(color = Color(0xFFFFDCC7), radius = w * 0.042f, center = Offset(w * 0.47f, h * 0.66f))
            drawCircle(color = Color(0xFFFFE5D4), radius = w * 0.04f, center = Offset(w * 0.51f, h * 0.66f))

            // Saç arka katman
            drawCircle(color = Color(0xFF4F2F28), radius = w * 0.13f, center = Offset(w * 0.40f, h * 0.30f))
            drawCircle(color = Color(0xFF6B3E31), radius = w * 0.125f, center = Offset(w * 0.57f, h * 0.36f))
            // Uzun dalgalı saç detayı
            drawRoundRect(
                color = Color(0xFF6B3E31),
                topLeft = Offset(w * 0.55f, h * 0.38f),
                size = Size(w * 0.16f, h * 0.22f),
                cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
            )
            // Yüzler
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFFFEADF), Color(0xFFF6D1BD)),
                    center = Offset(w * 0.39f, h * 0.32f),
                    radius = w * 0.13f
                ),
                radius = w * 0.105f,
                center = Offset(w * 0.41f, h * 0.34f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFFFECE2), Color(0xFFF7D5C2)),
                    center = Offset(w * 0.55f, h * 0.37f),
                    radius = w * 0.12f
                ),
                radius = w * 0.095f,
                center = Offset(w * 0.56f, h * 0.39f)
            )
            // Ön saçlar
            drawArc(
                color = Color(0xFF4F2F28),
                startAngle = 175f,
                sweepAngle = 190f,
                useCenter = true,
                topLeft = Offset(w * 0.30f, h * 0.22f),
                size = Size(w * 0.22f, h * 0.12f)
            )
            drawArc(
                color = Color(0xFF6B3E31),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(w * 0.46f, h * 0.29f),
                size = Size(w * 0.20f, h * 0.10f)
            )
            // Gözler & gülümsemeler
            val smile = Stroke(width = w * 0.014f, cap = StrokeCap.Round)
            drawArc(
                color = Color(0xFF3E2623),
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(w * 0.38f, h * 0.33f),
                size = Size(w * 0.05f, h * 0.028f),
                style = smile
            )
            drawArc(
                color = Color(0xFF3E2623),
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(w * 0.39f, h * 0.37f),
                size = Size(w * 0.06f, h * 0.03f),
                style = smile
            )
            drawArc(
                color = Color(0xFF3E2623),
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(w * 0.53f, h * 0.38f),
                size = Size(w * 0.05f, h * 0.028f),
                style = smile
            )
            drawArc(
                color = Color(0xFF3E2623),
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(w * 0.53f, h * 0.42f),
                size = Size(w * 0.055f, h * 0.028f),
                style = smile
            )
            drawCircle(color = Color(0x66EF7479), radius = w * 0.022f, center = Offset(w * 0.36f, h * 0.37f))
            drawCircle(color = Color(0x66EF7479), radius = w * 0.022f, center = Offset(w * 0.60f, h * 0.42f))
        }

        // Yüzen pastel rozetler
        FloatingBadge(
            icon = IkappIcons.MessageHeart,
            tint = PrimaryCoral,
            modifier = Modifier.offset(x = (-82).dp, y = (-88 + bob).dp)
        )
        FloatingBadge(
            icon = IkappIcons.Calendar,
            tint = Color(0xFFCA7298),
            modifier = Modifier.offset(x = (-104).dp, y = (-18 - bob * 0.6f).dp)
        )
        FloatingBadge(
            icon = IkappIcons.Gift,
            tint = PrimaryCoral,
            modifier = Modifier.offset(x = (-88).dp, y = (54 + bob * 0.5f).dp)
        )
        FloatingBadge(
            icon = IkappIcons.Heart,
            tint = PrimaryCoral,
            modifier = Modifier.offset(x = (78).dp, y = (-84 - bob * 0.7f).dp)
        )
        FloatingBadge(
            icon = IkappIcons.Camera,
            tint = Color(0xFF9C72C9),
            modifier = Modifier.offset(x = (104).dp, y = (-12 + bob).dp)
        )
        FloatingBadge(
            icon = IkappIcons.Location,
            tint = Color(0xFFEA6E7E),
            modifier = Modifier.offset(x = (88).dp, y = (56 - bob * 0.6f).dp)
        )
    }
}

/**
 * Auth ekranı üstündeki kalp yapan çift illüstrasyonu.
 */
@Composable
fun HeartHandsCoupleHeader(
    modifier: Modifier = Modifier,
    height: Dp = 172.dp
) {
    val infinite = rememberInfiniteTransition(label = "heartPulse")
    val scale by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse),
        label = "pulse"
    )

    Box(modifier = modifier.size(width = 240.dp, height = height), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft arka glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xAAFFFFFF), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.55f),
                    radius = w * 0.44f
                ),
                radius = w * 0.44f,
                center = Offset(w * 0.5f, h * 0.55f)
            )

            // Üstteki yüzen mercan kalpler
            drawMiniHeart(Offset(w * 0.74f, h * 0.24f), w * 0.08f * scale, PrimaryCoral)
            drawMiniHeart(Offset(w * 0.25f, h * 0.30f), w * 0.055f * scale, Color(0xFFF5A0AB))

            // Sol & sağ gövde
            drawRoundRect(
                color = Color(0xFFF4EFEA),
                topLeft = Offset(w * 0.20f, h * 0.54f),
                size = Size(w * 0.30f, h * 0.46f),
                cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
            )
            drawRoundRect(
                color = Color(0xFFF6C2CE),
                topLeft = Offset(w * 0.48f, h * 0.58f),
                size = Size(w * 0.30f, h * 0.42f),
                cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
            )

            // Saçlar & yüzler
            drawCircle(color = Color(0xFF4D2E27), radius = w * 0.125f, center = Offset(w * 0.39f, h * 0.32f))
            drawCircle(color = Color(0xFF6B3E31), radius = w * 0.12f, center = Offset(w * 0.57f, h * 0.40f))
            drawCircle(color = Color(0xFFFFE2CF), radius = w * 0.105f, center = Offset(w * 0.41f, h * 0.37f))
            drawCircle(color = Color(0xFFFFE8D8), radius = w * 0.095f, center = Offset(w * 0.56f, h * 0.44f))

            drawArc(
                color = Color(0xFF4D2E27),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(w * 0.29f, h * 0.22f),
                size = Size(w * 0.23f, h * 0.16f)
            )
            drawArc(
                color = Color(0xFF6B3E31),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(w * 0.45f, h * 0.31f),
                size = Size(w * 0.21f, h * 0.14f)
            )

            // Kalp yapan eller
            drawMiniHeart(Offset(w * 0.47f, h * 0.72f), w * 0.12f * scale, PrimaryCoral)
            drawCircle(color = Color(0xFFFFDEC9), radius = w * 0.036f, center = Offset(w * 0.41f, h * 0.74f))
            drawCircle(color = Color(0xFFFFE6D6), radius = w * 0.036f, center = Offset(w * 0.53f, h * 0.74f))

            // Mutlu gözler
            val stroke = Stroke(width = w * 0.014f, cap = StrokeCap.Round)
            drawArc(
                color = Color(0xFF3E2623),
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(w * 0.39f, h * 0.36f),
                size = Size(w * 0.05f, h * 0.03f),
                style = stroke
            )
            drawArc(
                color = Color(0xFF3E2623),
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(w * 0.52f, h * 0.43f),
                size = Size(w * 0.045f, h * 0.028f),
                style = stroke
            )
        }
    }
}

@Composable
private fun FloatingBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(44.dp)
            .shadow(8.dp, CircleShape, ambientColor = Color(0x28C88EA6))
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.94f))
            .border(1.5.dp, Color(0xFFFFECF1), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMiniHeart(
    center: Offset,
    size: Float,
    color: Color
) {
    val path = Path().apply {
        moveTo(center.x, center.y + size * 0.45f)
        cubicTo(
            center.x - size * 0.72f, center.y + size * 0.05f,
            center.x - size * 0.58f, center.y - size * 0.56f,
            center.x, center.y - size * 0.14f
        )
        cubicTo(
            center.x + size * 0.58f, center.y - size * 0.56f,
            center.x + size * 0.72f, center.y + size * 0.05f,
            center.x, center.y + size * 0.45f
        )
        close()
    }
    drawPath(path = path, color = color)
}
