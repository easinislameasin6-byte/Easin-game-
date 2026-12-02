package com.example.businessSystem

enum class BusinessType(
    val titleBn: String,
    val subtitleBn: String,
    val unlockCost: Int,
    val baseDailyIncome: Int,
    val baseDailyUpkeep: Int,
    val baseUpgradeCost: Int
) {
    CATTLE_FARM(
        titleBn = "গরুর খামার ও ব্যবসা",
        subtitleBn = "দেশি ষাঁড়, শাহীওয়াল ও ছাগল পালন করে হাটে বিক্রি",
        unlockCost = 0,
        baseDailyIncome = 1200,
        baseDailyUpkeep = 450,
        baseUpgradeCost = 18000
    ),
    DAIRY_SHOP(
        titleBn = "খাঁটি দুধ ও মিষ্টির দোকান",
        subtitleBn = "খামারের দুধ থেকে দই, রসগোল্লা ও ঘি বিক্রি",
        unlockCost = 22000,
        baseDailyIncome = 3400,
        baseDailyUpkeep = 900,
        baseUpgradeCost = 25000
    ),
    AGRO_TRADING(
        titleBn = "ধান-সবজির আড়ত",
        subtitleBn = "স্থানীয় কৃষকদের কাছ থেকে পাইকারি ফসল সংগ্রহ ও বিক্রি",
        unlockCost = 35000,
        baseDailyIncome = 5200,
        baseDailyUpkeep = 1400,
        baseUpgradeCost = 32000
    ),
    TEA_STALL(
        titleBn = "ইয়াসিনের চায়ের টং",
        subtitleBn = "হাটের মোড়ে জমজমাট চা-বিস্কুট ও আড্ডার কেন্দ্র",
        unlockCost = 12000,
        baseDailyIncome = 2100,
        baseDailyUpkeep = 550,
        baseUpgradeCost = 15000
    )
}

enum class LivestockBreed(
    val nameBn: String,
    val tagBn: String,
    val buyPrice: Int,
    val dailyUpkeep: Int,
    val baseSellPrice: Int,
    val maxGrowthDays: Int
) {
    LOCAL_GOAT(
        nameBn = "ব্ল্যাক বেঙ্গল ছাগল",
        tagBn = "কম পুঁজিতে শুরু",
        buyPrice = 6500,
        dailyUpkeep = 180,
        baseSellPrice = 9200,
        maxGrowthDays = 3
    ),
    DESHI_COW(
        nameBn = "দেশি লাল ষাঁড়",
        tagBn = "হাটে জনপ্রিয়",
        buyPrice = 16000,
        dailyUpkeep = 420,
        baseSellPrice = 23500,
        maxGrowthDays = 4
    ),
    SAHIWAL_BULL(
        nameBn = "শাহীওয়াল গরু",
        tagBn = "মাংস ও চাহিদা বেশি",
        buyPrice = 28000,
        dailyUpkeep = 680,
        baseSellPrice = 42000,
        maxGrowthDays = 5
    ),
    FRIESIAN_HEAVY(
        nameBn = "বড় ফ্রিজিয়ান গরু",
        tagBn = "উচ্চ মুনাফা",
        buyPrice = 42000,
        dailyUpkeep = 950,
        baseSellPrice = 65000,
        maxGrowthDays = 6
    )
}

data class CattleLot(
    val id: String,
    val breed: LivestockBreed,
    val daysOwned: Int = 0,
    val fedToday: Boolean = false,
    val health: Int = 100
) {
    fun estimatedValue(demandMultiplier: Float, farmLevel: Int): Int {
        val growthRatio = (daysOwned.coerceAtMost(breed.maxGrowthDays)).toFloat() / breed.maxGrowthDays
        val levelBonus = 1f + (farmLevel - 1) * 0.08f
        val healthFactor = (health.coerceIn(40, 115)) / 100f
        val baseSpan = breed.buyPrice + ((breed.baseSellPrice - breed.buyPrice) * growthRatio)
        return (baseSpan * demandMultiplier * levelBonus * healthFactor).toInt()
    }
}

enum class MarketEvent(
    val titleBn: String,
    val descriptionBn: String,
    val cattleDemandMultiplier: Float,
    val shopIncomeMultiplier: Float
) {
    NORMAL_HAAT(
        titleBn = "স্বাভাবিক সাপ্তাহিক হাট",
        descriptionBn = "বাজারে ক্রেতা-বিক্রেতার ভিড় স্বাভাবিক রয়েছে।",
        cattleDemandMultiplier = 1.0f,
        shopIncomeMultiplier = 1.0f
    ),
    EID_UL_ADHA_RUSH(
        titleBn = "ঈদুল আজহার গরু হাট জমজমাট!",
        descriptionBn = "কোরবানির হাটে গরুর চাহিদা ও দাম ৩৫% বেড়েছে!",
        cattleDemandMultiplier = 1.35f,
        shopIncomeMultiplier = 1.15f
    ),
    MONSOON_RAIN(
        titleBn = "বর্ষার টানা বৃষ্টি",
        descriptionBn = "রাস্তা কর্দমাক্ত, ভ্যান ভাড়া একটু বাড়লেও চায়ের দোকানে ভিড় বেশি।",
        cattleDemandMultiplier = 0.92f,
        shopIncomeMultiplier = 1.12f
    ),
    GRAMIN_MELA(
        titleBn = "পহেলা বৈশাখ ও গ্রামীণ মেলা",
        descriptionBn = "মিষ্টি, চা ও হাটের সব দোকানে দারুণ বেচাকেনা চলছে!",
        cattleDemandMultiplier = 1.12f,
        shopIncomeMultiplier = 1.35f
    ),
    WINTER_HARVEST(
        titleBn = "নবান্ন ও শীতের আমেজ",
        descriptionBn = "নতুন ধান ও সবজির সরবরাহে আড়ত ও খামারে স্বস্তি ফিরেছে।",
        cattleDemandMultiplier = 1.10f,
        shopIncomeMultiplier = 1.25f
    )
}

data class BusinessUnitState(
    val type: BusinessType,
    val unlocked: Boolean,
    val level: Int = 1,
    val totalProfitEarned: Int = 0
) {
    fun upgradeCost(): Int = type.baseUpgradeCost * level
    fun dailyIncome(event: MarketEvent): Int {
        if (!unlocked) return 0
        val levelMul = 1f + (level - 1) * 0.45f
        val eventMul = if (type == BusinessType.CATTLE_FARM) event.cattleDemandMultiplier else event.shopIncomeMultiplier
        return (type.baseDailyIncome * levelMul * eventMul).toInt()
    }
    fun dailyUpkeep(): Int {
        if (!unlocked) return 0
        return (type.baseDailyUpkeep * (1f + (level - 1) * 0.25f)).toInt()
    }
}

data class LedgerEntry(
    val day: Int,
    val messageBn: String,
    val deltaCash: Int
)
