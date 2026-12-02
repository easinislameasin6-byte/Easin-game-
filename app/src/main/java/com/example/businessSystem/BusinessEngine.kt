package com.example.businessSystem

import com.example.banglaLocalization.BanglaStrings
import kotlin.random.Random

data class BusinessPortfolio(
    val cash: Int = 45000,
    val reputation: Int = 15,
    val day: Int = 1,
    val activeBusiness: BusinessType = BusinessType.CATTLE_FARM,
    val marketEvent: MarketEvent = MarketEvent.NORMAL_HAAT,
    val businesses: List<BusinessUnitState> = defaultBusinesses(),
    val livestock: List<CattleLot> = listOf(
        CattleLot(id = "cow_init_1", breed = LivestockBreed.DESHI_COW, daysOwned = 1, fedToday = false, health = 95)
    ),
    val recentLogs: List<LedgerEntry> = listOf(
        LedgerEntry(1, "ইয়াসিন ৪৫,০০০ টাকা পুঁজি ও একটি দেশি ষাঁড় নিয়ে ব্যবসা শুরু করেছে।", 45000)
    )
) {
    fun getBusiness(type: BusinessType): BusinessUnitState =
        businesses.first { it.type == type }

    fun cattleCapacity(): Int = 3 + (getBusiness(BusinessType.CATTLE_FARM).level * 2)

    fun statusTitleBn(): String = when {
        cash >= 250000 || reputation >= 120 -> "জেলার সেরা ব্যবসায়ী"
        cash >= 120000 || reputation >= 65 -> "প্রতিষ্ঠিত খামারি ও মহাজন"
        cash >= 65000 || reputation >= 35 -> "উদীয়মান হাট ব্যবসায়ী"
        else -> "নতুন উদ্যোক্তা ইয়াসিন"
    }

    companion object {
        fun defaultBusinesses(): List<BusinessUnitState> = listOf(
            BusinessUnitState(BusinessType.CATTLE_FARM, unlocked = true, level = 1),
            BusinessUnitState(BusinessType.TEA_STALL, unlocked = false, level = 1),
            BusinessUnitState(BusinessType.DAIRY_SHOP, unlocked = false, level = 1),
            BusinessUnitState(BusinessType.AGRO_TRADING, unlocked = false, level = 1)
        )
    }
}

sealed interface BusinessActionResult {
    data class Success(val portfolio: BusinessPortfolio, val feedbackBn: String) : BusinessActionResult
    data class Failure(val reasonBn: String) : BusinessActionResult
}

object BusinessEngine {

    fun buyCattle(portfolio: BusinessPortfolio, breed: LivestockBreed, idGenerator: () -> String): BusinessActionResult {
        if (portfolio.livestock.size >= portfolio.cattleCapacity()) {
            return BusinessActionResult.Failure(
                "গোয়ালঘরে জায়গা পূর্ণ (${BanglaStrings.toBanglaDigits(portfolio.cattleCapacity())}টি)! খামার আপগ্রেড করুন।"
            )
        }
        if (portfolio.cash < breed.buyPrice) {
            return BusinessActionResult.Failure(
                "${breed.nameBn} কিনতে ${BanglaStrings.formatTaka(breed.buyPrice)} প্রয়োজন!"
            )
        }
        val newLot = CattleLot(
            id = idGenerator(),
            breed = breed,
            daysOwned = 0,
            fedToday = true,
            health = 95
        )
        val newCash = portfolio.cash - breed.buyPrice
        val log = LedgerEntry(portfolio.day, "${breed.nameBn} কেনা হয়েছে", -breed.buyPrice)
        return BusinessActionResult.Success(
            portfolio = portfolio.copy(
                cash = newCash,
                livestock = portfolio.livestock + newLot,
                reputation = portfolio.reputation + 1,
                recentLogs = (listOf(log) + portfolio.recentLogs).take(12)
            ),
            feedbackBn = "${breed.nameBn} গোয়ালঘরে তোলা হয়েছে!"
        )
    }

    fun feedAllLivestock(portfolio: BusinessPortfolio): BusinessActionResult {
        val unfed = portfolio.livestock.filter { !it.fedToday }
        if (unfed.isEmpty()) {
            return BusinessActionResult.Failure("সব গরু-ছাগল আজকের খাবার পেয়েছে!")
        }
        val totalFeedCost = unfed.sumOf { it.breed.dailyUpkeep }
        if (portfolio.cash < totalFeedCost) {
            return BusinessActionResult.Failure("খাবার কেনার জন্য ${BanglaStrings.formatTaka(totalFeedCost)} নেই!")
        }
        val updated = portfolio.livestock.map { lot ->
            if (!lot.fedToday) {
                lot.copy(fedToday = true, health = (lot.health + 8).coerceAtMost(115))
            } else lot
        }
        val log = LedgerEntry(portfolio.day, "পশুখাদ্য ও পরিচর্যা খরচ", -totalFeedCost)
        return BusinessActionResult.Success(
            portfolio = portfolio.copy(
                cash = portfolio.cash - totalFeedCost,
                livestock = updated,
                recentLogs = (listOf(log) + portfolio.recentLogs).take(12)
            ),
            feedbackBn = "খামারের সব পশুকে পুষ্টিকর ঘাস ও খৈল খাওয়ানো হয়েছে!"
        )
    }

    fun sellCattle(portfolio: BusinessPortfolio, lotId: String): BusinessActionResult {
        val lot = portfolio.livestock.find { it.id == lotId }
            ?: return BusinessActionResult.Failure("পশুটি খুঁজে পাওয়া যায়নি।")
        val farmLevel = portfolio.getBusiness(BusinessType.CATTLE_FARM).level
        val salePrice = lot.estimatedValue(portfolio.marketEvent.cattleDemandMultiplier, farmLevel)
        val profit = salePrice - lot.breed.buyPrice
        val updatedBusinesses = portfolio.businesses.map { b ->
            if (b.type == BusinessType.CATTLE_FARM) {
                b.copy(totalProfitEarned = b.totalProfitEarned + profit.coerceAtLeast(0))
            } else b
        }
        val repGain = if (profit > 0) 3 else 1
        val log = LedgerEntry(portfolio.day, "${lot.breed.nameBn} হাটে বিক্রি", salePrice)
        return BusinessActionResult.Success(
            portfolio = portfolio.copy(
                cash = portfolio.cash + salePrice,
                reputation = portfolio.reputation + repGain,
                businesses = updatedBusinesses,
                livestock = portfolio.livestock.filterNot { it.id == lotId },
                recentLogs = (listOf(log) + portfolio.recentLogs).take(12)
            ),
            feedbackBn = "${lot.breed.nameBn} ${BanglaStrings.formatTaka(salePrice)} টাকায় বিক্রি হয়েছে!"
        )
    }

    fun unlockBusiness(portfolio: BusinessPortfolio, type: BusinessType): BusinessActionResult {
        val target = portfolio.getBusiness(type)
        if (target.unlocked) {
            return BusinessActionResult.Success(portfolio.copy(activeBusiness = type), "${type.titleBn} এখন সক্রিয়।")
        }
        if (portfolio.cash < type.unlockCost) {
            return BusinessActionResult.Failure("${type.titleBn} চালু করতে ${BanglaStrings.formatTaka(type.unlockCost)} লাগবে!")
        }
        val updated = portfolio.businesses.map {
            if (it.type == type) it.copy(unlocked = true) else it
        }
        val log = LedgerEntry(portfolio.day, "নতুন ব্যবসা: ${type.titleBn}", -type.unlockCost)
        return BusinessActionResult.Success(
            portfolio = portfolio.copy(
                cash = portfolio.cash - type.unlockCost,
                reputation = portfolio.reputation + 8,
                activeBusiness = type,
                businesses = updated,
                recentLogs = (listOf(log) + portfolio.recentLogs).take(12)
            ),
            feedbackBn = "অভিনন্দন! ইয়াসিন '${type.titleBn}' চালু করেছে!"
        )
    }

    fun switchActiveBusiness(portfolio: BusinessPortfolio, type: BusinessType): BusinessPortfolio {
        if (!portfolio.getBusiness(type).unlocked) return portfolio
        return portfolio.copy(activeBusiness = type)
    }

    fun upgradeBusiness(portfolio: BusinessPortfolio, type: BusinessType): BusinessActionResult {
        val target = portfolio.getBusiness(type)
        if (!target.unlocked) return BusinessActionResult.Failure("আগে ব্যবসাটি চালু করুন!")
        if (target.level >= 5) return BusinessActionResult.Failure("এই ব্যবসাটি সর্বোচ্চ ধাপে পৌঁছে গেছে!")
        val cost = target.upgradeCost()
        if (portfolio.cash < cost) {
            return BusinessActionResult.Failure("আপগ্রেডের জন্য ${BanglaStrings.formatTaka(cost)} প্রয়োজন!")
        }
        val updated = portfolio.businesses.map {
            if (it.type == type) it.copy(level = it.level + 1) else it
        }
        val log = LedgerEntry(portfolio.day, "${type.titleBn} ধাপ ${BanglaStrings.toBanglaDigits(target.level + 1)} এ উন্নীত", -cost)
        return BusinessActionResult.Success(
            portfolio = portfolio.copy(
                cash = portfolio.cash - cost,
                reputation = portfolio.reputation + 6,
                businesses = updated,
                recentLogs = (listOf(log) + portfolio.recentLogs).take(12)
            ),
            feedbackBn = "${type.titleBn} এখন ধাপ ${BanglaStrings.toBanglaDigits(target.level + 1)}!"
        )
    }

    fun populationGrowthBonusPercent(citizenCount: Int): Int =
        ((citizenCount - 4).coerceAtLeast(0) * 6).coerceAtMost(180)

    fun advanceDay(
        portfolio: BusinessPortfolio,
        citizenCount: Int = 7,
        civicBonusPercent: Int = 0,
        random: Random = Random.Default
    ): BusinessActionResult {
        val nextDay = portfolio.day + 1
        var totalIncome = 0
        var totalUpkeep = 0

        val popBonus = populationGrowthBonusPercent(citizenCount)
        val totalMultiplier = 1f + (popBonus + civicBonusPercent) / 100f

        val updatedBusinesses = portfolio.businesses.map { b ->
            if (b.unlocked) {
                val inc = (b.dailyIncome(portfolio.marketEvent) * totalMultiplier).toInt()
                val upk = b.dailyUpkeep()
                totalIncome += inc
                totalUpkeep += upk
                b.copy(totalProfitEarned = b.totalProfitEarned + (inc - upk))
            } else b
        }

        val updatedLivestock = portfolio.livestock.map { lot ->
            val nextHealth = if (lot.fedToday) {
                (lot.health + 2).coerceAtMost(115)
            } else {
                (lot.health - 12).coerceAtLeast(45)
            }
            lot.copy(
                daysOwned = lot.daysOwned + 1,
                fedToday = false,
                health = nextHealth
            )
        }

        val net = totalIncome - totalUpkeep
        val nextCash = (portfolio.cash + net).coerceAtLeast(0)

        // Pick next market event every 2-3 days or randomly
        val nextEvent = if (nextDay % 2 == 0 || random.nextFloat() < 0.45f) {
            MarketEvent.entries[random.nextInt(MarketEvent.entries.size)]
        } else {
            portfolio.marketEvent
        }

        val log = LedgerEntry(
            day = nextDay,
            messageBn = "দিন ${BanglaStrings.toBanglaDigits(nextDay)} (শহর বোনাস +${BanglaStrings.toBanglaDigits(popBonus + civicBonusPercent)}%): আয় ${BanglaStrings.formatTaka(totalIncome)}, খরচ ${BanglaStrings.formatTaka(totalUpkeep)}",
            deltaCash = net
        )

        return BusinessActionResult.Success(
            portfolio = portfolio.copy(
                cash = nextCash,
                day = nextDay,
                reputation = portfolio.reputation + if (net > 0) 2 else 0,
                marketEvent = nextEvent,
                businesses = updatedBusinesses,
                livestock = updatedLivestock,
                recentLogs = (listOf(log) + portfolio.recentLogs).take(12)
            ),
            feedbackBn = "নতুন দিন! নিট আয় ${BanglaStrings.formatTaka(net)} (জনসংখ্যা ও শহর বোনাস +${BanglaStrings.toBanglaDigits(popBonus + civicBonusPercent)}%)"
        )
    }
}
