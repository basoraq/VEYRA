package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.VeyraBackground
import com.example.ui.theme.VeyraPrimary
import com.example.ui.theme.VeyraSecondary
import com.example.ui.theme.VeyraText
import com.example.ui.theme.VeyraTextMuted
import kotlinx.coroutines.delay

@Composable
fun VeyraSplashScreen(
    onFinished: () -> Unit
) {
    val lightProgress = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.76f) }
    val logoAlpha = remember { Animatable(0f) }
    var showWordmark by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        lightProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing)
        )
        logoAlpha.animateTo(1f, tween(450))
        logoScale.animateTo(1f, tween(550, easing = FastOutSlowInEasing))
        showWordmark = true
        delay(1050)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VeyraBackground),
        contentAlignment = Alignment.Center
    ) {
        // Volumetric Cinema Projector Light Beams
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val p = lightProgress.value

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        VeyraPrimary.copy(alpha = 0.28f * p),
                        VeyraSecondary.copy(alpha = 0.10f * p),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.43f),
                    radius = (w * 0.65f * p).coerceAtLeast(1f)
                ),
                center = Offset(w * 0.5f, h * 0.43f),
                radius = w * 0.7f
            )

            val beamPath = Path().apply {
                moveTo(w * 0.5f, 0f)
                lineTo(w * (0.5f - 0.36f * p), h * 0.55f)
                lineTo(w * (0.5f + 0.36f * p), h * 0.55f)
                close()
            }
            drawPath(
                path = beamPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        VeyraPrimary.copy(alpha = 0.18f * p),
                        Color.Transparent
                    )
                )
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .scale(logoScale.value)
                    .alpha(logoAlpha.value)
                    .clip(RoundedCornerShape(30.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.veyra_icon_art),
                    contentDescription = "VEYRA Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            AnimatedVisibility(
                visible = showWordmark,
                enter = fadeIn(tween(500)) + slideInVertically(tween(500)) { it / 3 },
                exit = fadeOut()
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "VEYRA",
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 40.sp,
                        letterSpacing = 10.sp,
                        color = VeyraText
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "YOUR PERSONAL ENTERTAINMENT INTELLIGENCE",
                        style = MaterialTheme.typography.labelSmall,
                        color = VeyraPrimary,
                        letterSpacing = 1.6.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(28.dp))
                    LinearProgressIndicator(
                        modifier = Modifier
                            .size(width = 140.dp, height = 3.dp)
                            .clip(RoundedCornerShape(99.dp)),
                        color = VeyraPrimary,
                        trackColor = VeyraTextMuted.copy(alpha = 0.18f)
                    )
                }
            }
        }
    }
}
