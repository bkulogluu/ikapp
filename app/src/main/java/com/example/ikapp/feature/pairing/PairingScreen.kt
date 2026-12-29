package com.example.ikapp.feature.pairing

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ikapp.core.data.JoinPairOutcome
import com.example.ikapp.core.data.RejoinPollOutcome
import com.example.ikapp.core.data.RepoResult
import com.example.ikapp.core.designsystem.CategoryChipBadge
import com.example.ikapp.core.designsystem.CoralPillButton
import com.example.ikapp.core.designsystem.GlassCard
import com.example.ikapp.core.designsystem.HeartHandsCoupleHeader
import com.example.ikapp.core.designsystem.IkappIcons
import com.example.ikapp.core.designsystem.OtpCodeInput
import com.example.ikapp.core.designsystem.PastelGradientBackground
import com.example.ikapp.core.designsystem.PillTextField
import com.example.ikapp.core.designsystem.SecondaryPillButton
import com.example.ikapp.core.model.PairingCodeInfo
import com.example.ikapp.core.model.PendingRejoinRequest
import com.example.ikapp.core.util.IkappFormatters
import com.example.ikapp.ui.theme.AccentMint
import com.example.ikapp.ui.theme.ErrorRose
import com.example.ikapp.ui.theme.InkPrimary
import com.example.ikapp.ui.theme.InkSecondary
import com.example.ikapp.ui.theme.PrimaryCoral
import com.example.ikapp.ui.theme.PrimaryCoralSoft
import com.example.ikapp.ui.theme.SuccessGreen
import com.example.ikapp.ui.theme.SurfacePill
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Kayıt / şifre gerektirmeyen doğrudan 2 kişilik kodla giriş ve eşleşme ekranı.
 * Cloudflare D1 adresi ayarlıysa canlı oda oluşturur / katılır; boşsa yerel demo çalışır.
 */
@Composable
fun PairingScreen(
    initialName: String,
    apiBaseUrl: String,
    isSyncing: Boolean,
    activeCode: PairingCodeInfo?,
    pendingRejoinRequest: PendingRejoinRequest?,
    onGenerateCode: suspend (displayName: String) -> RepoResult<PairingCodeInfo>,
    onRefreshCode: suspend () -> RepoResult<PairingCodeInfo>,
    onJoinWithCode: suspend (displayName: String, code: String) -> RepoResult<JoinPairOutcome>,
    onPollRejoinStatus: suspend () -> RepoResult<RejoinPollOutcome>,
    onCancelRejoin: suspend () -> RepoResult<Unit>,
    onConfigureBackend: suspend (String) -> RepoResult<Unit>,
    onClearBackend: () -> Unit,
    onDemoPair: (displayName: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var displayName by remember(initialName) { mutableStateOf(initialName) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Kod ile Gir, 1: Kod Oluştur
    var enteredCode by remember { mutableStateOf("") }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var showServerDialog by remember { mutableStateOf(false) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isRemote = apiBaseUrl.isNotBlank()

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    LaunchedEffect(pendingRejoinRequest?.requestId) {
        if (pendingRejoinRequest == null) return@LaunchedEffect
        selectedTab = 0
        while (true) {
            when (val res = onPollRejoinStatus()) {
                is RepoResult.Success -> when (res.data) {
                    RejoinPollOutcome.Pending -> Unit
                    is RejoinPollOutcome.Approved -> {
                        isError = false
                        feedbackMessage = null
                        break
                    }
                    RejoinPollOutcome.Rejected -> {
                        isError = true
                        feedbackMessage = "Eşin yeniden giriş isteğini reddetti."
                        break
                    }
                    RejoinPollOutcome.Expired -> {
                        isError = true
                        feedbackMessage = "Yeniden giriş isteğinin süresi doldu. Tekrar deneyebilirsin."
                        break
                    }
                    RejoinPollOutcome.Cancelled -> {
                        break
                    }
                }
                is RepoResult.Error -> Unit
            }
            delay(2_500L)
        }
    }

    PastelGradientBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Sağ üst sunucu modu rozeti (tek dokunuşla Cloudflare D1 bağla)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                CategoryChipBadge(
                    label = if (isRemote) "D1 Canlı ●" else "Yerel Demo • D1 Bağla",
                    backgroundColor = if (isRemote) AccentMint else Color.White.copy(alpha = 0.8f),
                    contentColor = if (isRemote) SuccessGreen else InkSecondary,
                    modifier = Modifier.clickable { showServerDialog = true }
                )
            }

            HeartHandsCoupleHeader(height = 158.dp)
            Spacer(Modifier.height(4.dp))

            Text(
                text = "Kod ile Bağlan",
                style = MaterialTheme.typography.headlineLarge,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Kayıt yok, şifre yok. Adını yaz ve 6 haneli kodla sadece ikinize özel alanı aç.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(16.dp))

            PillTextField(
                value = displayName,
                onValueChange = {
                    displayName = it
                    feedbackMessage = null
                },
                placeholder = "Adın (ör. Elif)",
                leadingIcon = IkappIcons.User
            )

            Spacer(Modifier.height(14.dp))

            // Sekme seçici
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = SurfacePill,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    listOf("Kod ile Gir", "Kod Oluştur").forEachIndexed { index, title ->
                        val selected = selectedTab == index
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(26.dp))
                                .background(if (selected) Color.White else Color.Transparent)
                                .clickable {
                                    selectedTab = index
                                    feedbackMessage = null
                                }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = if (selected) InkPrimary else InkSecondary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            if (selectedTab == 0) {
                val pending = pendingRejoinRequest
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    if (pending != null) {
                        val remainingMs = (pending.expiresAtMillis - nowMillis).coerceAtLeast(0L)
                        val formattedCode = if (pending.pairCode.length == 6) {
                            "${pending.pairCode.substring(0, 3)} ${pending.pairCode.substring(3, 6)}"
                        } else {
                            pending.pairCode
                        }
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(PrimaryCoralSoft)
                                .align(Alignment.CenterHorizontally),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = IkappIcons.Key,
                                contentDescription = null,
                                tint = PrimaryCoral,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Eşinin Onayı Bekleniyor",
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = formattedCode,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                letterSpacing = 4.sp,
                                color = PrimaryCoral
                            ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Bu kodda aktif bir oturum bulundu. Eşin onay verdiğinde otomatik olarak ortak alanınıza bağlanacaksın.",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = IkappIcons.Clock,
                                contentDescription = null,
                                tint = PrimaryCoral,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Kalan süre: ${IkappFormatters.formatMmSs(remainingMs)}",
                                style = MaterialTheme.typography.labelMedium.copy(color = PrimaryCoral)
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        SecondaryPillButton(
                            text = "İsteği İptal Et",
                            onClick = {
                                scope.launch {
                                    onCancelRejoin()
                                    isError = false
                                    feedbackMessage = "Yeniden giriş isteği iptal edildi."
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            text = "Eşinin gönderdiği 6 haneli kod",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                        Spacer(Modifier.height(16.dp))
                        OtpCodeInput(
                            code = enteredCode,
                            onCodeChange = {
                                enteredCode = it
                                feedbackMessage = null
                            }
                        )
                        Spacer(Modifier.height(18.dp))
                        CoralPillButton(
                            text = if (isSyncing) "Bağlanıyor..." else "Giriş Yap & Bağlan",
                            leadingIcon = IkappIcons.Heart,
                            enabled = enteredCode.length == 6 && !isSyncing,
                            onClick = {
                                scope.launch {
                                    when (val res = onJoinWithCode(displayName, enteredCode)) {
                                        is RepoResult.Error -> {
                                            isError = true
                                            feedbackMessage = res.message
                                        }
                                        is RepoResult.Success -> when (res.data) {
                                            is JoinPairOutcome.Joined -> {
                                                isError = false
                                                feedbackMessage = null
                                            }
                                            is JoinPairOutcome.PendingApproval -> {
                                                isError = false
                                                feedbackMessage = null
                                            }
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                val codeText = activeCode?.code
                val remainingMs = ((activeCode?.expiresAtMillis ?: 0L) - nowMillis).coerceAtLeast(0L)
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    if (codeText == null) {
                        Text(
                            text = "Yeni bir 6 haneli bağlantı kodu oluştur",
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(14.dp))
                        CoralPillButton(
                            text = if (isSyncing) "Oluşturuluyor..." else "Kod Oluştur",
                            enabled = !isSyncing,
                            onClick = {
                                if (displayName.trim().length < 2) {
                                    isError = true
                                    feedbackMessage = "Önce en az 2 harfli adını yaz."
                                    return@CoralPillButton
                                }
                                scope.launch {
                                    when (val res = onGenerateCode(displayName)) {
                                        is RepoResult.Error -> {
                                            isError = true
                                            feedbackMessage = res.message
                                        }
                                        is RepoResult.Success -> {
                                            isError = false
                                            feedbackMessage = if (isRemote) {
                                                "Kod D1 üzerinde oluşturuldu! Eşin katıldığında otomatik açılacak."
                                            } else {
                                                "Kod oluşturuldu (yerel demo modu)."
                                            }
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            text = "Bu kodu eşine gönder",
                            style = MaterialTheme.typography.labelMedium.copy(color = InkSecondary),
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "${codeText.substring(0, 3)} ${codeText.substring(3, 6)}",
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontSize = 38.sp,
                                letterSpacing = 6.sp,
                                color = InkPrimary
                            ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = IkappIcons.Clock,
                                contentDescription = null,
                                tint = PrimaryCoral,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Süre: ${IkappFormatters.formatMmSs(remainingMs)}" +
                                    if (isRemote) " • Eş bekleniyor..." else "",
                                style = MaterialTheme.typography.labelMedium.copy(color = PrimaryCoral)
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SecondaryPillButton(
                                text = "Kopyala",
                                leadingIcon = IkappIcons.Copy,
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("ikapp_code", codeText))
                                    isError = false
                                    feedbackMessage = "Kod panoya kopyalandı!"
                                },
                                modifier = Modifier.weight(1f)
                            )
                            CoralPillButton(
                                text = "Paylaş",
                                leadingIcon = IkappIcons.Share,
                                onClick = {
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "ikapp'ta benimle bağlanmak için kodun: $codeText (15 dk geçerli) ♡"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Kodu Paylaş"))
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        TextButton(
                            onClick = {
                                scope.launch {
                                    when (val res = onRefreshCode()) {
                                        is RepoResult.Error -> {
                                            isError = true
                                            feedbackMessage = res.message
                                        }
                                        is RepoResult.Success -> {
                                            isError = false
                                            feedbackMessage = "Yeni bağlantı kodu oluşturuldu."
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text(
                                text = "Yeni kod üret",
                                style = MaterialTheme.typography.labelMedium.copy(color = InkSecondary)
                            )
                        }
                    }
                }
            }

            if (feedbackMessage != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = feedbackMessage.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = if (isError) ErrorRose else SuccessGreen,
                        fontWeight = FontWeight.SemiBold
                    ),
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(16.dp))

            if (!isRemote) {
                GlassCard(
                    backgroundColor = Color(0x99FFFFFF),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onDemoPair(displayName.ifBlank { "Elif" }) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hızlı Önizleme (Demo)",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Tek cihazda uygulamayı görmek için Deniz ile bağlan.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = IkappIcons.ChevronRight,
                            contentDescription = null,
                            tint = PrimaryCoral
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    if (showServerDialog) {
        BackendUrlDialog(
            currentUrl = apiBaseUrl,
            onDismiss = { showServerDialog = false },
            onSaveAndTest = { url -> onConfigureBackend(url) },
            onUseOffline = {
                onClearBackend()
                showServerDialog = false
            }
        )
    }
}

@Composable
fun BackendUrlDialog(
    currentUrl: String,
    onDismiss: () -> Unit,
    onSaveAndTest: suspend (String) -> RepoResult<Unit>,
    onUseOffline: () -> Unit
) {
    var inputUrl by remember(currentUrl) { mutableStateOf(currentUrl) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var isErr by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFFFDF7FA),
        shape = RoundedCornerShape(28.dp),
        title = { Text("Cloudflare D1 Bağlantısı", style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Yayınladığın Worker adresini gir. Bağlantı /health ile test edilip kaydedilir.",
                    style = MaterialTheme.typography.bodyMedium
                )
                PillTextField(
                    value = inputUrl,
                    onValueChange = {
                        inputUrl = it
                        statusMsg = null
                    },
                    placeholder = "https://ikapp-api.ad.workers.dev"
                )
                if (statusMsg != null) {
                    Text(
                        text = statusMsg.orEmpty(),
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = if (isErr) ErrorRose else SuccessGreen
                        )
                    )
                }
                if (currentUrl.isNotBlank()) {
                    TextButton(onClick = onUseOffline) {
                        Text("Yerel Demo Moduna Dön", color = ErrorRose)
                    }
                }
            }
        },
        confirmButton = {
            CoralPillButton(
                text = if (testing) "Test..." else "Test Et & Kaydet",
                height = 44.dp,
                enabled = !testing && inputUrl.isNotBlank(),
                onClick = {
                    testing = true
                    scope.launch {
                        when (val res = onSaveAndTest(inputUrl)) {
                            is RepoResult.Error -> {
                                isErr = true
                                statusMsg = res.message
                                testing = false
                            }
                            is RepoResult.Success -> {
                                isErr = false
                                testing = false
                                onDismiss()
                            }
                        }
                    }
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Kapat", color = InkSecondary)
            }
        }
    )
}
