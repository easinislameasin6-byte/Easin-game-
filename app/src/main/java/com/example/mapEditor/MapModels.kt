package com.example.mapEditor

enum class TileType(
    val labelBn: String,
    val buildable: Boolean,
    val walkable: Boolean,
    val paintCost: Int
) {
    GRASS("সবুজ জমি", buildable = true, walkable = true, paintCost = 50),
    PAVED_ROAD("পাকা রাস্তা", buildable = false, walkable = true, paintCost = 200),
    DIRT_PATH("কাঁচা রাস্তা", buildable = false, walkable = true, paintCost = 80),
    POND_WATER("পানি / পুকুর", buildable = false, walkable = false, paintCost = 150),
    PARK_LAWN("পার্কের ঘাস", buildable = true, walkable = true, paintCost = 180),
    MARKET_PLAZA("হাটের চত্বর", buildable = true, walkable = true, paintCost = 160),
    PLOT_AVAILABLE("খালি ভিটা", buildable = true, walkable = true, paintCost = 60)
}

enum class StructureCategory(val titleBn: String) {
    CIVIC("স্কুল, অফিস ও সেবা"),
    HOUSING("ঘরবাড়ি"),
    BUSINESS("দোকান ও ব্যবসা"),
    PARK("পার্ক ও গাছ"),
    INFRA("রাস্তা ও স্ট্যান্ড")
}

enum class StructureType(
    val titleBn: String,
    val buildCost: Int,
    val category: StructureCategory,
    val shortCode: String,
    val housingCapacity: Int = 0,
    val baseRadiusTiles: Float = 3.0f,
    val cityBonusPercent: Int = 0
) {
    // Civic & Public Services
    SCHOOL(
        titleBn = "স্কুল ও বিদ্যাপীঠ",
        buildCost = 9500,
        category = StructureCategory.CIVIC,
        shortCode = "স্কুল",
        baseRadiusTiles = 4.5f,
        cityBonusPercent = 8
    ),
    OFFICE(
        titleBn = "শহর ও ব্যবসা অফিস",
        buildCost = 11000,
        category = StructureCategory.CIVIC,
        shortCode = "অফিস",
        baseRadiusTiles = 4.2f,
        cityBonusPercent = 10
    ),
    COURT(
        titleBn = "আদালত ভবন",
        buildCost = 14000,
        category = StructureCategory.CIVIC,
        shortCode = "আদালত",
        baseRadiusTiles = 5.0f,
        cityBonusPercent = 9
    ),
    POLICE_STATION(
        titleBn = "পুলিশ স্টেশন (থানা)",
        buildCost = 10500,
        category = StructureCategory.CIVIC,
        shortCode = "থানা",
        baseRadiusTiles = 5.2f,
        cityBonusPercent = 7
    ),
    HOSPITAL(
        titleBn = "স্বাস্থ্য ও ক্লিনিক",
        buildCost = 12000,
        category = StructureCategory.CIVIC,
        shortCode = "ক্লিনিক",
        baseRadiusTiles = 4.5f,
        cityBonusPercent = 6
    ),

    // Housing
    SMALL_HOUSE(
        titleBn = "ছোট বসতবাড়ি",
        buildCost = 3500,
        category = StructureCategory.HOUSING,
        shortCode = "ছোট ঘর",
        housingCapacity = 2,
        baseRadiusTiles = 2.5f
    ),
    LARGE_HOUSE(
        titleBn = "বড় পাকা বাড়ি",
        buildCost = 8500,
        category = StructureCategory.HOUSING,
        shortCode = "বড় বাড়ি",
        housingCapacity = 4,
        baseRadiusTiles = 3.0f
    ),

    // Businesses & Shops
    YASIN_CATTLE_SHED(
        titleBn = "গরুর গোয়াল",
        buildCost = 5000,
        category = StructureCategory.BUSINESS,
        shortCode = "গোয়াল",
        baseRadiusTiles = 4.0f,
        cityBonusPercent = 5
    ),
    TEA_STALL(
        titleBn = "চায়ের দোকান",
        buildCost = 3000,
        category = StructureCategory.BUSINESS,
        shortCode = "চায়ের দোকান",
        baseRadiusTiles = 3.5f,
        cityBonusPercent = 4
    ),
    HAAT_STALL(
        titleBn = "হাটের দোকান",
        buildCost = 4000,
        category = StructureCategory.BUSINESS,
        shortCode = "দোকান",
        baseRadiusTiles = 3.5f,
        cityBonusPercent = 3
    ),
    GROCERY_SHOP(
        titleBn = "মুদি দোকান",
        buildCost = 4200,
        category = StructureCategory.BUSINESS,
        shortCode = "মুদি",
        baseRadiusTiles = 3.5f,
        cityBonusPercent = 3
    ),
    DAIRY_BOOTH(
        titleBn = "দুধ-মিষ্টি স্টল",
        buildCost = 4500,
        category = StructureCategory.BUSINESS,
        shortCode = "মিষ্টি",
        baseRadiusTiles = 3.8f,
        cityBonusPercent = 4
    ),
    PHARMACY_SHOP(
        titleBn = "ফার্মেসি",
        buildCost = 5500,
        category = StructureCategory.BUSINESS,
        shortCode = "ফার্মেসি",
        baseRadiusTiles = 3.6f,
        cityBonusPercent = 3
    ),
    AGRO_GODOWN(
        titleBn = "ধানের আড়ত",
        buildCost = 6000,
        category = StructureCategory.BUSINESS,
        shortCode = "আড়ত",
        baseRadiusTiles = 4.2f,
        cityBonusPercent = 5
    ),

    // Parks & Nature
    PARK_FOUNTAIN(
        titleBn = "পার্ক ফোয়ারা",
        buildCost = 2200,
        category = StructureCategory.PARK,
        shortCode = "পার্ক",
        baseRadiusTiles = 4.0f,
        cityBonusPercent = 2
    ),
    BANYAN_TREE(
        titleBn = "বটগাছ",
        buildCost = 800,
        category = StructureCategory.PARK,
        shortCode = "বটগাছ",
        baseRadiusTiles = 2.5f
    ),
    BAMBOO_BENCH(
        titleBn = "বাঁশের বেঞ্চ",
        buildCost = 500,
        category = StructureCategory.PARK,
        shortCode = "বেঞ্চ",
        baseRadiusTiles = 2.0f
    ),

    // Infrastructure
    RICKSHAW_STAND(
        titleBn = "রিকশা স্ট্যান্ড",
        buildCost = 1500,
        category = StructureCategory.INFRA,
        shortCode = "স্ট্যান্ড",
        baseRadiusTiles = 4.0f,
        cityBonusPercent = 3
    ),
    LAMP_POST(
        titleBn = "সড়ক বাতি",
        buildCost = 700,
        category = StructureCategory.INFRA,
        shortCode = "বাতি",
        baseRadiusTiles = 3.2f
    );

    fun effectiveRadius(level: Int): Float = baseRadiusTiles + (level - 1) * 0.5f
}

data class MapStructure(
    val id: String,
    val type: StructureType,
    val gridX: Int,
    val gridY: Int,
    val level: Int = 1
) {
    fun radiusTiles(): Float = type.effectiveRadius(level)
}

enum class MapEditTool(val titleBn: String) {
    NONE("খেলা"),
    PLACE("স্থাপনা"),
    PAINT_TILE("রাস্তা/পানি"),
    MOVE("সরান"),
    REMOVE("তুলুন")
}

data class WorldMapState(
    val cols: Int = 16,
    val rows: Int = 12,
    val tiles: List<TileType>,
    val structures: List<MapStructure>
) {
    fun tileAt(x: Int, y: Int): TileType? {
        if (x !in 0 until cols || y !in 0 until rows) return null
        return tiles[y * cols + x]
    }

    fun structureAt(x: Int, y: Int): MapStructure? =
        structures.firstOrNull { it.gridX == x && it.gridY == y }

    fun isWalkable(x: Int, y: Int): Boolean {
        val tile = tileAt(x, y) ?: return false
        return tile.walkable
    }

    fun totalHousingCapacity(): Int =
        structures.sumOf { it.type.housingCapacity }.coerceAtLeast(4)

    fun civicBusinessBonusPercent(): Int =
        structures.sumOf { it.type.cityBonusPercent * it.level }.coerceAtMost(120)
}
