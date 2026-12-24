package com.example.ikapp.feature.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ikapp.core.designsystem.CoralPillButton
import com.example.ikapp.core.designsystem.CoupleAvatarIllustration
import com.example.ikapp.core.designsystem.EmbracingCoupleHero
import com.example.ikapp.core.designsystem.OrbitalMemoriesView
import com.example.ikapp.core.designsystem.PastelGradientBackground
import com.example.ikapp.core.designsystem.ProgressDots
import com.example.ikapp.core.designsystem.SwipeToStartButton
import com.example.ikapp.ui.theme.InkSecondary

/**
 * Referans görseldeki 2 ekranlı pastel tanıtım akışı.
 */
@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    var page by remember { mutableIntStateOf(0) }

    PastelGradientBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                if (page == 0) {
                    TextButton(onClick = onFinished) {
                        Text(
                            text = "Atla",
                            style = MaterialTheme.typography.labelLarge.copy(color = InkSecondary)
                        )
                    }
                } else {
                    Spacer(Modifier.height(48.dp))
                }
            }

            AnimatedContent(
                targetState = page,
                transitionSpec = {
                    (slideInHorizontally { if (targetState > initialState) it else -it } + fadeIn()) togetherWith
                        (slideOutHorizontally { if (targetState > initialState) -it else it } + fadeOut())
                },
                label = "onboardingPage",
                modifier = Modifier.weight(1f)
            ) { currentPage ->
                if (currentPage == 0) {
                    OnboardingOrbitalPage(
                        onNext = { page = 1 }
                    )
                } else {
                    OnboardingHeroPage(
                        onStart = onFinished
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingOrbitalPage(onNext: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(0.6f))
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            OrbitalMemoriesView(
                size = 300.dp,
                centerContent = { CoupleAvatarIllustration() }
            )
        }
        Spacer(Modifier.weight(1f))

        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Aşkı Her Gün\nYeniden Yaşa",
                style = MaterialTheme.typography.displaySmall
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Mesafeler ne kadar uzak olursa olsun en güzel anılarını sakla, her gün birbirini yeniden keşfet.",
                style = MaterialTheme.typography.bodyLarge
            )
            Spacer(Modifier.height(28.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ProgressDots(total = 2, currentIndex = 0)
                CoralPillButton(
                    text = "İleri",
                    onClick = onNext,
                    modifier = Modifier.width(136.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun OnboardingHeroPage(onStart: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(0.4f))
        EmbracingCoupleHero(size = 290.dp)
        Spacer(Modifier.weight(0.8f))

        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Her Gün Birlikte\nBüyüyen Bağ",
                style = MaterialTheme.typography.displaySmall
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Günün sorusuyla derinleş, buluşmaya kalan süreyi takip et ve ana ekran widget'ıyla hep yanında hisset.",
                style = MaterialTheme.typography.bodyLarge
            )
            Spacer(Modifier.height(26.dp))
            SwipeToStartButton(
                text = "Başlamak için kaydır",
                onComplete = onStart
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}
