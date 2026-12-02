package com.example.npcAI

import com.example.R
import com.example.businessSystem.BusinessPortfolio
import com.example.businessSystem.MarketEvent
import com.example.mapEditor.MapStructure
import com.example.mapEditor.StructureType
import com.example.mapEditor.TileType
import com.example.mapEditor.WorldMapState
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.random.Random

data class NpcChatMessage(
    val isPlayer: Boolean,
    val senderBn: String,
    val textBn: String
)

object NpcAiEngine {

    private val newbornNamesMale = listOf("তানভীর", "সাদমান", "আরিফ", "মাহিন", "রাফি", "নাঈম", "সাকিব")
    private val newbornNamesFemale = listOf("তানিয়া", "মীম", "নুসরাত", "সাদিয়া", "রাইসা", "তাসনিম", "জারা")
    private val residentColors = listOf(0xFF2E7D32L, 0xFF6A1B9AL, 0xFF00838FL, 0xFFD84315L, 0xFF3949ABL, 0xFFC2185BL)

    fun createInitialNpcs(): List<NpcCharacter> = listOf(
        NpcCharacter(
            id = "npc_rahim",
            nameBn = "রহিম চাচা",
            role = NpcRole.CATTLE_BROKER,
            portraitRes = R.drawable.img_rahim_human_1796248317599,
            shirtColorHex = 0xFFEFE6D5,
            accentColorHex = 0xFFB71C1C,
            hasBeard = true,
            homeStructureId = "str_house_1",
            x = 3.2f,
            y = 2.3f,
            targetX = 3.2f,
            targetY = 2.3f,
            activity = NpcActivityState.INSPECTING_CATTLE,
            speechBubbleBn = "ইয়াসিন, ভালো ষাঁড় আছে নাকি?",
            bubbleTimerSec = 4.2f
        ),
        NpcCharacter(
            id = "npc_fatema",
            nameBn = "ফাতেমা খালা",
            role = NpcRole.VILLAGER_BUYER,
            portraitRes = R.drawable.img_fatema_human_1796248317322,
            shirtColorHex = 0xFFB8422B,
            accentColorHex = 0xFFE6A72E,
            isFemale = true,
            homeStructureId = "str_house_2",
            x = 10.2f,
            y = 2.6f,
            targetX = 10.2f,
            targetY = 2.6f,
            activity = NpcActivityState.BROWSING_HAAT,
            speechBubbleBn = "হাটের জিনিসগুলো বেশ টাটকা!",
            bubbleTimerSec = 3.2f
        ),
        NpcCharacter(
            id = "npc_karim",
            nameBn = "করিম ভাই",
            role = NpcRole.RICKSHAW_PULLER,
            portraitRes = R.drawable.img_karim_human_1796248317048,
            shirtColorHex = 0xFF5D9CEC,
            accentColorHex = 0xFFD32F2F,
            homeStructureId = "str_house_3",
            x = 7.5f,
            y = 5.4f,
            targetX = 7.5f,
            targetY = 5.4f,
            activity = NpcActivityState.WANDERING
        ),
        NpcCharacter(
            id = "npc_amin",
            nameBn = "আমিন",
            role = NpcRole.TOWN_RESIDENT,
            portraitRes = R.drawable.img_yasin_human_1796248316770,
            shirtColorHex = 0xFF00838F,
            accentColorHex = 0xFFFFCA28,
            homeStructureId = "str_house_2",
            x = 5.2f,
            y = 8.4f,
            targetX = 5.2f,
            targetY = 8.4f,
            activity = NpcActivityState.RELAXING_AT_PARK,
            speechBubbleBn = "পার্কে বাতাস বেশ সুন্দর!",
            bubbleTimerSec = 3.5f
        ),
        NpcCharacter(
            id = "npc_sumaiya",
            nameBn = "সুমাইয়া",
            role = NpcRole.TOWN_RESIDENT,
            portraitRes = R.drawable.img_fatema_human_1796248317322,
            shirtColorHex = 0xFF8E24AA,
            accentColorHex = 0xFFFFD54F,
            isFemale = true,
            homeStructureId = "str_house_2",
            x = 11.4f,
            y = 4.2f,
            targetX = 11.4f,
            targetY = 4.2f,
            activity = NpcActivityState.BROWSING_HAAT
        ),
        NpcCharacter(
            id = "npc_rafiq",
            nameBn = "রফিক মিয়া",
            role = NpcRole.TOWN_RESIDENT,
            portraitRes = R.drawable.img_karim_human_1796248317048,
            shirtColorHex = 0xFF2E7D32,
            accentColorHex = 0xFFD84315,
            homeStructureId = "str_house_3",
            x = 8.8f,
            y = 7.5f,
            targetX = 8.8f,
            targetY = 7.5f,
            activity = NpcActivityState.WANDERING
        ),
        NpcCharacter(
            id = "npc_hasan",
            nameBn = "হাসান",
            role = NpcRole.TOWN_RESIDENT,
            portraitRes = R.drawable.img_rahim_human_1796248317599,
            shirtColorHex = 0xFFD84315,
            accentColorHex = 0xFF1565C0,
            homeStructureId = "str_house_1",
            x = 4.4f,
            y = 5.2f,
            targetX = 4.4f,
            targetY = 5.2f,
            activity = NpcActivityState.WANDERING
        )
    )

    fun isNightHour(hourOfDay: Float): Boolean = hourOfDay >= 20.5f || hourOfDay < 5.5f

    fun step(
        npcs: List<NpcCharacter>,
        mapState: WorldMapState,
        portfolio: BusinessPortfolio,
        hourOfDay: Float,
        dtSec: Float,
        random: Random = Random.Default
    ): List<NpcCharacter> {
        val isNight = isNightHour(hourOfDay)
        val houses = mapState.structures.filter {
            it.type == StructureType.SMALL_HOUSE || it.type == StructureType.LARGE_HOUSE
        }

        return npcs.map { npc ->
            val dx = npc.targetX - npc.x
            val dy = npc.targetY - npc.y
            val dist = hypot(dx, dy)

            var nx = npc.x
            var ny = npc.y
            var nextTargetX = npc.targetX
            var nextTargetY = npc.targetY
            var nextWait = npc.waitTimerSec
            var nextActivity = npc.activity
            var nextFacing = npc.facingRad
            var walking = false

            if (dist > 0.10f) {
                val speed = (if (isNight) 1.35f else 0.95f) * dtSec
                val step = minOf(speed, dist)
                nx += (dx / dist) * step
                ny += (dy / dist) * step
                nextFacing = atan2(dy, dx)
                walking = true
            } else {
                if (isNight && houses.isNotEmpty()) {
                    val myHome = houses.firstOrNull { it.id == npc.homeStructureId } ?: houses.first()
                    val hx = myHome.gridX + 0.5f
                    val hy = myHome.gridY + 0.72f
                    if (hypot(hx - npc.x, hy - npc.y) > 0.35f) {
                        nextTargetX = hx
                        nextTargetY = hy
                    } else {
                        nextActivity = NpcActivityState.SLEEPING_AT_HOME
                    }
                } else {
                    if (npc.activity == NpcActivityState.SLEEPING_AT_HOME) {
                        nextActivity = NpcActivityState.WANDERING
                        nextWait = 0f
                    }
                    nextWait -= dtSec
                    if (nextWait <= 0f) {
                        val destination = pickRoutineDestination(npc, mapState, random)
                        nextTargetX = destination.first
                        nextTargetY = destination.second
                        nextActivity = destination.third
                        nextWait = 1.8f + random.nextFloat() * 3.0f
                    }
                }
            }

            var bubble = npc.speechBubbleBn
            var bubbleTimer = (npc.bubbleTimerSec - dtSec).coerceAtLeast(0f)
            if (bubbleTimer <= 0f) {
                bubble = null
                if (!isNight && random.nextFloat() < 0.005f) {
                    bubble = generateAmbientLine(npc, portfolio, random)
                    bubbleTimer = 3.8f
                } else if (isNight && nextActivity == NpcActivityState.SLEEPING_AT_HOME && random.nextFloat() < 0.004f) {
                    bubble = "💤 ঘুমাচ্ছে..."
                    bubbleTimer = 2.6f
                }
            }

            npc.copy(
                x = nx,
                y = ny,
                targetX = nextTargetX,
                targetY = nextTargetY,
                facingRad = nextFacing,
                isWalking = walking,
                activity = nextActivity,
                waitTimerSec = nextWait,
                speechBubbleBn = bubble,
                bubbleTimerSec = bubbleTimer
            )
        }
    }

    /**
     * Spawns a new villager (autonomous birth / new family member) if housing capacity allows.
     */
    fun trySpawnCitizen(
        currentNpcs: List<NpcCharacter>,
        mapState: WorldMapState,
        idGenerator: () -> String,
        random: Random = Random.Default
    ): Pair<NpcCharacter, String>? {
        val capacity = mapState.totalHousingCapacity()
        if (currentNpcs.size >= capacity) return null

        val houses = mapState.structures.filter {
            it.type == StructureType.SMALL_HOUSE || it.type == StructureType.LARGE_HOUSE
        }
        val home = houses.randomOrNull(random)
        val isFemale = random.nextBoolean()
        val name = if (isFemale) {
            newbornNamesFemale[random.nextInt(newbornNamesFemale.size)]
        } else {
            newbornNamesMale[random.nextInt(newbornNamesMale.size)]
        }
        val portrait = if (isFemale) {
            R.drawable.img_fatema_human_1796248317322
        } else if (random.nextBoolean()) {
            R.drawable.img_karim_human_1796248317048
        } else {
            R.drawable.img_yasin_human_1796248316770
        }
        val sx = (home?.gridX ?: 4) + 0.5f
        val sy = (home?.gridY ?: 4) + 0.9f
        val citizen = NpcCharacter(
            id = idGenerator(),
            nameBn = name,
            role = NpcRole.TOWN_RESIDENT,
            portraitRes = portrait,
            shirtColorHex = residentColors[random.nextInt(residentColors.size)],
            accentColorHex = 0xFFFFCA28,
            isFemale = isFemale,
            isYouth = true,
            homeStructureId = home?.id,
            x = sx,
            y = sy,
            targetX = (sx + 1f).coerceIn(0.5f, mapState.cols - 0.5f),
            targetY = sy,
            speechBubbleBn = "নতুন সদস্য '$name' পাড়ায় এসেছে!",
            bubbleTimerSec = 4.2f
        )
        return citizen to "গ্রামে নতুন নাগরিক '$name' যুক্ত হয়েছে (জন্ম/নতুন পরিবার)!"
    }

    /**
     * Villagers autonomously build a small house, park bench, tree, or shop on an available plot!
     */
    fun tryAutonomousVillageBuild(
        mapState: WorldMapState,
        idGenerator: () -> String,
        random: Random = Random.Default
    ): Pair<WorldMapState, String>? {
        val candidates = mutableListOf<Pair<Int, Int>>()
        for (y in 0 until mapState.rows) {
            for (x in 0 until mapState.cols) {
                val tile = mapState.tileAt(x, y)
                if (tile != null && tile.buildable && mapState.structureAt(x, y) == null) {
                    candidates.add(Pair(x, y))
                }
            }
        }
        if (candidates.isEmpty()) return null
        val (bx, by) = candidates[random.nextInt(candidates.size)]
        val tile = mapState.tileAt(bx, by)
        val buildType = when (tile) {
            TileType.PARK_LAWN -> if (random.nextBoolean()) StructureType.BAMBOO_BENCH else StructureType.BANYAN_TREE
            TileType.MARKET_PLAZA -> if (random.nextBoolean()) StructureType.HAAT_STALL else StructureType.TEA_STALL
            else -> if (random.nextFloat() < 0.65f) StructureType.SMALL_HOUSE else StructureType.BANYAN_TREE
        }
        val structure = MapStructure(
            id = idGenerator(),
            type = buildType,
            gridX = bx,
            gridY = by
        )
        val updated = mapState.copy(structures = mapState.structures + structure)
        return updated to "গ্রামবাসীরা নিজেরাই একটি নতুন '${buildType.titleBn}' তৈরি করেছে!"
    }

    private fun pickRoutineDestination(
        npc: NpcCharacter,
        mapState: WorldMapState,
        random: Random
    ): Triple<Float, Float, NpcActivityState> {
        val shed = mapState.structures.firstOrNull { it.type == StructureType.YASIN_CATTLE_SHED }
        val tea = mapState.structures.firstOrNull { it.type == StructureType.TEA_STALL }
        val park = mapState.structures.filter {
            it.type == StructureType.PARK_FOUNTAIN || it.type == StructureType.BAMBOO_BENCH || it.type == StructureType.BANYAN_TREE
        }.randomOrNull(random)
        val haat = mapState.structures.filter {
            it.type == StructureType.HAAT_STALL ||
                it.type == StructureType.GROCERY_SHOP ||
                it.type == StructureType.PHARMACY_SHOP ||
                it.type == StructureType.DAIRY_BOOTH ||
                it.type == StructureType.AGRO_GODOWN
        }.randomOrNull(random)

        val roll = random.nextFloat()
        if (npc.role == NpcRole.CATTLE_BROKER && roll < 0.45f && shed != null) {
            return Triple(
                (shed.gridX + 0.5f).coerceIn(0.5f, mapState.cols - 0.5f),
                (shed.gridY + 1.15f).coerceIn(0.5f, mapState.rows - 0.5f),
                NpcActivityState.INSPECTING_CATTLE
            )
        }
        if (roll < 0.28f && park != null) {
            return Triple(
                (park.gridX + 0.5f).coerceIn(0.5f, mapState.cols - 0.5f),
                (park.gridY + 0.85f).coerceIn(0.5f, mapState.rows - 0.5f),
                NpcActivityState.RELAXING_AT_PARK
            )
        }
        if (roll < 0.50f && tea != null) {
            return Triple(
                (tea.gridX + 0.4f).coerceIn(0.5f, mapState.cols - 0.5f),
                (tea.gridY + 0.85f).coerceIn(0.5f, mapState.rows - 0.5f),
                NpcActivityState.TEA_BREAK
            )
        }
        if (roll < 0.78f && haat != null) {
            return Triple(
                (haat.gridX + 0.5f).coerceIn(0.5f, mapState.cols - 0.5f),
                (haat.gridY + 1.05f).coerceIn(0.5f, mapState.rows - 0.5f),
                NpcActivityState.BROWSING_HAAT
            )
        }

        // Prefer walking along paved roads, dirt paths, or park lawns
        repeat(14) {
            val gx = random.nextInt(mapState.cols)
            val gy = random.nextInt(mapState.rows)
            val t = mapState.tileAt(gx, gy)
            if (t != null && t.walkable) {
                return Triple(gx + 0.5f, gy + 0.5f, NpcActivityState.WANDERING)
            }
        }
        return Triple(npc.x, npc.y, NpcActivityState.WANDERING)
    }

    private fun generateAmbientLine(
        npc: NpcCharacter,
        portfolio: BusinessPortfolio,
        random: Random
    ): String {
        val eventLines = when (portfolio.marketEvent) {
            MarketEvent.EID_UL_ADHA_RUSH -> listOf(
                "ঈদের হাটে গরুর দাম দারুণ উঠেছে!",
                "বড় ষাঁড় কিনতে আজ শহুরে ক্রেতা এসেছে।"
            )
            MarketEvent.MONSOON_RAIN -> listOf(
                "বৃষ্টিতে কাদা জমেছে, চা খেতে খেতে গল্প করি!",
                "ভ্যান চালানো আজ বেশ কষ্টের।"
            )
            MarketEvent.GRAMIN_MELA -> listOf(
                "মেলার আনন্দে পুরো হাট মুখরিত!",
                "মিষ্টি আর চায়ের দোকানে লম্বা লাইন!"
            )
            else -> emptyList()
        }

        val roleLines = when (npc.role) {
            NpcRole.CATTLE_BROKER -> listOf(
                "ইয়াসিন ভাই, তোমার খামারে ${portfolio.livestock.size}টা পশু দেখলাম!",
                "দেশি ষাঁড়ের কদর এখন খুব বেশি।"
            )
            NpcRole.VILLAGER_BUYER -> listOf(
                "হাটের জিনিসপত্রের মান বেশ ভালো!",
                "নতুন ঘরবাড়ি ও পার্কে পাড়াটা বেশ জমে উঠেছে!"
            )
            NpcRole.RICKSHAW_PULLER -> listOf(
                "নতুন রাস্তায় রিকশা চালাতে দারুণ মজা!",
                "এক কাপ গরম লাল চা হলে মন্দ হয় না!"
            )
            NpcRole.TOWN_RESIDENT -> listOf(
                "পার্কে ও পুকুরপাড়ে বিকেলে হাঁটতে খুব ভালো লাগে!",
                "রাত হলে নিজের ঘরে গিয়ে বিশ্রাম নেব।",
                "আমাদের গ্রামটা দিন দিন শহরের মতো হচ্ছে!"
            )
        }

        val pool = if (eventLines.isNotEmpty() && random.nextBoolean()) eventLines else roleLines
        return pool[random.nextInt(pool.size)]
    }
}
