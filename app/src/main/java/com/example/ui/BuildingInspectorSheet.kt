package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildingDailyStats
import com.example.banglaLocalization.BanglaStrings
import com.example.businessSystem.BusinessPortfolio
import com.example.mapEditor.MapStructure
import com.example.mapEditor.StructureType
import com.example.mapEditor.WorldMapState
import com.example.npcAI.NpcAiEngine
import com.example.npcAI.NpcCharacter
import com.example.npcAI.NpcRole
import kotlin.math.hypot
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuildingInspectorSheet(
    structure: MapStructure,
    mapState: WorldMapState,
    npcs: List<NpcCharacter>,
    portfolio: BusinessPortfolio,
    dailyStats: BuildingDailyStats,
    totalBusinessBonusPercent: Int,
    onUpgradeStructure: (String) -> Unit,
    onOpenBusiness: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val radius = structure.radiusTiles()
    val assignedCitizens = NpcAiEngine.citizensForStructure(structure, npcs)

    val nearbyStructures = mapState.structures.count { other ->
        other.id != structure.id &&
            hypot((other.gridX - structure.gridX).toFloat(), (other.gridY - structure.gridY).toFloat()) <= radius
    }
    val nearbyCitizens = npcs.count { npc ->
        hypot(npc.x - (structure.gridX + 0.5f), npc.y - (structure.gridY + 0.5f)) <= radius
    }

    val radiusFormatted = formatBanglaDecimal(radius)
    val isBusinessBuilding = structure.type == StructureType.YASIN_CATTLE_SHED ||
        structure.type == StructureType.TEA_STALL ||
        structure.type == StructureType.HAAT_STALL ||
        structure.type == StructureType.GROCERY_SHOP ||
        structure.type == StructureType.DAIRY_BOOTH ||
        structure.type == StructureType.PHARMACY_SHOP ||
        structure.type == StructureType.AGRO_GODOWN

    val upgradeCost = (structure.type.buildCost * 0.7f * structure.level).toInt().coerceAtLeast(1000)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            // Header with Building Icon, Name, Level & Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = structureIcon(structure.type),
                                contentDescription = structure.type.titleBn,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = structure.type.titleBn,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "ধাপ ${BanglaStrings.toBanglaDigits(structure.level)} • ${structure.type.category.titleBn}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_inspector_button")) {
                    Icon(Icons.Default.Close, contentDescription = "বন্ধ করুন")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Radius & Coverage Strip
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Default.Radar,
                            contentDescription = "রেডিয়াস",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "সেবা ও প্রভাব রেডিয়াস: $radiusFormatted টাইল",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "রেডিয়াসের ভেতরে ${BanglaStrings.toBanglaDigits(nearbyStructures)}টি স্থাপনা ও ${BanglaStrings.toBanglaDigits(nearbyCitizens)} জন নাগরিক",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Structure-specific Business / Civic Summary Cards
            when (structure.type) {
                StructureType.TEA_STALL -> {
                    val teaSellers = assignedCitizens.filter { it.role == NpcRole.TEA_SELLER }
                    val sellerNames = if (teaSellers.isNotEmpty()) teaSellers.joinToString(", ") { it.nameBn } else "ইয়াসিনের কর্মী"
                    InspectorHighlightCard(
                        title = "চায়ের দোকানের আজকের হিসাব",
                        rows = listOf(
                            "দোকানে কাজ করছে" to "$sellerNames (${BanglaStrings.toBanglaDigits(teaSellers.size.coerceAtLeast(1))} জন)",
                            "আজকে চা খেয়েছে / বিক্রি" to "${BanglaStrings.toBanglaDigits(dailyStats.customersOrCupsToday)} কাপ চা",
                            "আজকের চায়ের ইনকাম" to BanglaStrings.formatTaka(dailyStats.incomeToday),
                            "দোকানের রেডিয়াস" to "$radiusFormatted টাইল",
                            "জনসংখ্যা বৃদ্ধি বোনাস" to "+${BanglaStrings.toBanglaDigits(totalBusinessBonusPercent)}% শহরের ব্যবসা আয়"
                        )
                    )
                }
                StructureType.YASIN_CATTLE_SHED -> {
                    val workersCount = assignedCitizens.size
                    InspectorHighlightCard(
                        title = "গোয়ালঘর ও খামারের তথ্য",
                        rows = listOf(
                            "কাজ করছে (কর্মী)" to "${BanglaStrings.toBanglaDigits(workersCount)} জন কর্মী",
                            "গোয়ালে গরু-ছাগল" to "${BanglaStrings.toBanglaDigits(portfolio.livestock.size)} / ${BanglaStrings.toBanglaDigits(portfolio.cattleCapacity())}টি",
                            "আজকের খামার ইনকাম" to BanglaStrings.formatTaka(dailyStats.incomeToday),
                            "খামারের রেডিয়াস" to "$radiusFormatted টাইল",
                            "শহর বৃদ্ধির প্রভাব" to "মানুষ বাড়ায় ব্যবসায় +${BanglaStrings.toBanglaDigits(totalBusinessBonusPercent)}% আয় বৃদ্ধি"
                        )
                    )
                }
                StructureType.SCHOOL -> {
                    val teachers = assignedCitizens.filter { it.role == NpcRole.TEACHER }
                    val students = assignedCitizens.filter { it.role == NpcRole.STUDENT }
                    InspectorHighlightCard(
                        title = "স্কুল ও শিক্ষার তথ্য",
                        rows = listOf(
                            "কর্মরত টিচার (শিক্ষক)" to "${BanglaStrings.toBanglaDigits(teachers.size)} জন",
                            "পড়াশোনা করছে (শিক্ষার্থী)" to "${BanglaStrings.toBanglaDigits(students.size)} জন",
                            "স্কুল রেডিয়াস" to "$radiusFormatted টাইল",
                            "শহরের ব্যবসা ও দক্ষতা বোনাস" to "+${BanglaStrings.toBanglaDigits(structure.type.cityBonusPercent * structure.level)}%"
                        )
                    )
                }
                StructureType.OFFICE, StructureType.COURT, StructureType.POLICE_STATION, StructureType.HOSPITAL -> {
                    InspectorHighlightCard(
                        title = "সরকারি ও নাগরিক সেবার তথ্য",
                        rows = listOf(
                            "কর্মরত কর্মকর্তা/কর্মী" to "${BanglaStrings.toBanglaDigits(assignedCitizens.size)} জন",
                            "সেবা রেডিয়াস" to "$radiusFormatted টাইল",
                            "শহরের ব্যবসায়িক অবদান" to "+${BanglaStrings.toBanglaDigits(structure.type.cityBonusPercent * structure.level)}% আয় ও সুনাম"
                        )
                    )
                }
                StructureType.SMALL_HOUSE, StructureType.LARGE_HOUSE -> {
                    InspectorHighlightCard(
                        title = "আবাসন ও পরিবারের তথ্য",
                        rows = listOf(
                            "বাসিন্দা সংখ্যা" to "${BanglaStrings.toBanglaDigits(assignedCitizens.size)} জন",
                            "আবাসন ক্ষমতা" to "${BanglaStrings.toBanglaDigits(structure.type.housingCapacity)} জন",
                            "পারিপার্শ্বিক রেডিয়াস" to "$radiusFormatted টাইল"
                        )
                    )
                }
                else -> {
                    if (isBusinessBuilding) {
                        InspectorHighlightCard(
                            title = "দোকান ও ব্যবসায়িক হিসাব",
                            rows = listOf(
                                "কর্মরত লোক" to "${BanglaStrings.toBanglaDigits(assignedCitizens.size.coerceAtLeast(1))} জন",
                                "আজকের ক্রেতা" to "${BanglaStrings.toBanglaDigits(dailyStats.customersOrCupsToday)} জন",
                                "আজকের ইনকাম" to BanglaStrings.formatTaka(dailyStats.incomeToday),
                                "রেডিয়াস" to "$radiusFormatted টাইল"
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Assigned Workers / Teachers / Students / Residents List
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Groups,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when (structure.type) {
                            StructureType.SCHOOL -> "টিচার ও শিক্ষার্থী (${BanglaStrings.toBanglaDigits(assignedCitizens.size)} জন)"
                            StructureType.SMALL_HOUSE, StructureType.LARGE_HOUSE -> "এখানে বসবাসকারী (${BanglaStrings.toBanglaDigits(assignedCitizens.size)} জন)"
                            else -> "কর্মরত লোক ও পদবী (${BanglaStrings.toBanglaDigits(assignedCitizens.size)} জন)"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (assignedCitizens.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "শহরে নতুন মানুষ বাড়লে এখানে স্বয়ংক্রিয়ভাবে কর্মী/বাসিন্দা নিযুক্ত হবে।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 190.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(assignedCitizens, key = { it.id }) { person ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    painter = painterResource(id = person.portraitRes),
                                    contentDescription = person.nameBn,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${person.nameBn} • ${person.role.designationBn}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = person.activity.statusBn,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Action Buttons (Upgrade Structure / Open Business Panel)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (structure.level < 3) {
                    FilledTonalButton(
                        onClick = { onUpgradeStructure(structure.id) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("inspector_upgrade_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("আপগ্রেড (${BanglaStrings.formatTaka(upgradeCost)})")
                    }
                }
                if (isBusinessBuilding) {
                    Button(
                        onClick = onOpenBusiness,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("inspector_open_business_button")
                    ) {
                        Icon(Icons.Default.Storefront, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ব্যবসা পরিচালনা")
                    }
                }
            }
        }
    }
}

@Composable
private fun InspectorHighlightCard(
    title: String,
    rows: List<Pair<String, String>>
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(6.dp))
            rows.forEach { (label, value) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = value,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

private fun structureIcon(type: StructureType) = when (type) {
    StructureType.SCHOOL -> Icons.Default.School
    StructureType.OFFICE -> Icons.Default.Apartment
    StructureType.COURT -> Icons.Default.AccountBalance
    StructureType.POLICE_STATION -> Icons.Default.LocalPolice
    StructureType.HOSPITAL -> Icons.Default.LocalHospital
    StructureType.YASIN_CATTLE_SHED -> Icons.Default.Pets
    StructureType.TEA_STALL -> Icons.Default.LocalCafe
    StructureType.SMALL_HOUSE, StructureType.LARGE_HOUSE -> Icons.Default.Home
    else -> Icons.Default.Storefront
}

private fun formatBanglaDecimal(value: Float): String {
    val tenths = (value * 10f).roundToInt()
    val whole = tenths / 10
    val frac = tenths % 10
    return if (frac == 0) {
        BanglaStrings.toBanglaDigits(whole)
    } else {
        "${BanglaStrings.toBanglaDigits(whole)}.${BanglaStrings.toBanglaDigits(frac)}"
    }
}
