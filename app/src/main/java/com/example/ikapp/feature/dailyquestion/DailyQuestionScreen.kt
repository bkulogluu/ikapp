package com.example.ikapp.feature.dailyquestion

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ikapp.core.data.RepoResult
import com.example.ikapp.core.designsystem.CategoryChipBadge
import com.example.ikapp.core.designsystem.CoralPillButton
import com.example.ikapp.core.designsystem.GlassCard
import com.example.ikapp.core.designsystem.IkappIcons
import com.example.ikapp.core.designsystem.LocalFoldableMetrics
import com.example.ikapp.core.designsystem.PillTextField
import com.example.ikapp.core.designsystem.SettingsCircleButton
import com.example.ikapp.core.model.CustomQuestionItem
import com.example.ikapp.core.model.DailyQuestionHistoryItem
import com.example.ikapp.core.model.DailyQuestionState
import com.example.ikapp.ui.theme.AccentMint
import com.example.ikapp.ui.theme.ErrorRose
import com.example.ikapp.ui.theme.InkPrimary
import com.example.ikapp.ui.theme.InkSecondary
import com.example.ikapp.ui.theme.PrimaryCoral
import com.example.ikapp.ui.theme.PrimaryCoralSoft
import com.example.ikapp.ui.theme.SuccessGreen
import com.example.ikapp.ui.theme.SurfacePill

/**
 * Günün Sorusu ekranı — İki taraf da yazmadan cevaplar kilitli kalır.
 */
@Composable
fun DailyQuestionScreen(
    myName: String,
    partnerName: String,
    isRemoteMode: Boolean,
    todayQuestion: DailyQuestionState?,
    history: List<DailyQuestionHistoryItem>,
    customQuestions: List<CustomQuestionItem>,
    onSubmitAnswer: suspend (String) -> RepoResult<Unit>,
    onSimulatePartnerReply: () -> Unit,
    onCreateCustomQuestion: suspend (String, String) -> RepoResult<Unit>,
    onAnswerCustomQuestion: suspend (String, String) -> RepoResult<Unit>,
    onDeleteCustomQuestion: suspend (String) -> RepoResult<Unit>,
    onSimulatePartnerCustomAnswer: (String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val foldable = LocalFoldableMetrics.current
    var answerInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }
    var showAddQuestionDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = foldable.maxContentWidth),
        contentPadding = PaddingValues(
            start = foldable.horizontalPadding,
            end = foldable.horizontalPadding,
            top = if (foldable.isCoverScreen) 8.dp else 12.dp,
            bottom = foldable.bottomNavClearance
        ),
        verticalArrangement = Arrangement.spacedBy(if (foldable.isCoverScreen) 10.dp else 14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(text = "Günün Sorusu", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        text = "Her gün yeni bir soru otomatik gelir; istersen kendi sorunu da sor.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CoralPillButton(
                        text = "Soru Sor",
                        leadingIcon = IkappIcons.Plus,
                        height = 42.dp,
                        contentPadding = PaddingValues(horizontal = if (foldable.isCompactWidth) 10.dp else 14.dp),
                        onClick = { showAddQuestionDialog = true }
                    )
                    SettingsCircleButton(onClick = onOpenSettings)
                }
            }
        }

        if (todayQuestion != null) {
            item {
                GlassCard(cornerRadius = 28.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CategoryChipBadge(
                            label = todayQuestion.category,
                            backgroundColor = PrimaryCoralSoft,
                            contentColor = PrimaryCoral
                        )
                        CategoryChipBadge(
                            label = if (todayQuestion.isUnlocked) "Açıldı ✓" else "Kilitli",
                            backgroundColor = if (todayQuestion.isUnlocked) AccentMint else PrimaryCoralSoft,
                            contentColor = if (todayQuestion.isUnlocked) SuccessGreen else PrimaryCoral
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = todayQuestion.questionText,
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Spacer(Modifier.height(18.dp))

                    if (todayQuestion.myAnswer == null) {
                        // Kullanıcı henüz cevaplamadı
                        PillTextField(
                            value = answerInput,
                            onValueChange = {
                                answerInput = it
                                errorMessage = null
                            },
                            placeholder = "Cevabını buraya yaz...",
                            singleLine = false,
                            minLines = 3,
                            maxLines = 5
                        )
                        if (errorMessage != null) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium.copy(color = ErrorRose)
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        CoralPillButton(
                            text = if (submitting) "Gönderiliyor..." else "Cevabımı Gönder",
                            leadingIcon = IkappIcons.Heart,
                            enabled = answerInput.trim().length >= 2 && !submitting,
                            onClick = {
                                submitting = true
                                scope.launch {
                                    when (val res = onSubmitAnswer(answerInput)) {
                                        is RepoResult.Error -> errorMessage = res.message
                                        is RepoResult.Success -> {
                                            answerInput = ""
                                            errorMessage = null
                                        }
                                    }
                                    submitting = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        // Kullanıcının cevabı gönderildi
                        AnswerBubble(
                            author = "$myName (Sen)",
                            text = todayQuestion.myAnswer,
                            background = SurfacePill
                        )
                        Spacer(Modifier.height(12.dp))

                        // Eşin cevabı — yalnızca kilit açıldıysa gösterilir!
                        if (todayQuestion.isUnlocked) {
                            AnimatedVisibility(
                                visible = true,
                                enter = fadeIn() + scaleIn()
                            ) {
                                AnswerBubble(
                                    author = partnerName,
                                    text = todayQuestion.partnerAnswer.orEmpty(),
                                    background = PrimaryCoralSoft,
                                    accent = PrimaryCoral
                                )
                            }
                        } else {
                            // Kilitli durum kartı
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(PrimaryCoralSoft.copy(alpha = 0.65f))
                                    .padding(16.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(Color.White),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = IkappIcons.Lock,
                                            contentDescription = null,
                                            tint = PrimaryCoral,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "$partnerName'in cevabı bekleniyor",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "Cevabını gönderdiği an ikinizin de kilidi otomatik açılır.",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                            }
                            if (!isRemoteMode) {
                                Spacer(Modifier.height(6.dp))
                                TextButton(
                                    onClick = onSimulatePartnerReply,
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                ) {
                                    Text(
                                        text = "Demo: $partnerName'in cevabını simüle et",
                                        style = MaterialTheme.typography.labelMedium.copy(color = PrimaryCoral)
                                    )
                                }
                            }
                        }
                    }

                    // Kullanıcı cevaplamadan önce eşin cevapladığını göstermek istersen (kilit hâlâ kapalı!)
                    if (todayQuestion.myAnswer == null && todayQuestion.partnerHasAnswered) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = IkappIcons.Lock,
                                contentDescription = null,
                                tint = PrimaryCoral,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "$partnerName cevapladı — kilidi açmak için sen de yaz!",
                                style = MaterialTheme.typography.labelMedium.copy(color = PrimaryCoral)
                            )
                        }
                    }
                }
            }
        }

        if (customQuestions.isNotEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Özel Sorularınız",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Eklediğiniz sorular da iki taraf cevaplayana kadar kilitli kalır.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            items(customQuestions, key = { it.id }) { q ->
                CustomQuestionCard(
                    question = q,
                    myName = myName,
                    partnerName = partnerName,
                    isRemoteMode = isRemoteMode,
                    onSubmitAnswer = { ans -> onAnswerCustomQuestion(q.id, ans) },
                    onDelete = { onDeleteCustomQuestion(q.id) },
                    onSimulatePartnerAnswer = { onSimulatePartnerCustomAnswer(q.id) }
                )
            }
        }

        if (history.isNotEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Geçmiş Cevaplarınız",
                    style = MaterialTheme.typography.titleLarge
                )
            }
            items(history, key = { it.dateKey }) { item ->
                GlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CategoryChipBadge(
                            label = item.category,
                            backgroundColor = SurfacePill,
                            contentColor = InkSecondary
                        )
                        Text(
                            text = item.dateKey,
                            style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(text = item.questionText, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    AnswerBubble(author = myName, text = item.myAnswer, background = SurfacePill)
                    Spacer(Modifier.height(8.dp))
                    AnswerBubble(
                        author = partnerName,
                        text = item.partnerAnswer,
                        background = PrimaryCoralSoft.copy(alpha = 0.7f),
                        accent = PrimaryCoral
                    )
                }
            }
        }
    }
    }

    if (showAddQuestionDialog) {
        AddCustomQuestionDialog(
            onDismiss = { showAddQuestionDialog = false },
            onCreate = { text, category ->
                val res = onCreateCustomQuestion(text, category)
                if (res is RepoResult.Success) {
                    showAddQuestionDialog = false
                }
                res
            }
        )
    }
}

@Composable
private fun CustomQuestionCard(
    question: CustomQuestionItem,
    myName: String,
    partnerName: String,
    isRemoteMode: Boolean,
    onSubmitAnswer: suspend (String) -> RepoResult<Unit>,
    onDelete: suspend () -> RepoResult<Unit>,
    onSimulatePartnerAnswer: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var draft by remember(question.id) { mutableStateOf("") }
    var busy by remember(question.id) { mutableStateOf(false) }
    var err by remember(question.id) { mutableStateOf<String?>(null) }

    GlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                CategoryChipBadge(
                    label = question.category,
                    backgroundColor = PrimaryCoralSoft,
                    contentColor = PrimaryCoral
                )
                Text(
                    text = "${if (question.isCreatedByMe) "Sen" else question.creatorName} sordu",
                    style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary),
                    maxLines = 1
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CategoryChipBadge(
                    label = if (question.isUnlocked) "Açıldı ✓" else "Kilitli",
                    backgroundColor = if (question.isUnlocked) AccentMint else PrimaryCoralSoft,
                    contentColor = if (question.isUnlocked) SuccessGreen else PrimaryCoral
                )
                if (question.isCreatedByMe) {
                    Surface(
                        onClick = {
                            if (busy) return@Surface
                            busy = true
                            scope.launch {
                                val res = onDelete()
                                if (res is RepoResult.Error) err = res.message
                                busy = false
                            }
                        },
                        shape = CircleShape,
                        color = SurfacePill,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = IkappIcons.Trash,
                                contentDescription = "Soruyu sil",
                                tint = ErrorRose,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = question.questionText,
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(Modifier.height(12.dp))

        if (question.myAnswer == null) {
            PillTextField(
                value = draft,
                onValueChange = {
                    draft = it
                    err = null
                },
                placeholder = "Cevabını buraya yaz...",
                singleLine = false,
                minLines = 2,
                maxLines = 4
            )
            if (err != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = err.orEmpty(),
                    style = MaterialTheme.typography.labelMedium.copy(color = ErrorRose)
                )
            }
            Spacer(Modifier.height(10.dp))
            CoralPillButton(
                text = if (busy) "Gönderiliyor..." else "Cevabımı Gönder",
                height = 44.dp,
                enabled = draft.trim().length >= 2 && !busy,
                onClick = {
                    busy = true
                    scope.launch {
                        when (val res = onSubmitAnswer(draft)) {
                            is RepoResult.Error -> err = res.message
                            is RepoResult.Success -> {
                                draft = ""
                                err = null
                            }
                        }
                        busy = false
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            if (question.partnerHasAnswered) {
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = IkappIcons.Lock,
                        contentDescription = null,
                        tint = PrimaryCoral,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "$partnerName cevapladı — kilidi açmak için sen de yaz!",
                        style = MaterialTheme.typography.labelMedium.copy(color = PrimaryCoral)
                    )
                }
            }
        } else {
            AnswerBubble(
                author = "$myName (Sen)",
                text = question.myAnswer,
                background = SurfacePill
            )
            Spacer(Modifier.height(8.dp))
            if (question.isUnlocked) {
                AnswerBubble(
                    author = partnerName,
                    text = question.partnerAnswer.orEmpty(),
                    background = PrimaryCoralSoft,
                    accent = PrimaryCoral
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(PrimaryCoralSoft.copy(alpha = 0.65f))
                        .padding(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = IkappIcons.Lock,
                            contentDescription = null,
                            tint = PrimaryCoral,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "$partnerName'in cevabı bekleniyor. Yazınca ikinizin de kilidi açılır.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                if (!isRemoteMode) {
                    Spacer(Modifier.height(4.dp))
                    TextButton(
                        onClick = onSimulatePartnerAnswer,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(
                            text = "Demo: $partnerName'in cevabını simüle et",
                            style = MaterialTheme.typography.labelMedium.copy(color = PrimaryCoral)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddCustomQuestionDialog(
    onDismiss: () -> Unit,
    onCreate: suspend (questionText: String, category: String) -> RepoResult<Unit>
) {
    val scope = rememberCoroutineScope()
    val categories = listOf("Özel", "Derin Bağ", "Eğlenceli", "Gelecek")
    var questionText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(categories.first()) }
    var busy by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = Color(0xFFFDF7FA),
        shape = RoundedCornerShape(28.dp),
        title = { Text("Yeni Soru Ekle", style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Bu soru eşine de düşecek ve ikiniz de yazmadan cevaplar açılmayacak.",
                    style = MaterialTheme.typography.bodyMedium
                )
                PillTextField(
                    value = questionText,
                    onValueChange = {
                        if (it.length <= 240) questionText = it
                        errorMsg = null
                    },
                    placeholder = "Eşine sormak istediğin soru...",
                    singleLine = false,
                    minLines = 3,
                    maxLines = 5
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { cat ->
                                val selected = selectedCategory == cat
                                Surface(
                                    onClick = { selectedCategory = cat },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) PrimaryCoralSoft else SurfacePill,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 9.dp)
                                    ) {
                                        Text(
                                            text = cat,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                color = if (selected) PrimaryCoral else InkSecondary,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            textAlign = TextAlign.Center,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.labelMedium.copy(color = ErrorRose)
                    )
                }
            }
        },
        confirmButton = {
            CoralPillButton(
                text = if (busy) "Ekleniyor..." else "Ekle",
                height = 44.dp,
                enabled = questionText.trim().length >= 5 && !busy,
                onClick = {
                    busy = true
                    scope.launch {
                        when (val res = onCreate(questionText, selectedCategory)) {
                            is RepoResult.Error -> errorMsg = res.message
                            is RepoResult.Success -> errorMsg = null
                        }
                        busy = false
                    }
                }
            )
        },
        dismissButton = {
            TextButton(onClick = { if (!busy) onDismiss() }) {
                Text("Vazgeç", color = InkSecondary)
            }
        }
    )
}

@Composable
private fun AnswerBubble(
    author: String,
    text: String,
    background: Color,
    accent: Color = InkSecondary
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(background)
            .padding(14.dp)
    ) {
        Text(
            text = author,
            style = MaterialTheme.typography.labelMedium.copy(
                color = accent,
                fontWeight = FontWeight.Bold
            )
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge.copy(color = InkPrimary)
        )
    }
}
