package com.example.ikapp.feature.together

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ikapp.core.data.RepoResult
import com.example.ikapp.core.model.BucketCategory
import com.example.ikapp.core.model.BucketListItem
import com.example.ikapp.core.model.CompanionType
import com.example.ikapp.core.model.CoupleCompanionState
import com.example.ikapp.core.model.QuizPackResult
import com.example.ikapp.core.model.TimeCapsuleItem
import com.example.ikapp.ui.theme.InkSecondary
import com.example.ikapp.ui.theme.PrimaryCoral

enum class TogetherSubTab(val label: String) {
    COMPANION("Evcil"),
    WHEEL("Çark"),
    CAPSULE("Kapsül"),
    QUIZ("Test")
}

@Composable
fun TogetherHubScreen(
    selectedTab: TogetherSubTab,
    onSelectTab: (TogetherSubTab) -> Unit,
    myName: String,
    partnerName: String,
    isRemoteMode: Boolean,
    companion: CoupleCompanionState?,
    bucketItems: List<BucketListItem>,
    timeCapsules: List<TimeCapsuleItem>,
    quizResults: List<QuizPackResult>,
    onCareCompanion: suspend () -> RepoResult<Unit>,
    onUpdateCompanionConfig: suspend (CompanionType, String) -> RepoResult<Unit>,
    onSimulatePartnerCompanionCare: () -> Unit,
    onAddBucketItem: suspend (String, BucketCategory) -> RepoResult<Unit>,
    onToggleBucketItem: suspend (String) -> RepoResult<Unit>,
    onDeleteBucketItem: suspend (String) -> RepoResult<Unit>,
    onCreateTimeCapsule: suspend (String, String, String, Long) -> RepoResult<Unit>,
    onOpenTimeCapsule: suspend (String) -> RepoResult<String>,
    onDeleteTimeCapsule: suspend (String) -> RepoResult<Unit>,
    onSubmitQuizAnswers: suspend (String, List<Int>) -> RepoResult<Unit>,
    onSimulatePartnerQuizSubmission: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = 12.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Text(text = "Birlikte", style = MaterialTheme.typography.headlineLarge)
            Text(
                text = "Ortak bitkinizi büyütün, çark çevirin, kapsül mühürleyin.",
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1
            )
            Spacer(Modifier.height(12.dp))

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xCCFFFFFF),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TogetherSubTab.entries.forEach { tab ->
                        val active = tab == selectedTab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (active) PrimaryCoral else Color.Transparent)
                                .clickable { onSelectTab(tab) }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (active) Color.White else InkSecondary,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        when (selectedTab) {
            TogetherSubTab.COMPANION -> CompanionTabContent(
                partnerName = partnerName,
                isRemoteMode = isRemoteMode,
                companion = companion ?: CoupleCompanionState(),
                onCare = onCareCompanion,
                onUpdateConfig = onUpdateCompanionConfig,
                onSimulatePartnerCare = onSimulatePartnerCompanionCare,
                modifier = Modifier.weight(1f)
            )
            TogetherSubTab.WHEEL -> BucketAndWheelTabContent(
                items = bucketItems,
                onAddItem = onAddBucketItem,
                onToggleItem = onToggleBucketItem,
                onDeleteItem = onDeleteBucketItem,
                modifier = Modifier.weight(1f)
            )
            TogetherSubTab.CAPSULE -> TimeCapsuleTabContent(
                myName = myName,
                capsules = timeCapsules,
                onCreateCapsule = onCreateTimeCapsule,
                onOpenCapsule = onOpenTimeCapsule,
                onDeleteCapsule = onDeleteTimeCapsule,
                modifier = Modifier.weight(1f)
            )
            TogetherSubTab.QUIZ -> RelationshipQuizTabContent(
                myName = myName,
                partnerName = partnerName,
                isRemoteMode = isRemoteMode,
                results = quizResults,
                onSubmitAnswers = onSubmitQuizAnswers,
                onSimulatePartnerSubmission = onSimulatePartnerQuizSubmission,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
