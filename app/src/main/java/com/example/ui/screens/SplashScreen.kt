package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.ui.components.ElectroHomeLogoBadge
import com.example.ui.theme.AutomationTurquoise
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectroHomeThemeExtras
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
    appName: String,
    onFinished: () -> Unit
) {
    val extra = ElectroHomeThemeExtras.colors
    val scale = remember { Animatable(0.84f) }
    val alpha = remember { Animatable(0f) }
    val latestOnFinished by rememberUpdatedState(onFinished)

    LaunchedEffect(Unit) {
        launch {
            scale.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
        }
        launch {
            alpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
        }
        delay(950)
        latestOnFinished()
    }

    val bgBrush = if (extra.isDark) {
        Brush.verticalGradient(
            listOf(Color(0xFF060E1B), Color(0xFF0B2545), Color(0xFF08111F))
        )
    } else {
        Brush.verticalGradient(
            listOf(Color(0xFF091D38), DeepNavy, Color(0xFF103E70))
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush),
        contentAlignment = Alignment.Center
    ) {
        // Subtle radial glow behind logo (draw-phase only, zero per-frame recomposition)
        Box(
            modifier = Modifier
                .size(280.dp)
                .graphicsLayer { this.alpha = alpha.value * 0.35f }
                .background(
                    Brush.radialGradient(
                        listOf(ElectricCyan.copy(alpha = 0.5f), Color.Transparent)
                    )
                )
        )

        Column(
            modifier = Modifier
                .graphicsLayer {
                    this.alpha = alpha.value
                    scaleX = scale.value
                    scaleY = scale.value
                }
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            ElectroHomeLogoBadge(
                size = 96.dp,
                modifier = Modifier.clip(RoundedCornerShape(26.dp))
            )
            Spacer(modifier = Modifier.height(20.dp))
            val split = if (appName.equals("ElectroHome", ignoreCase = true)) 7 else -1
            if (split > 0) {
                Box {
                    androidx.compose.foundation.layout.Row {
                        Text(
                            text = appName.substring(0, split),
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 34.sp),
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = appName.substring(split),
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 34.sp),
                            color = ElectricCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                Text(
                    text = appName,
                    style = MaterialTheme.typography.displayMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Diseñá · Planificá · Automatizá",
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.85f)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Instalaciones eléctricas, tableros y domótica",
                style = MaterialTheme.typography.bodySmall,
                color = AutomationTurquoise.copy(alpha = 0.9f)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 36.dp)
                .graphicsLayer { this.alpha = alpha.value * 0.75f },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "v${BuildConfig.VERSION_NAME} · Offline-first SQLite",
                fontFamily = MonoFontFamily,
                fontSize = 11.sp,
                color = Color.White.copy(alpha = 0.72f)
            )
        }
    }
}
