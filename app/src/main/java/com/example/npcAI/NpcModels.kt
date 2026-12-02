package com.example.npcAI

import androidx.annotation.DrawableRes
import com.example.R

enum class NpcRole(val labelBn: String) {
    CATTLE_BROKER("গরুর ব্যাপারী"),
    VILLAGER_BUYER("ক্রেতা ও গ্রামবাসী"),
    RICKSHAW_PULLER("রিকশাচালক"),
    TOWN_RESIDENT("পাড়ার বাসিন্দা")
}

enum class NpcActivityState(val statusBn: String) {
    WANDERING("রাস্তায় হাঁটছে"),
    BROWSING_HAAT("দোকান ও হাটে ঘুরছে"),
    INSPECTING_CATTLE("গরু দেখছে"),
    TEA_BREAK("চায়ের দোকানে আড্ডা দিচ্ছে"),
    RELAXING_AT_PARK("পার্কে বিশ্রাম নিচ্ছে"),
    SLEEPING_AT_HOME("ঘরে ঘুমাচ্ছে")
}

data class NpcCharacter(
    val id: String,
    val nameBn: String,
    val role: NpcRole,
    @DrawableRes val portraitRes: Int,
    val shirtColorHex: Long,
    val accentColorHex: Long,
    val isFemale: Boolean = false,
    val hasBeard: Boolean = false,
    val isYouth: Boolean = false,
    val homeStructureId: String? = null,
    val x: Float,
    val y: Float,
    val targetX: Float,
    val targetY: Float,
    val facingRad: Float = 0f,
    val isWalking: Boolean = false,
    val activity: NpcActivityState = NpcActivityState.WANDERING,
    val speechBubbleBn: String? = null,
    val bubbleTimerSec: Float = 0f,
    val waitTimerSec: Float = 1.5f
)
