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
    val housingCapacity: Int = 0
) {
    SMALL_HOUSE("ছোট বসতবাড়ি", 3500, StructureCategory.HOUSING, "ছোট ঘর", housingCapacity = 2),
    LARGE_HOUSE("বড় পাকা বাড়ি", 8500, StructureCategory.HOUSING, "বড় বাড়ি", housingCapacity = 4),
    YASIN_CATTLE_SHED("গরুর গোয়াল", 5000, StructureCategory.BUSINESS, "গোয়াল"),
    HAAT_STALL("হাটের দোকান", 4000, StructureCategory.BUSINESS, "দোকান"),
    TEA_STALL("চায়ের টং", 3000, StructureCategory.BUSINESS, "চা"),
    GROCERY_SHOP("মুদি দোকান", 4200, StructureCategory.BUSINESS, "মুদি"),
    DAIRY_BOOTH("দুধ-মিষ্টি স্টল", 4500, StructureCategory.BUSINESS, "মিষ্টি"),
    PHARMACY_SHOP("ফার্মেসি", 5500, StructureCategory.BUSINESS, "ফার্মেসি"),
    AGRO_GODOWN("ধানের আড়ত", 6000, StructureCategory.BUSINESS, "আড়ত"),
    PARK_FOUNTAIN("পার্ক ফোয়ারা", 2200, StructureCategory.PARK, "পার্ক"),
    BANYAN_TREE("বটগাছ", 800, StructureCategory.PARK, "বটগাছ"),
    BAMBOO_BENCH("বাঁশের বেঞ্চ", 500, StructureCategory.PARK, "বেঞ্চ"),
    RICKSHAW_STAND("রিকশা স্ট্যান্ড", 1500, StructureCategory.INFRA, "স্ট্যান্ড"),
    LAMP_POST("সড়ক বাতি", 700, StructureCategory.INFRA, "বাতি")
}

data class MapStructure(
    val id: String,
    val type: StructureType,
    val gridX: Int,
    val gridY: Int,
    val level: Int = 1
)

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
}
