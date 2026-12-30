package com.example.ikapp

import com.example.ikapp.core.data.BackendConfig
import com.example.ikapp.core.data.CalendarCustomizationPolicy
import com.example.ikapp.core.data.CalendarPolicy
import com.example.ikapp.core.data.D1JsonParser
import com.example.ikapp.core.data.DailyAnswerLockPolicy
import com.example.ikapp.core.data.HomeBentoLayoutPolicy
import com.example.ikapp.core.data.HomeCustomizationPolicy
import com.example.ikapp.core.data.HomeDoodleShowcasePolicy
import com.example.ikapp.core.data.HomeLayoutBlock
import com.example.ikapp.core.data.HomePhotoShowcasePolicy
import com.example.ikapp.core.data.NudgeCooldownPolicy
import com.example.ikapp.core.data.PartnerNotificationPolicy
import com.example.ikapp.core.data.TouchSyncPolicy
import com.example.ikapp.core.data.VoiceNoteLockPolicy
import com.example.ikapp.core.designsystem.DevicePostureMode
import com.example.ikapp.core.designsystem.FoldableLayoutPolicy
import com.example.ikapp.core.model.CalendarAvailability
import com.example.ikapp.core.model.CalendarCategory
import com.example.ikapp.core.model.CalendarCustomization
import com.example.ikapp.core.model.CalendarEventItem
import com.example.ikapp.core.model.CalendarOwnerScope
import com.example.ikapp.core.model.CalendarPersonalColor
import com.example.ikapp.core.model.CalendarRecurrence
import com.example.ikapp.core.model.CalendarSectionType
import com.example.ikapp.core.model.DailyPhotoItem
import com.example.ikapp.core.model.HapticStrength
import com.example.ikapp.core.model.HomeCustomization
import com.example.ikapp.core.model.HomeSectionType
import com.example.ikapp.core.model.HomeThemePreset
import com.example.ikapp.core.security.PinCrypto
import com.example.ikapp.core.util.DoodleGeometry
import com.example.ikapp.core.util.DoodleStroke
import com.example.ikapp.core.util.DoodleStrokePoint
import com.example.ikapp.core.util.IkappFormatters
import com.example.ikapp.core.util.MediaHelper
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IkappUnitTest {

    @Test
    fun distanceBetweenIstanbulAndBerlin_isAccurate() {
        val km = IkappFormatters.calculateDistanceKm(
            lat1 = 41.0082,
            lng1 = 28.9784,
            lat2 = 52.5200,
            lng2 = 13.4050
        )
        assertTrue("Expected ~1737 km, got $km", km in 1720..1760)
    }

    @Test
    fun distanceBetweenSamePoint_isZero() {
        val km = IkappFormatters.calculateDistanceKm(41.0, 29.0, 41.0, 29.0)
        assertEquals(0, km)
    }

    @Test
    fun timeDifference_sameTimezone_returnsAyniSaat() {
        val label = IkappFormatters.calculateTimeDifferenceLabel(
            myTimezoneId = "Europe/Istanbul",
            partnerTimezoneId = "Europe/Istanbul"
        )
        assertEquals("Aynı saat", label)
    }

    @Test
    fun countdownBreakdown_futureAndPast() {
        val now = 1_700_000_000_000L
        val targetFuture = now + (2 * 86_400_000L) + (5 * 3_600_000L) + (30 * 60_000L) + 15_000L
        val future = IkappFormatters.formatCountdownBreakdown(targetFuture, now)
        assertFalse(future.isPast)
        assertEquals(2L, future.days)
        assertEquals(5L, future.hours)
        assertEquals(30L, future.minutes)
        assertEquals(15L, future.seconds)

        val targetPast = now - (1 * 86_400_000L)
        val past = IkappFormatters.formatCountdownBreakdown(targetPast, now)
        assertTrue(past.isPast)
        assertEquals(1L, past.days)
    }

    @Test
    fun pairingCode_generatesPaddedSixDigits() {
        assertEquals("000042", IkappFormatters.generateSixDigitCode { 42 })
        assertTrue(IkappFormatters.isValidPairingCode("123456"))
        assertFalse(IkappFormatters.isValidPairingCode("12345"))
        assertFalse(IkappFormatters.isValidPairingCode("12a456"))
    }

    @Test
    fun dailyAnswerLock_hidesPartnerAnswerUntilBothAnswer() {
        // 1) Eş cevaplamış, ben henüz yazmadım -> eşin cevabı GİZLİ kalmalı!
        val locked = DailyAnswerLockPolicy.buildState(
            questionId = "q1",
            dateKey = "2026-12-23",
            questionText = "Soru?",
            category = "Tanışma",
            rawMyAnswer = null,
            rawPartnerAnswer = "Gizli cevap"
        )
        assertTrue(locked.partnerHasAnswered)
        assertFalse(locked.isUnlocked)
        assertNull(locked.partnerAnswer)

        // 2) Ben cevapladım, eş henüz yazmadı -> kilitli
        val waiting = DailyAnswerLockPolicy.buildState(
            questionId = "q1",
            dateKey = "2026-12-23",
            questionText = "Soru?",
            category = "Tanışma",
            rawMyAnswer = "Benim cevabım",
            rawPartnerAnswer = "   "
        )
        assertFalse(waiting.partnerHasAnswered)
        assertFalse(waiting.isUnlocked)
        assertNull(waiting.partnerAnswer)

        // 3) İkimiz de cevapladık -> kilit AÇIK!
        val unlocked = DailyAnswerLockPolicy.buildState(
            questionId = "q1",
            dateKey = "2026-12-23",
            questionText = "Soru?",
            category = "Tanışma",
            rawMyAnswer = "Benim cevabım",
            rawPartnerAnswer = "Eşimin cevabı"
        )
        assertTrue(unlocked.isUnlocked)
        assertNotNull(unlocked.partnerAnswer)
        assertEquals("Eşimin cevabı", unlocked.partnerAnswer)
    }

    @Test
    fun pinCrypto_hashAndVerifyWithSalt() {
        val salt = PinCrypto.generateSalt()
        val hash = PinCrypto.hashPin("4826", salt)
        assertTrue(PinCrypto.verifyPin("4826", salt, hash))
        assertFalse(PinCrypto.verifyPin("0000", salt, hash))
        assertFalse(PinCrypto.verifyPin("4826", PinCrypto.generateSalt(), hash))
    }

    @Test
    fun backendConfig_normalizesAndValidatesUrls() {
        assertEquals("https://ikapp-api.demo.workers.dev", BackendConfig.normalizeBaseUrl("  ikapp-api.demo.workers.dev/  "))
        assertEquals("https://ikapp-api.demo.workers.dev", BackendConfig.normalizeBaseUrl("https://ikapp-api.demo.workers.dev///"))
        assertTrue(BackendConfig.isValidUrl("https://ikapp-api.demo.workers.dev"))
        assertFalse(BackendConfig.isValidUrl("   "))
        assertFalse(BackendConfig.isValidUrl("localhost"))
    }

    @Test
    fun d1JsonParser_masksPartnerAnswerWhenNotUnlocked() {
        val parsedLocked = D1JsonParser.buildQuestionDto(
            dateKey = "2026-12-23",
            rawMyAnswer = null,
            partnerHasAnswered = true,
            rawPartnerAnswer = "Sızmamalı"
        )
        assertFalse(parsedLocked.isUnlocked)
        assertTrue(parsedLocked.partnerHasAnswered)
        assertNull(parsedLocked.partnerAnswer)

        val parsedUnlocked = D1JsonParser.buildQuestionDto(
            dateKey = "2026-12-23",
            rawMyAnswer = "Benim cevabım",
            partnerHasAnswered = true,
            rawPartnerAnswer = "Eşimin cevabı"
        )
        assertTrue(parsedUnlocked.isUnlocked)
        assertEquals("Eşimin cevabı", parsedUnlocked.partnerAnswer)
    }

    @Test
    fun nudgeCooldownPolicy_calculatesRemainingSecondsCorrectly() {
        val now = 1_700_000_020_000L
        assertEquals(0, NudgeCooldownPolicy.remainingCooldownSeconds(0L, now))
        assertEquals(0, NudgeCooldownPolicy.remainingCooldownSeconds(now - 15_000L, now))
        assertEquals(0, NudgeCooldownPolicy.remainingCooldownSeconds(now - 20_000L, now))
        assertEquals(15, NudgeCooldownPolicy.remainingCooldownSeconds(now, now))
        assertEquals(10, NudgeCooldownPolicy.remainingCooldownSeconds(now - 5_000L, now))
        assertEquals(1, NudgeCooldownPolicy.remainingCooldownSeconds(now - 14_500L, now))
    }

    @Test
    fun voiceNoteLockPolicy_enforcesServerAndClientTimeLock() {
        val now = 1_700_000_000_000L
        val futureUnlock = now + (2 * 3_600_000L) + (15 * 60_000L)
        val pastUnlock = now - 60_000L

        assertFalse(VoiceNoteLockPolicy.isUnlocked(isMine = false, unlockAtMillis = futureUnlock, nowMillis = now))
        assertTrue(VoiceNoteLockPolicy.isUnlocked(isMine = false, unlockAtMillis = pastUnlock, nowMillis = now))
        assertTrue(VoiceNoteLockPolicy.isUnlocked(isMine = true, unlockAtMillis = futureUnlock, nowMillis = now))
        assertEquals("Açıldı", VoiceNoteLockPolicy.remainingLockLabel(pastUnlock, now))
        assertEquals("2 sa 15 dk sonra açılacak", VoiceNoteLockPolicy.remainingLockLabel(futureUnlock, now))
    }

    @Test
    fun voiceNoteLockPolicy_nextOccurrenceMovesToTomorrowIfPassed() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 23, 21, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val now = cal.timeInMillis

        val morning = VoiceNoteLockPolicy.nextOccurrenceMillis(8, 0, now)
        val morningCal = Calendar.getInstance().apply { timeInMillis = morning }
        assertEquals(24, morningCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(8, morningCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, morningCal.get(Calendar.MINUTE))

        val tonight = VoiceNoteLockPolicy.nextOccurrenceMillis(23, 0, now)
        val tonightCal = Calendar.getInstance().apply { timeInMillis = tonight }
        assertEquals(23, tonightCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(23, tonightCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, tonightCal.get(Calendar.MINUTE))
    }

    @Test
    fun doodleGeometry_autoFitsFullscreenStrokesIntoInlineAndRestores() {
        // 1) Boş çizim varsayılan ortalanmış 1x görünüm döner
        val emptyInline = DoodleGeometry.computeAutoFitViewport(960f, 720f, emptyList())
        assertEquals(720f, emptyInline.scale, 0.01f)
        assertEquals(0f, emptyInline.centerX, 0.001f)
        assertEquals(0f, emptyInline.centerY, 0.001f)

        // 2) screenToWorld <-> worldToScreen gidiş-dönüş doğruluğu
        val worldPt = DoodleGeometry.screenToWorld(250f, 180f, emptyInline)
        val (backX, backY) = DoodleGeometry.worldToScreen(worldPt, emptyInline)
        assertEquals(250f, backX, 0.01f)
        assertEquals(180f, backY, 0.01f)

        // 3) Tam ekranda (960 x 1450) üst-alt uçlara çizilen şekil küçültülünce (960 x 720) oran bozulmadan sığar
        val fullVp = DoodleGeometry.computeAutoFitViewport(960f, 1450f, emptyList())
        assertEquals(960f, fullVp.scale, 0.01f)

        val topPt = DoodleGeometry.screenToWorld(480f, 40f, fullVp)
        val bottomPt = DoodleGeometry.screenToWorld(480f, 1410f, fullVp)
        val rightPt = DoodleGeometry.screenToWorld(680f, 725f, fullVp)
        val tallStroke = DoodleStroke(
            points = listOf(topPt, bottomPt, rightPt),
            colorArgb = 0xFFEF7479.toInt(),
            strokeWidth = 0.024f
        )

        val fittedInline = DoodleGeometry.computeAutoFitViewport(960f, 720f, listOf(tallStroke))
        assertTrue("Inline viewport should scale down, got ${fittedInline.scale}", fittedInline.scale < 720f)
        tallStroke.points.forEach { pt ->
            val (sx, sy) = DoodleGeometry.worldToScreen(pt, fittedInline)
            assertTrue("sx=$sx out of bounds", sx in 0f..960f)
            assertTrue("sy=$sy out of bounds", sy in 0f..720f)
        }
        val (sTopX, sTopY) = DoodleGeometry.worldToScreen(topPt, fittedInline)
        val (sBotX, sBotY) = DoodleGeometry.worldToScreen(bottomPt, fittedInline)
        val (sRightX, sRightY) = DoodleGeometry.worldToScreen(rightPt, fittedInline)
        val screenDy = sBotY - sTopY
        val screenDx = sRightX - sTopX
        val worldDy = bottomPt.y - topPt.y
        val worldDx = rightPt.x - topPt.x
        assertEquals(screenDx / screenDy, worldDx / worldDy, 0.001f)
        assertEquals(sTopX, sBotX, 0.01f)
        assertEquals((sTopY + sBotY) / 2f, sRightY, 0.01f)

        // 4) Tekrar tam ekrana dönünce kümülatif küçülme olmadan birebir 1x ölçek geri gelir
        val restoredFull = DoodleGeometry.computeAutoFitViewport(960f, 1450f, listOf(tallStroke))
        assertEquals(960f, restoredFull.scale, 0.01f)
        assertEquals(0f, restoredFull.centerX, 0.001f)
        assertEquals(0f, restoredFull.centerY, 0.001f)

        // 5) Silgi vuruşları oto ölçek sınır kutusunu bozmamalı
        val eraserStroke = DoodleStroke(
            points = listOf(DoodleStrokePoint(5f, 5f), DoodleStrokePoint(-5f, -5f)),
            colorArgb = MediaHelper.DOODLE_BG_COLOR,
            strokeWidth = 0.045f
        )
        val ignoringEraser = DoodleGeometry.computeAutoFitViewport(960f, 1450f, listOf(tallStroke, eraserStroke))
        assertEquals(960f, ignoringEraser.scale, 0.01f)
        assertEquals(0f, ignoringEraser.centerX, 0.001f)
        assertEquals(0f, ignoringEraser.centerY, 0.001f)
    }

    @Test
    fun customCooldownSeconds_andHapticStrengthSettings() {
        val now = 1_700_000_020_000L
        assertEquals(3, NudgeCooldownPolicy.remainingCooldownSeconds(now, now, cooldownMs = 3_000L))
        assertEquals(1, NudgeCooldownPolicy.remainingCooldownSeconds(now - 2_200L, now, cooldownMs = 3_000L))
        assertEquals(0, NudgeCooldownPolicy.remainingCooldownSeconds(now - 3_000L, now, cooldownMs = 3_000L))
        assertEquals(5, NudgeCooldownPolicy.remainingCooldownSeconds(now, now, cooldownMs = 5_000L))
        assertEquals(2, NudgeCooldownPolicy.remainingCooldownSeconds(now - 3_500L, now, cooldownMs = 5_000L))

        assertTrue(HapticStrength.LIGHT.amplitudeHigh < HapticStrength.MEDIUM.amplitudeHigh)
        assertTrue(HapticStrength.MEDIUM.amplitudeHigh < HapticStrength.STRONG.amplitudeHigh)
        assertTrue(HapticStrength.LIGHT.durationScale < HapticStrength.MEDIUM.durationScale)
        assertTrue(HapticStrength.MEDIUM.durationScale < HapticStrength.STRONG.durationScale)
    }

    @Test
    fun partnerNotificationPolicy_handlesBaselineDedupAndAdaptivePolling() {
        // 1) Baseline hazır değilken bildirim gönderilmez
        assertFalse(PartnerNotificationPolicy.shouldNotifyById(false, false, "n1", null))
        assertFalse(PartnerNotificationPolicy.shouldNotifyByTimestamp(false, false, 100L, 0L))

        // 2) Baseline hazır olduğunda ilk partner olayı da bildirim üretir
        assertTrue(PartnerNotificationPolicy.shouldNotifyById(true, false, "n1", null))
        assertTrue(PartnerNotificationPolicy.shouldNotifyByTimestamp(true, false, 100L, 0L))

        // 3) Kendi olaylarımız ve tekrarlanan kimlik/zaman damgaları bastırılır
        assertFalse(PartnerNotificationPolicy.shouldNotifyById(true, true, "n1", null))
        assertFalse(PartnerNotificationPolicy.shouldNotifyById(true, false, "n1", "n1"))
        assertFalse(PartnerNotificationPolicy.shouldNotifyByTimestamp(true, true, 200L, 100L))
        assertFalse(PartnerNotificationPolicy.shouldNotifyByTimestamp(true, false, 100L, 100L))

        // 4) Benzersiz bildirim kimlikleri >= 4000 ve farklı öğeler için farklı olmalı
        val idA = PartnerNotificationPolicy.uniqueNotificationId("nudge", "abc")
        val idB = PartnerNotificationPolicy.uniqueNotificationId("nudge", "def")
        assertTrue(idA >= 4000)
        assertTrue(idB >= 4000)
        assertTrue(idA != idB)

        // 5) Adaptif yoklama aralıkları
        assertEquals(4_000L, PartnerNotificationPolicy.pollIntervalMillis(true))
        assertEquals(8_000L, PartnerNotificationPolicy.pollIntervalMillis(false))
    }

    @Test
    fun touchSyncPolicy_enforcesLeaseAndDualHoldSync() {
        val now = 1_700_000_010_000L
        assertTrue(TouchSyncPolicy.isPartnerActivelyHolding(true, now - 2_000L, now))
        assertTrue(TouchSyncPolicy.isPartnerActivelyHolding(true, now - 4_500L, now))
        assertFalse(TouchSyncPolicy.isPartnerActivelyHolding(true, now - 4_501L, now))
        assertFalse(TouchSyncPolicy.isPartnerActivelyHolding(false, now - 100L, now))

        assertTrue(TouchSyncPolicy.isBothHoldingSynced(true, true, now - 1_000L, now))
        assertFalse(TouchSyncPolicy.isBothHoldingSynced(false, true, now - 1_000L, now))
        assertFalse(TouchSyncPolicy.isBothHoldingSynced(true, true, now - 5_000L, now))

        // Parmak izi imleç algı dairesi çakışma eşiği (2 * 0.11f = 0.22f)
        assertEquals(0.22f, TouchSyncPolicy.CURSOR_MATCH_DISTANCE, 0.0001f)
        assertEquals(0.0f, TouchSyncPolicy.cursorDistance(0.5f, 0.5f, 0.5f, 0.5f), 0.0001f)
        assertEquals(0.5f, TouchSyncPolicy.cursorDistance(0.1f, 0.2f, 0.4f, 0.6f), 0.0001f)

        // Algı daireleri aynı noktada veya temas sınırında -> titreşim başlar
        assertTrue(TouchSyncPolicy.areCursorsTouching(true, 0.5f, 0.5f, true, 0.5f, 0.5f))
        assertTrue(TouchSyncPolicy.areCursorsTouching(true, 0.40f, 0.50f, true, 0.61f, 0.50f))
        assertTrue(TouchSyncPolicy.areCursorsTouching(true, 0.40f, 0.50f, true, 0.62f, 0.50f))

        // Algı daireleri ayrılınca veya bir taraf parmağını kaldırınca -> titreşim durur
        assertFalse(TouchSyncPolicy.areCursorsTouching(true, 0.40f, 0.50f, true, 0.63f, 0.50f))
        assertFalse(TouchSyncPolicy.areCursorsTouching(true, 0.10f, 0.10f, true, 0.90f, 0.90f))
        assertFalse(TouchSyncPolicy.areCursorsTouching(false, 0.5f, 0.5f, true, 0.5f, 0.5f))
        assertFalse(TouchSyncPolicy.areCursorsTouching(true, 0.5f, 0.5f, false, 0.5f, 0.5f))

        // Kare alan otomatik ölçekleme: portre, yatay ve geçersiz boyutlar
        assertEquals(380f, TouchSyncPolicy.computeAutoSquareSide(380f, 560f), 0.001f)
        assertEquals(220f, TouchSyncPolicy.computeAutoSquareSide(740f, 220f), 0.001f)
        assertEquals(0f, TouchSyncPolicy.computeAutoSquareSide(0f, 400f), 0.001f)
        assertEquals(0f, TouchSyncPolicy.computeAutoSquareSide(400f, -10f), 0.001f)
        assertTrue(TouchSyncPolicy.CURSOR_BADGE_RATIO < TouchSyncPolicy.CURSOR_MATCH_DISTANCE)

        // Tam ekran dikdörtgen (1080x2400) görünümde algı dairelerinin yatay/dikey piksel uyumu
        // Yatay: 0.21 * 1080 <= 0.22 * 1080 -> çakışır
        assertTrue(
            TouchSyncPolicy.areCursorsTouchingInViewport(
                true, 0.40f, 0.50f, true, 0.61f, 0.50f, 1080f, 2400f
            )
        )
        // Dikey: 0.15 * 2400 = 360px > 0.22 * 1080 = 237.6px -> görsel daireler ayrı, titreşim durur!
        assertFalse(
            TouchSyncPolicy.areCursorsTouchingInViewport(
                true, 0.50f, 0.40f, true, 0.50f, 0.55f, 1080f, 2400f
            )
        )
        // Dikey: 0.09 * 2400 = 216px <= 237.6px -> görsel daireler temas eder, titreşim başlar!
        assertTrue(
            TouchSyncPolicy.areCursorsTouchingInViewport(
                true, 0.50f, 0.45f, true, 0.50f, 0.54f, 1080f, 2400f
            )
        )

        // Kısa tıklama sadece sensörü konumlandırır/aktif eder, titreşim yalnızca basılı tutarken çalışır
        assertTrue(TouchSyncPolicy.HOLD_VIBRATION_DELAY_MS > 0L)
        assertFalse(TouchSyncPolicy.shouldVibrateOnTouch(isHoldingLongEnough = false, isSensorOverlapping = true))
        assertFalse(TouchSyncPolicy.shouldVibrateOnTouch(isHoldingLongEnough = true, isSensorOverlapping = false))
        assertFalse(TouchSyncPolicy.shouldVibrateOnTouch(isHoldingLongEnough = false, isSensorOverlapping = false))
        assertTrue(TouchSyncPolicy.shouldVibrateOnTouch(isHoldingLongEnough = true, isSensorOverlapping = true))
    }

    @Test
    fun homeCustomizationPolicy_reordersTogglesAndRoundTripsSerialization() {
        val initial = HomeCustomization()
        assertEquals(HomeCustomization.DEFAULT_HIDDEN_SECTIONS, initial.hiddenSections)
        assertTrue(initial.bentoLayout)
        assertTrue(initial.showProfileAvatars)
        assertTrue(initial.mergeRecentMoments)
        assertTrue(initial.showStatusPillsInHero)

        // 1) Kart taşıma (yukarı / aşağı) ve sınır kontrolü (MEAL_WATER index 3, COUNTDOWN index 4 -> 3)
        val movedUp = HomeCustomizationPolicy.moveSection(initial, HomeSectionType.COUNTDOWN, -1)
        assertEquals(HomeSectionType.COUNTDOWN, movedUp.sectionOrder[3])
        val topUnchanged = HomeCustomizationPolicy.moveSection(initial, HomeSectionType.DISTANCE_HERO, -1)
        assertEquals(initial.normalizedOrder, topUnchanged.normalizedOrder)

        // 2) Görünürlük kapatma & son görünür kartı koruma
        var cfg = movedUp
        for (sec in HomeSectionType.entries.drop(1)) {
            if (!cfg.hiddenSections.contains(sec)) {
                cfg = HomeCustomizationPolicy.toggleVisibility(cfg, sec)
            }
        }
        assertEquals(1, cfg.visibleSections.size)
        // Son kalan kart gizlenemez
        val attemptedEmpty = HomeCustomizationPolicy.toggleVisibility(cfg, cfg.visibleSections.first())
        assertEquals(1, attemptedEmpty.visibleSections.size)

        // 3) Serileştirme / geri yükleme (tema, kompakt mod, yeni Bento kontrolleri, motto, sıra ve gizli kartlar)
        val customized = HomeCustomization(
            sectionOrder = listOf(
                HomeSectionType.SECRET_TOUCH,
                HomeSectionType.MEAL_WATER,
                HomeSectionType.LATEST_DOODLE,
                HomeSectionType.DAILY_PHOTO,
                HomeSectionType.MINI_CALENDAR,
                HomeSectionType.COUNTDOWN,
                HomeSectionType.DISTANCE_HERO,
                HomeSectionType.NUDGE,
                HomeSectionType.DAILY_QUESTION,
                HomeSectionType.QUICK_ACTIONS
            ),
            hiddenSections = setOf(HomeSectionType.QUICK_ACTIONS),
            themePreset = HomeThemePreset.LAVENDER_DREAM,
            customMotto = "  Mesafeler\nsadece sayı ♡  ",
            compactMode = true,
            bentoLayout = false,
            showProfileAvatars = false,
            mergeRecentMoments = false,
            showStatusPillsInHero = false
        )
        val encoded = HomeCustomizationPolicy.serialize(customized)
        val decoded = HomeCustomizationPolicy.deserialize(encoded)
        assertEquals(customized.sectionOrder, decoded.sectionOrder)
        assertEquals(customized.hiddenSections, decoded.hiddenSections)
        assertEquals(HomeThemePreset.LAVENDER_DREAM, decoded.themePreset)
        assertEquals("Mesafeler sadece sayı ♡", decoded.customMotto)
        assertTrue(decoded.compactMode)
        assertFalse(decoded.bentoLayout)
        assertFalse(decoded.showProfileAvatars)
        assertFalse(decoded.mergeRecentMoments)
        assertFalse(decoded.showStatusPillsInHero)

        // 4) Eski kayıt (MINI_CALENDAR yokken kaydedilmiş) MINI_CALENDAR'ı gizli başlatır; diğer flagler varsayılan true
        val legacyDecoded = HomeCustomizationPolicy.deserialize(
            "order=DISTANCE_HERO,NUDGE,SECRET_TOUCH,COUNTDOWN,DAILY_QUESTION,QUICK_ACTIONS\nhidden=\ntheme=ROMANTIC_CORAL\ncompact=false\nmotto="
        )
        assertTrue(legacyDecoded.hiddenSections.contains(HomeSectionType.MINI_CALENDAR))
        assertFalse(legacyDecoded.hiddenSections.contains(HomeSectionType.QUICK_ACTIONS))
        assertTrue(legacyDecoded.bentoLayout)
        assertTrue(legacyDecoded.showProfileAvatars)
        assertTrue(legacyDecoded.mergeRecentMoments)
        assertTrue(legacyDecoded.showStatusPillsInHero)
        assertTrue(legacyDecoded.normalizedOrder.contains(HomeSectionType.LATEST_DOODLE))
        assertTrue(legacyDecoded.normalizedOrder.contains(HomeSectionType.DAILY_PHOTO))
        assertTrue(legacyDecoded.normalizedOrder.contains(HomeSectionType.MEAL_WATER))
        assertTrue(legacyDecoded.normalizedOrder.contains(HomeSectionType.MINI_CALENDAR))

        // 4b) MINI_CALENDAR order içinde yer alıp hidden= boşsa görünür kalır
        val explicitVisible = HomeCustomizationPolicy.deserialize(
            "order=DISTANCE_HERO,NUDGE,MINI_CALENDAR\nhidden=\ntheme=ROMANTIC_CORAL"
        )
        assertFalse(explicitVisible.hiddenSections.contains(HomeSectionType.MINI_CALENDAR))

        // 5) "hidden" anahtarı hiç yoksa varsayılan gizli set uygulanır
        val missingHidden = HomeCustomizationPolicy.deserialize(
            "order=DISTANCE_HERO,NUDGE\ntheme=ROMANTIC_CORAL"
        )
        assertEquals(HomeCustomization.DEFAULT_HIDDEN_SECTIONS, missingHidden.hiddenSections)

        // 6) Boş veya bozuk veri varsayılana güvenli döner
        val fallback = HomeCustomizationPolicy.deserialize(null)
        assertEquals(HomeSectionType.entries, fallback.normalizedOrder)
        assertEquals(HomeCustomization.DEFAULT_HIDDEN_SECTIONS, fallback.hiddenSections)
    }

    @Test
    fun homeBentoLayoutPolicy_buildsFourLayerBentoAndRespectsCustomizations() {
        // 1) Varsayılan düzen: Hero ve klasik NUDGE ayrı, Tılsımlar & Özetler 2'li, Anılar tek vitrin
        val defaultBlocks = HomeBentoLayoutPolicy.buildBlocks(HomeCustomization())
        assertEquals(
            listOf(
                HomeLayoutBlock.Single(HomeSectionType.DISTANCE_HERO),
                HomeLayoutBlock.Single(HomeSectionType.NUDGE),
                HomeLayoutBlock.TwoColumnRow(HomeSectionType.SECRET_TOUCH, HomeSectionType.MEAL_WATER),
                HomeLayoutBlock.TwoColumnRow(HomeSectionType.COUNTDOWN, HomeSectionType.DAILY_QUESTION),
                HomeLayoutBlock.MergedMomentsShowcase(defaultTab = HomeSectionType.LATEST_DOODLE)
            ),
            defaultBlocks
        )

        // 2) Sıra değişimi sol/sağ eşleşmesini ve başlangıç sekmesini yansıtır; MINI_CALENDAR açıkken tek blok olur
        val swapped = HomeCustomization(
            sectionOrder = listOf(
                HomeSectionType.NUDGE,
                HomeSectionType.DISTANCE_HERO,
                HomeSectionType.MEAL_WATER,
                HomeSectionType.SECRET_TOUCH,
                HomeSectionType.MINI_CALENDAR,
                HomeSectionType.DAILY_PHOTO,
                HomeSectionType.LATEST_DOODLE,
                HomeSectionType.DAILY_QUESTION,
                HomeSectionType.COUNTDOWN,
                HomeSectionType.QUICK_ACTIONS
            ),
            hiddenSections = setOf(HomeSectionType.QUICK_ACTIONS)
        )
        assertEquals(
            listOf(
                HomeLayoutBlock.Single(HomeSectionType.NUDGE),
                HomeLayoutBlock.Single(HomeSectionType.DISTANCE_HERO),
                HomeLayoutBlock.TwoColumnRow(HomeSectionType.MEAL_WATER, HomeSectionType.SECRET_TOUCH),
                HomeLayoutBlock.Single(HomeSectionType.MINI_CALENDAR),
                HomeLayoutBlock.MergedMomentsShowcase(defaultTab = HomeSectionType.DAILY_PHOTO),
                HomeLayoutBlock.TwoColumnRow(HomeSectionType.DAILY_QUESTION, HomeSectionType.COUNTDOWN)
            ),
            HomeBentoLayoutPolicy.buildBlocks(swapped)
        )

        // 3) Eşli bloklardan biri gizlenirse diğeri tek sütuna düşer
        val hiddenPair = HomeCustomization(
            hiddenSections = setOf(
                HomeSectionType.MINI_CALENDAR,
                HomeSectionType.QUICK_ACTIONS,
                HomeSectionType.MEAL_WATER,
                HomeSectionType.DAILY_QUESTION
            )
        )
        val hiddenPairBlocks = HomeBentoLayoutPolicy.buildBlocks(hiddenPair)
        assertTrue(hiddenPairBlocks.contains(HomeLayoutBlock.Single(HomeSectionType.SECRET_TOUCH)))
        assertTrue(hiddenPairBlocks.contains(HomeLayoutBlock.Single(HomeSectionType.COUNTDOWN)))

        // 4) Classic (bentoLayout = false) her bölümü tek sütun olarak döner
        val classicBlocks = HomeBentoLayoutPolicy.buildBlocks(HomeCustomization(bentoLayout = false))
        assertTrue(classicBlocks.contains(HomeLayoutBlock.Single(HomeSectionType.DISTANCE_HERO)))
        assertTrue(classicBlocks.contains(HomeLayoutBlock.Single(HomeSectionType.NUDGE)))
        assertTrue(classicBlocks.none { it is HomeLayoutBlock.TwoColumnRow })
        assertTrue(classicBlocks.none { it is HomeLayoutBlock.MergedMomentsShowcase })

        // 5) Z Flip kapak ekranı (allowMultiColumn = false) 2'li satırları açar, Anı vitrinini korur
        val coverBlocks = HomeBentoLayoutPolicy.buildBlocks(HomeCustomization(), allowMultiColumn = false)
        assertTrue(coverBlocks.contains(HomeLayoutBlock.Single(HomeSectionType.NUDGE)))
        assertTrue(coverBlocks.none { it is HomeLayoutBlock.TwoColumnRow })
        assertTrue(coverBlocks.contains(HomeLayoutBlock.Single(HomeSectionType.SECRET_TOUCH)))
        assertTrue(coverBlocks.contains(HomeLayoutBlock.Single(HomeSectionType.MEAL_WATER)))
        assertTrue(coverBlocks.contains(HomeLayoutBlock.MergedMomentsShowcase(HomeSectionType.LATEST_DOODLE)))

        // 6) Alt ayar kapalıyken (mergeRecentMoments = false) çizim ve fotoğraf bağımsız kartlar döner
        val separateBlocks = HomeBentoLayoutPolicy.buildBlocks(
            HomeCustomization(mergeRecentMoments = false)
        )
        assertTrue(separateBlocks.contains(HomeLayoutBlock.Single(HomeSectionType.LATEST_DOODLE)))
        assertTrue(separateBlocks.contains(HomeLayoutBlock.Single(HomeSectionType.DAILY_PHOTO)))
    }

    @Test
    fun memberCareLog_togglesMealsAndTracksWaterTimestamps() {
        assertEquals(3, com.example.ikapp.core.model.MealSlot.entries.size)
        val base = com.example.ikapp.core.model.MemberCareLog()
        assertEquals(0, base.eatenMealCount)
        assertEquals(0, base.snackCount)
        assertNull(base.lastSnackAtMillis)
        assertEquals(0, base.waterCount)
        assertNull(base.lastWaterAtMillis)

        val breakfastChecked = base.toggleMeal(com.example.ikapp.core.model.MealSlot.BREAKFAST, 1_700_000_100_000L)
        assertEquals(1, breakfastChecked.eatenMealCount)
        assertEquals(1_700_000_100_000L, breakfastChecked.mealTime(com.example.ikapp.core.model.MealSlot.BREAKFAST))

        val breakfastUnchecked = breakfastChecked.toggleMeal(com.example.ikapp.core.model.MealSlot.BREAKFAST, 1_700_000_200_000L)
        assertEquals(0, breakfastUnchecked.eatenMealCount)
        assertNull(breakfastUnchecked.mealTime(com.example.ikapp.core.model.MealSlot.BREAKFAST))

        var snackLog = breakfastChecked.addSnack(1_700_000_250_000L).addSnack(1_700_000_450_000L)
        assertEquals(2, snackLog.snackCount)
        assertEquals(1_700_000_450_000L, snackLog.lastSnackAtMillis)
        snackLog = snackLog.removeLastSnack()
        assertEquals(1, snackLog.snackCount)
        assertEquals(1_700_000_250_000L, snackLog.lastSnackAtMillis)

        var cappedSnacks = base
        for (i in 1..30) {
            cappedSnacks = cappedSnacks.addSnack(1_700_000_000_000L + i * 60_000L)
        }
        assertEquals(24, cappedSnacks.snackCount)
        assertEquals(1_700_000_000_000L + 30 * 60_000L, cappedSnacks.lastSnackAtMillis)

        var waterLog = breakfastChecked.addWater(1_700_000_300_000L).addWater(1_700_000_600_000L)
        assertEquals(2, waterLog.waterCount)
        assertEquals(1_700_000_600_000L, waterLog.lastWaterAtMillis)

        waterLog = waterLog.removeLastWater()
        assertEquals(1, waterLog.waterCount)
        assertEquals(1_700_000_300_000L, waterLog.lastWaterAtMillis)

        // En fazla 24 su kaydı tutulur
        var capped = base
        for (i in 1..30) {
            capped = capped.addWater(1_700_000_000_000L + i * 60_000L)
        }
        assertEquals(24, capped.waterCount)
        assertEquals(1_700_000_000_000L + 30 * 60_000L, capped.lastWaterAtMillis)
    }

    @Test
    fun homePhotoShowcasePolicy_returnsBothLatestPartnerAndMyPhotosNewestFirst() {
        // 1) Boş liste -> boş döner
        assertTrue(HomePhotoShowcasePolicy.selectCoupleShowcasePhotos(emptyList()).isEmpty())

        // 2) Farklı günlerde atılmış birden çok fotoğraf -> her iki tarafın en günceli, en yeniden eskiye
        val photos = listOf(
            DailyPhotoItem("m1", "2026-12-20", "Ben", true, "b64", "eski ben", 100L),
            DailyPhotoItem("p1", "2026-12-21", "Eş", false, "b64", "eski eş", 200L),
            DailyPhotoItem("p2", "2026-12-22", "Eş", false, "b64", "güncel eş", 400L),
            DailyPhotoItem("m2", "2026-12-24", "Ben", true, "b64", "güncel ben", 500L)
        )
        val result = HomePhotoShowcasePolicy.selectCoupleShowcasePhotos(photos)
        assertEquals(2, result.size)
        assertEquals("m2", result[0].id)
        assertEquals("p2", result[1].id)

        // 3) Sadece tek tarafın fotoğrafları varsa yalnızca en güncel olanı döner
        val onlyPartner = listOf(
            DailyPhotoItem("p1", "2026-12-21", "Eş", false, "b64", "eski eş", 200L),
            DailyPhotoItem("p2", "2026-12-23", "Eş", false, "b64", "yeni eş", 600L)
        )
        val singleResult = HomePhotoShowcasePolicy.selectCoupleShowcasePhotos(onlyPartner)
        assertEquals(1, singleResult.size)
        assertEquals("p2", singleResult[0].id)
    }

    @Test
    fun foldableLayoutPolicy_classifiesZFlip8CoverFlexAndUnfoldedPostures() {
        assertEquals(DevicePostureMode.COVER_SCREEN, FoldableLayoutPolicy.classify(320, 340))
        assertEquals(DevicePostureMode.FLEX_COMPACT, FoldableLayoutPolicy.classify(384, 430))
        assertEquals(DevicePostureMode.FLEX_COMPACT, FoldableLayoutPolicy.classify(760, 380))
        assertEquals(DevicePostureMode.TALL_UNFOLDED, FoldableLayoutPolicy.classify(384, 892))
        assertEquals(DevicePostureMode.STANDARD, FoldableLayoutPolicy.classify(412, 820))
    }

    @Test
    fun calendarPolicy_monthGridStartsMondayAndHas42Cells() {
        // 2026-12-01 Salı -> 30 Kasım Pazartesi ilk hücre olmalı
        val grid = CalendarPolicy.buildMonthGrid(2026, 12, "2026-12-25")
        assertEquals(42, grid.size)
        assertEquals("2026-11-30", grid.first().dateKey)
        assertFalse(grid.first().inCurrentMonth)
        assertEquals("2026-12-01", grid[1].dateKey)
        assertTrue(grid[1].inCurrentMonth)
        assertEquals(1, CalendarPolicy.dayOfWeekMondayFirst(grid.first().dateKey))
        assertTrue(grid.first { it.dateKey == "2026-12-25" }.isToday)
        val week = CalendarPolicy.buildWeekDays("2026-12-25", "2026-12-25")
        assertEquals(7, week.size)
        assertEquals("2026-12-21", week.first().dateKey)
        assertEquals("2026-12-27", week.last().dateKey)
    }

    @Test
    fun calendarPolicy_matchesMultiDayAndRecurringEvents() {
        val multiDay = CalendarEventItem(
            id = "e1", title = "Vize",
            startDateKey = "2026-12-10", endDateKey = "2026-12-12",
            category = CalendarCategory.EXAM, ownerScope = CalendarOwnerScope.ME,
            availability = CalendarAvailability.BUSY, recurrence = CalendarRecurrence.NONE
        )
        assertFalse(CalendarPolicy.occursOnDate(multiDay, "2026-12-09"))
        assertTrue(CalendarPolicy.occursOnDate(multiDay, "2026-12-10"))
        assertTrue(CalendarPolicy.occursOnDate(multiDay, "2026-12-11"))
        assertTrue(CalendarPolicy.occursOnDate(multiDay, "2026-12-12"))
        assertFalse(CalendarPolicy.occursOnDate(multiDay, "2026-12-13"))

        val weekly = multiDay.copy(id = "e2", startDateKey = "2026-12-02", endDateKey = "2026-12-02", recurrence = CalendarRecurrence.WEEKLY)
        assertTrue(CalendarPolicy.occursOnDate(weekly, "2026-12-09"))
        assertTrue(CalendarPolicy.occursOnDate(weekly, "2026-12-16"))
        assertFalse(CalendarPolicy.occursOnDate(weekly, "2026-12-17"))

        // Ay sonu kısıtlaması (31 Ocak -> 28 Şubat 2027)
        val monthly = multiDay.copy(id = "e3", startDateKey = "2027-01-31", endDateKey = "2027-01-31", recurrence = CalendarRecurrence.MONTHLY)
        assertTrue(CalendarPolicy.occursOnDate(monthly, "2027-02-28"))
        assertTrue(CalendarPolicy.occursOnDate(monthly, "2027-03-31"))

        // Artık yıl 29 Şubat -> 2025'te 28 Şubat'a kısıtlanır
        val yearly = multiDay.copy(id = "e4", startDateKey = "2024-02-29", endDateKey = "2024-02-29", recurrence = CalendarRecurrence.YEARLY)
        assertTrue(CalendarPolicy.occursOnDate(yearly, "2025-02-28"))
        assertTrue(CalendarPolicy.occursOnDate(yearly, "2028-02-29"))
    }

    @Test
    fun calendarPolicy_findsMutualFreeWindowsAndDetectsTimeConflicts() {
        val events = listOf(
            CalendarEventItem(
                id = "b1", title = "Sınav",
                startDateKey = "2026-12-25", endDateKey = "2026-12-25",
                startTimeMinutes = 10 * 60, endTimeMinutes = 12 * 60, isAllDay = false,
                category = CalendarCategory.EXAM, ownerScope = CalendarOwnerScope.ME,
                availability = CalendarAvailability.BUSY
            ),
            CalendarEventItem(
                id = "b2", title = "Toplantı",
                startDateKey = "2026-12-25", endDateKey = "2026-12-25",
                startTimeMinutes = 11 * 60, endTimeMinutes = 13 * 60, isAllDay = false,
                category = CalendarCategory.WORK, ownerScope = CalendarOwnerScope.PARTNER,
                availability = CalendarAvailability.BUSY
            ),
            CalendarEventItem(
                id = "h1", title = "İzin",
                startDateKey = "2026-12-27", endDateKey = "2026-12-28",
                category = CalendarCategory.HOLIDAY, ownerScope = CalendarOwnerScope.BOTH,
                availability = CalendarAvailability.FREE
            )
        )
        val day25Status = CalendarPolicy.evaluateDayStatus(CalendarPolicy.eventsForDate(events, "2026-12-25"))
        assertTrue(day25Status.myBusy)
        assertTrue(day25Status.partnerBusy)
        assertFalse(day25Status.isMutualFree)
        assertTrue(day25Status.hasTimedConflict)

        val windows = CalendarPolicy.findMutualFreeWindows(events, "2026-12-25", horizonDays = 7)
        assertEquals(1, windows.size)
        assertEquals("2026-12-26", windows.first().startDateKey)
        assertEquals("2026-12-31", windows.first().endDateKey)
        assertTrue(windows.first().hasHolidayOrFreeMarker)
        assertEquals(6, windows.first().dayCount)
    }

    @Test
    fun calendarCustomizationPolicy_reordersTogglesAndRoundTrips() {
        val initial = CalendarCustomization()
        val moved = CalendarCustomizationPolicy.moveSection(initial, CalendarSectionType.UPCOMING, -2)
        assertEquals(CalendarSectionType.UPCOMING, moved.normalizedOrder[1])

        // En az 1 bölüm açık kalmalı
        var almostEmpty = moved
        CalendarSectionType.entries.drop(1).forEach { section ->
            almostEmpty = CalendarCustomizationPolicy.toggleVisibility(almostEmpty, section)
        }
        assertEquals(1, almostEmpty.visibleSections.size)
        val guardResult = CalendarCustomizationPolicy.toggleVisibility(almostEmpty, almostEmpty.visibleSections.first())
        assertEquals(1, guardResult.visibleSections.size)

        val customized = moved.copy(
            hiddenSections = setOf(CalendarSectionType.UPCOMING),
            myColor = CalendarPersonalColor.ROSE,
            partnerColor = CalendarPersonalColor.SKY,
            sharedColor = CalendarPersonalColor.AMBER,
            showCountdowns = false,
            compactMode = true
        )
        val decoded = CalendarCustomizationPolicy.deserialize(CalendarCustomizationPolicy.serialize(customized))
        assertEquals(customized.normalizedOrder, decoded.normalizedOrder)
        assertEquals(customized.hiddenSections, decoded.hiddenSections)
        assertEquals(CalendarPersonalColor.ROSE, decoded.myColor)
        assertEquals(CalendarPersonalColor.SKY, decoded.partnerColor)
        assertEquals(CalendarPersonalColor.AMBER, decoded.sharedColor)
        assertFalse(decoded.showCountdowns)
        assertTrue(decoded.compactMode)

        // Eski/eksik kayıtlar güvenli varsayılanlarla tamamlanır
        val legacy = CalendarCustomizationPolicy.deserialize("order=VIEW_MODE,CALENDAR_GRID\nhidden=\nmyColor=PLUM")
        assertEquals(CalendarSectionType.entries.size, legacy.normalizedOrder.size)
        assertEquals(CalendarPersonalColor.PLUM, legacy.myColor)
        assertEquals(CalendarPersonalColor.LAVENDER, legacy.partnerColor)
        assertEquals(CalendarPersonalColor.MINT, legacy.sharedColor)
        assertTrue(legacy.showCountdowns)
    }

    @Test
    fun calendarPolicy_formatsEventAndCountdownTimeRangesAndDuration() {
        assertEquals("2 sa", CalendarPolicy.formatDurationLabel(19 * 60, 21 * 60))
        assertEquals("1 sa 30 dk", CalendarPolicy.formatDurationLabel(13 * 60, 14 * 60 + 30))
        assertEquals("45 dk", CalendarPolicy.formatDurationLabel(9 * 60, 9 * 60 + 45))
        assertEquals("", CalendarPolicy.formatDurationLabel(18 * 60, 17 * 60))

        val timed = CalendarEventItem(
            id = "t1", title = "Akşam Yemeği",
            startDateKey = "2026-12-26", endDateKey = "2026-12-26",
            startTimeMinutes = 19 * 60, endTimeMinutes = 21 * 60 + 30,
            isAllDay = false
        )
        assertEquals("19:00 – 21:30 • 2 sa 30 dk", CalendarPolicy.formatEventTimeRange(timed))

        val tz = java.util.TimeZone.getTimeZone("Europe/Istanbul")
        val startMs = CalendarPolicy.combineDateAndMinutes("2026-12-26", 14 * 60, tz)
        val endMs = CalendarPolicy.combineDateAndMinutes("2026-12-26", 18 * 60, tz)
        assertEquals("14:00 – 18:00 • 4 sa", CalendarPolicy.formatCountdownTimeRange(startMs, endMs, tz))
        assertEquals("14:00", CalendarPolicy.formatCountdownTimeRange(startMs, null, tz))
        val midnightMs = CalendarPolicy.combineDateAndMinutes("2026-12-26", 0, tz)
        assertNull(CalendarPolicy.formatCountdownTimeRange(midnightMs, null, tz))
    }

    @Test
    fun moodType_containsAll12ValidMoodsAndLegacyEntries() {
        val names = com.example.ikapp.core.model.MoodType.entries.map { it.name }.toSet()
        assertEquals(12, names.size)
        listOf(
            "HAPPY", "MISSING_YOU", "IN_LOVE", "TIRED", "EXCITED", "CALM",
            "HUG_NEEDED", "PLAYFUL", "GRATEFUL", "STUDYING", "SAD", "SLEEPY"
        ).forEach { expected ->
            assertTrue("Missing mood: $expected", names.contains(expected))
        }
        com.example.ikapp.core.model.MoodType.entries.forEach { mood ->
            assertTrue("Blank label for ${mood.name}", mood.label.isNotBlank())
            assertTrue("Blank emoji for ${mood.name}", mood.emoji.isNotBlank())
        }
    }

    @Test
    fun d1JsonParser_resolvesJoinAndRejoinPollStatuses() {
        assertEquals("PENDING_APPROVAL", D1JsonParser.resolveJoinStatusKind("PENDING_APPROVAL"))
        assertEquals("PENDING_APPROVAL", D1JsonParser.resolveJoinStatusKind("  pending_approval "))
        assertEquals("JOINED", D1JsonParser.resolveJoinStatusKind("JOINED"))
        assertEquals("JOINED", D1JsonParser.resolveJoinStatusKind(""))
        assertEquals("JOINED", D1JsonParser.resolveJoinStatusKind(null))

        assertEquals("PENDING", D1JsonParser.resolveRejoinPollStatusKind("PENDING"))
        assertEquals("APPROVED", D1JsonParser.resolveRejoinPollStatusKind("approved"))
        assertEquals("REJECTED", D1JsonParser.resolveRejoinPollStatusKind("REJECTED"))
        assertEquals("CANCELLED", D1JsonParser.resolveRejoinPollStatusKind("CANCELLED"))
        assertEquals("EXPIRED", D1JsonParser.resolveRejoinPollStatusKind("EXPIRED"))
        assertEquals("EXPIRED", D1JsonParser.resolveRejoinPollStatusKind("UNKNOWN"))
    }

    @Test
    fun homeDoodleShowcasePolicy_selectsLatestPartnerAndMyDoodlesNewestFirst() {
        assertTrue(HomeDoodleShowcasePolicy.selectCoupleShowcaseDoodles(emptyList()).isEmpty())

        val d = { id: String, isMine: Boolean, ts: Long ->
            com.example.ikapp.core.model.DoodleItem(
                id = id,
                senderName = if (isMine) "Ben" else "Deniz",
                isMine = isMine,
                imageBase64 = "b64-$id",
                note = "n-$id",
                createdAtMillis = ts
            )
        }

        val onlyMine = listOf(d("m1", true, 100L), d("m2", true, 250L))
        assertEquals(listOf("m2"), HomeDoodleShowcasePolicy.selectCoupleShowcaseDoodles(onlyMine).map { it.id })

        val both = listOf(
            d("p1", false, 100L),
            d("m1", true, 150L),
            d("p2", false, 300L),
            d("m2", true, 200L)
        )
        assertEquals(
            listOf("p2", "m2"),
            HomeDoodleShowcasePolicy.selectCoupleShowcaseDoodles(both).map { it.id }
        )

        val mineNewer = both + d("m3", true, 500L)
        assertEquals(
            listOf("m3", "p2"),
            HomeDoodleShowcasePolicy.selectCoupleShowcaseDoodles(mineNewer).map { it.id }
        )
    }

    @Test
    fun profilePhoto_normalizesOptionalAvatarAndDefaultsToNull() {
        assertNull(MediaHelper.normalizeOptionalAvatarBase64(null))
        assertNull(MediaHelper.normalizeOptionalAvatarBase64(""))
        assertNull(MediaHelper.normalizeOptionalAvatarBase64("   "))
        assertNull(MediaHelper.normalizeOptionalAvatarBase64("data:image/jpeg;base64,   "))

        val cleanPayload = "/9j/4AAQSkZJRgABAQAAAQABAAD/2wBDAA=="
        assertEquals(
            cleanPayload,
            MediaHelper.normalizeOptionalAvatarBase64("  data:image/jpeg;base64,$cleanPayload  ")
        )
        assertEquals(cleanPayload, MediaHelper.normalizeOptionalAvatarBase64(cleanPayload))

        val oversized = "A".repeat(MediaHelper.MAX_AVATAR_BASE64_LEN + 1)
        assertNull(MediaHelper.normalizeOptionalAvatarBase64(oversized))

        val city = com.example.ikapp.core.model.CityPresets.findByName("İstanbul")
        val user = com.example.ikapp.core.model.UserProfile(
            id = "a",
            displayName = "Ali",
            city = city
        )
        assertNull(user.avatarBase64)
        assertEquals(cleanPayload, user.copy(avatarBase64 = cleanPayload).avatarBase64)

        val couple = com.example.ikapp.core.model.CoupleInfo(
            coupleId = "c1",
            roomCode = "123456",
            partnerId = "b",
            partnerName = "Deniz",
            partnerCity = city,
            pairedAtMillis = 1L
        )
        assertNull(couple.partnerAvatarBase64)
        assertEquals(cleanPayload, couple.copy(partnerAvatarBase64 = cleanPayload).partnerAvatarBase64)
    }
}
