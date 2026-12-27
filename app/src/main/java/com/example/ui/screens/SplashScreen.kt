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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.BrandLogoEmblem
import com.example.ui.components.SandboxBadge
import com.example.ui.localization.LuxoraStrings
import com.example.ui.theme.LuxoraCyan
import com.example.ui.theme.LuxoraObsidian
import com.example.ui.theme.LuxoraTextSecondary
import com.example.ui.theme.LuxoraWhite

@Composable
fun SplashScreen(strings: LuxoraStrings) {
    val alpha = remember { Animatable(0f) }
    val scale = remember { Animatable(0.86f) }

    LaunchedEffect(Unit) {
        alpha.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
        scale.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_splash_bg_1798340733013)
    } else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LuxoraObsidian)
    ) {
        AsyncImage(
            model = R.drawable.img_splash_bg_1798340733013,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            LuxoraObsidian.copy(alpha = 0.2f),
                            LuxoraObsidian.copy(alpha = 0.58f),
                            LuxoraObsidian.copy(alpha = 0.35f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp)
                .alpha(alpha.value)
                .scale(scale.value),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BrandLogoEmblem(size = 96.dp, animated = true)
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = "LUXORA NEXUS",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp
                ),
                color = LuxoraWhite,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = strings.brandTagline,
                style = MaterialTheme.typography.bodyMedium,
                color = LuxoraTextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(18.dp))
            SandboxBadge(text = strings.sandboxBadge)
            Spacer(modifier = Modifier.height(36.dp))
            LinearProgressIndicator(
                color = LuxoraCyan,
                trackColor = Color.White.copy(alpha = 0.12f),
                modifier = Modifier
                    .width(148.dp)
                    .height(3.dp)
                    .clip(CircleShape)
            )
        }
    }
}
