package com.example.ikapp.core.data

import com.example.ikapp.core.model.DailyQuestionState

/**
 * Günün Sorusu kilit kuralı.
 * Backend'deki `get_daily_question_state` RPC fonksiyonunun istemci/test karşılığı:
 * Kullanıcı kendi cevabını göndermeden `partnerAnswer` ASLA görünür hale gelmez.
 */
object DailyAnswerLockPolicy {

    fun buildState(
        questionId: String,
        dateKey: String,
        questionText: String,
        category: String,
        rawMyAnswer: String?,
        rawPartnerAnswer: String?
    ): DailyQuestionState {
        val myClean = rawMyAnswer?.trim()?.takeIf { it.isNotEmpty() }
        val partnerClean = rawPartnerAnswer?.trim()?.takeIf { it.isNotEmpty() }
        val partnerHasAnswered = partnerClean != null
        val canReveal = myClean != null && partnerHasAnswered

        return DailyQuestionState(
            questionId = questionId,
            dateKey = dateKey,
            questionText = questionText,
            category = category,
            myAnswer = myClean,
            partnerHasAnswered = partnerHasAnswered,
            partnerAnswer = if (canReveal) partnerClean else null
        )
    }
}
