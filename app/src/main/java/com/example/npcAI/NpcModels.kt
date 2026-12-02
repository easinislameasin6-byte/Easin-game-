package com.example.npcAI

import androidx.annotation.DrawableRes

enum class NpcRole(val labelBn: String, val designationBn: String) {
    TEACHER("শিক্ষক", "স্কুল টিচার"),
    STUDENT("শিক্ষার্থী", "স্কুল শিক্ষার্থী"),
    OFFICE_WORKER("অফিস কর্মী", "প্রশাসনিক কর্মকর্তা"),
    COURT_OFFICER("আদালত কর্মকর্তা", "বিচারক ও আইনজীবী"),
    POLICE_OFFICER("পুলিশ অফিসার", "আইন-শৃঙ্খলা বাহিনী"),
    CATTLE_WORKER("খামার কর্মী", "গোয়াল ও পশু পরিচর্যাকারী"),
    TEA_SELLER("চা বিক্রেতা", "চায়ের দোকানদার"),
    SHOPKEEPER("ব্যবসায়ী ও দোকানি", "হাট-বাজার বিক্রেতা"),
    TOWN_RESIDENT("শহরবাসী", "স্থানীয় নাগরিক")
}

enum class NpcActivityState(val statusBn: String) {
    TEACHING_AT_SCHOOL("স্কুলে ক্লাস নিচ্ছেন"),
    STUDYING_AT_SCHOOL("স্কুলে পড়াশোনা করছে"),
    WORKING_AT_OFFICE("অফিসে কাজ করছেন"),
    WORKING_AT_COURT("আদালতে বিচার ও আইনি কাজে"),
    PATROLLING_POLICE("থানা ও রাস্তায় নিরাপত্তা টহলে"),
    WORKING_AT_CATTLE_SHED("গোয়ালঘরে গরু পরিচর্যা করছে"),
    WORKING_AT_TEA_STALL("চায়ের দোকানে চা তৈরি ও বিক্রি করছে"),
    WORKING_AT_SHOP("দোকানে বেচাকেনা করছে"),
    DRINKING_TEA("চায়ের দোকানে চা খাচ্ছে"),
    BROWSING_HAAT("দোকান ও হাটে কেনাকাটা করছে"),
    RELAXING_AT_PARK("পার্কে বিশ্রাম নিচ্ছে"),
    WANDERING("রাস্তায় হাঁটছে"),
    SLEEPING_AT_HOME("বাড়িতে ঘুমাচ্ছে")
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
    val assignedStructureId: String? = null,
    val x: Float,
    val y: Float,
    val targetX: Float,
    val targetY: Float,
    val facingRad: Float = 0f,
    val isWalking: Boolean = false,
    val activity: NpcActivityState = NpcActivityState.WANDERING,
    val waitTimerSec: Float = 1.5f,
    val pathWaypoints: List<Pair<Int, Int>> = emptyList()
)
