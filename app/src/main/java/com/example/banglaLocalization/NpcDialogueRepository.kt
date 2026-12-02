package com.example.banglaLocalization

import com.example.businessSystem.BusinessPortfolio
import com.example.businessSystem.BusinessType
import com.example.businessSystem.MarketEvent
import com.example.mapEditor.WorldMapState
import com.example.npcAI.NpcCharacter
import com.example.npcAI.NpcRole

interface NpcAiDialogueProvider {
    val isCloudAiEnabled: Boolean
    suspend fun generateReply(
        npc: NpcCharacter,
        playerMessage: String,
        portfolio: BusinessPortfolio,
        mapState: WorldMapState
    ): String

    fun initialGreeting(npc: NpcCharacter, portfolio: BusinessPortfolio): String
}

class RuleBasedNpcDialogueProvider : NpcAiDialogueProvider {
    override val isCloudAiEnabled: Boolean = false

    override fun initialGreeting(npc: NpcCharacter, portfolio: BusinessPortfolio): String {
        val cattleCount = BanglaStrings.toBanglaDigits(portfolio.livestock.size)
        return when (npc.role) {
            NpcRole.CATTLE_BROKER ->
                "আসসালামু আলাইকুম ইয়াসিন! তোমার গোয়ালে এখন $cattleCount টি পশু দেখলাম। আজ '${portfolio.marketEvent.titleBn}' চলছে — কিছু বিক্রি করবে নাকি?"
            NpcRole.VILLAGER_BUYER ->
                "কেমন আছো ইয়াসিন বাবা? তোমার ${portfolio.activeBusiness.titleBn}-এর খবর ভালো শুনছি। আজ বাজারে কী নতুন জিনিস আছে?"
            NpcRole.RICKSHAW_PULLER ->
                "আরে ইয়াসিন ভাই! সারাদিন রিকশা চালিয়ে একটু বিশ্রাম নিচ্ছি। হাটে মালপত্র আনা-নেওয়া লাগলে আমাকে বলো।"
            NpcRole.TOWN_RESIDENT ->
                "হ্যালো ইয়াসিন ভাই! নতুন ঘরবাড়ি, রাস্তা আর পার্ক বানানোর পর আমাদের এলাকাটা বসবাসের জন্য দারুণ হয়েছে!"
        }
    }

    override suspend fun generateReply(
        npc: NpcCharacter,
        playerMessage: String,
        portfolio: BusinessPortfolio,
        mapState: WorldMapState
    ): String {
        val msg = playerMessage.trim().lowercase()
        val cashText = BanglaStrings.formatTaka(portfolio.cash)
        val farmLevel = BanglaStrings.toBanglaDigits(portfolio.getBusiness(BusinessType.CATTLE_FARM).level)
        val totalStructures = BanglaStrings.toBanglaDigits(mapState.structures.size)

        return when {
            msg.contains("দাম") || msg.contains("বিক্রি") || msg.contains("বাজার") || msg.contains("price") -> {
                when (portfolio.marketEvent) {
                    MarketEvent.EID_UL_ADHA_RUSH ->
                        "এখন ঈদের হাটের বাজার গরম! বড় গরু বিক্রি করলে স্বাভাবিকের চেয়ে ৩৫% বেশি দাম পাবে।"
                    MarketEvent.GRAMIN_MELA ->
                        "মেলা উপলক্ষে চা, মিষ্টি ও দোকানের বেচাকেনা তুঙ্গে। গরুও ভালো দামে যাচ্ছে।"
                    MarketEvent.MONSOON_RAIN ->
                        "বৃষ্টিতে ক্রেতা কিছুটা কম, তবে গরু ধরে রেখে খাবার দিলে পরে আরও ভালো দাম মিলবে।"
                    else ->
                        "এখন হাটের দাম স্থিতিশীল আছে। কয়েকদিন গরু লালন-পালন করে বিক্রি করলে ভালো লাভ হবে।"
                }
            }
            msg.contains("গরু") || msg.contains("ছাগল") || msg.contains("খামার") || msg.contains("cattle") -> {
                if (portfolio.livestock.isEmpty()) {
                    "তোমার গোয়াল এখন খালি দেখছি ইয়াসিন! ব্যবসা প্যানেল থেকে নতুন দেশি ষাঁড় বা ছাগল কিনে শুরু করো।"
                } else {
                    "তোমার খামার এখন ধাপ $farmLevel-এ আছে এবং ${BanglaStrings.toBanglaDigits(portfolio.livestock.size)}টি পশু আছে। নিয়মিত খাবার দিলে স্বাস্থ্য ভালো থাকবে!"
                }
            }
            msg.contains("ম্যাপ") || msg.contains("দোকান") || msg.contains("রাস্তা") || msg.contains("build") -> {
                "বর্তমানে ম্যাপে মোট $totalStructures টি স্থাপনা রয়েছে। 'ম্যাপ এডিট' থেকে রাস্তা, পানি, পার্ক ও ঘরবাড়ি সবই বানাতে এবং ম্যাপ আরও বড় করতে পারবে!"
            }
            msg.contains("টাকা") || msg.contains("ব্যবসা") || msg.contains("সাহায্য") || msg.contains("পরামর্শ") -> {
                "তোমার হাতে এখন $cashText আছে। গরুর খামারের পাশাপাশি চায়ের টং বা দুধ-মিষ্টির দোকান চালু করলে প্রতিদিন নিয়মিত আয় হবে!"
            }
            msg.contains("সালাম") || msg.contains("কেমন") || msg.contains("হ্যালো") || msg.contains("hi") -> {
                "ওয়ালাইকুম আসসালাম ইয়াসিন! আলহামদুলিল্লাহ ভালো আছি। তোমার '${portfolio.statusTitleBn()}' খেতাব শুনে খুব খুশি হলাম।"
            }
            else -> {
                when (npc.role) {
                    NpcRole.CATTLE_BROKER ->
                        "ঠিক বলেছো ইয়াসিন! ${portfolio.marketEvent.titleBn} অবস্থায় খামারের দিকে নজর রাখাই বুদ্ধিমানের কাজ।"
                    NpcRole.VILLAGER_BUYER ->
                        "খুব ভালো কথা বললে ইয়াসিন বাবা! আমাদের হাট ও গ্রামের উন্নতিতে তোমার অবদান সবাই দেখছে।"
                    NpcRole.RICKSHAW_PULLER ->
                        "নতুন রাস্তায় রিকশা আর ভ্যান বেশ চলছে। তোমার ব্যবসা আরও বড় হোক, এই দোয়া করি!"
                    NpcRole.TOWN_RESIDENT ->
                        "পাড়ায় নতুন বসতবাড়ি ও পার্ক থাকলে মানুষজনও বাড়বে আর রাতে সবাই শান্তিতে ঘুমাতে পারবে।"
                }
            }
        }
    }
}
