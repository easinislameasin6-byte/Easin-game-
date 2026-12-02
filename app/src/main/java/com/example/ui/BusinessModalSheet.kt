package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.banglaLocalization.BanglaStrings
import com.example.businessSystem.BusinessPortfolio
import com.example.businessSystem.BusinessType
import com.example.businessSystem.LivestockBreed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessModalSheet(
    portfolio: BusinessPortfolio,
    onBuyCattle: (LivestockBreed) -> Unit,
    onFeedAll: () -> Unit,
    onSellCattle: (String) -> Unit,
    onUnlockOrSelectBusiness: (BusinessType) -> Unit,
    onUpgradeBusiness: (BusinessType) -> Unit,
    onAdvanceDay: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) }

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
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = BanglaStrings.BUSINESS_PANEL_TITLE,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${portfolio.statusTitleBn()} • ${BanglaStrings.formatTaka(portfolio.cash)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "বন্ধ করুন")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Market Event Card
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = portfolio.marketEvent.titleBn,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Text(
                            text = portfolio.marketEvent.descriptionBn,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = onAdvanceDay,
                        modifier = Modifier.testTag("modal_next_day_button")
                    ) {
                        Text(BanglaStrings.NEXT_DAY_BTN)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("গরুর খামার") },
                    icon = { Icon(Icons.Default.Pets, contentDescription = null) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("সব ব্যবসা ও খাতা") },
                    icon = { Icon(Icons.Default.Storefront, contentDescription = null) }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (selectedTab == 0) {
                CattleFarmTab(
                    portfolio = portfolio,
                    onBuyCattle = onBuyCattle,
                    onFeedAll = onFeedAll,
                    onSellCattle = onSellCattle
                )
            } else {
                AllBusinessesTab(
                    portfolio = portfolio,
                    onUnlockOrSelectBusiness = onUnlockOrSelectBusiness,
                    onUpgradeBusiness = onUpgradeBusiness
                )
            }
        }
    }
}

@Composable
private fun CattleFarmTab(
    portfolio: BusinessPortfolio,
    onBuyCattle: (LivestockBreed) -> Unit,
    onFeedAll: () -> Unit,
    onSellCattle: (String) -> Unit
) {
    val farmUnit = portfolio.getBusiness(BusinessType.CATTLE_FARM)
    val capacity = portfolio.cattleCapacity()

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .height(400.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${BanglaStrings.MY_LIVESTOCK_TITLE} (${BanglaStrings.toBanglaDigits(portfolio.livestock.size)}/${BanglaStrings.toBanglaDigits(capacity)})",
                    style = MaterialTheme.typography.titleMedium
                )
                FilledTonalButton(
                    onClick = onFeedAll,
                    modifier = Modifier.testTag("feed_all_button")
                ) {
                    Icon(Icons.Default.Restaurant, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(BanglaStrings.FEED_ALL_BTN)
                }
            }
        }

        if (portfolio.livestock.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "গোয়ালঘর এখন খালি! নিচের তালিকা থেকে নতুন গরু বা ছাগল কিনুন।",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(portfolio.livestock, key = { it.id }) { lot ->
                val value = lot.estimatedValue(portfolio.marketEvent.cattleDemandMultiplier, farmUnit.level)
                val profit = value - lot.breed.buyPrice
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = lot.breed.nameBn,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "দিন: ${BanglaStrings.toBanglaDigits(lot.daysOwned)} • স্বাস্থ্য: ${BanglaStrings.toBanglaDigits(lot.health)}% • ${if (lot.fedToday) "খাওয়া হয়েছে" else "ক্ষুধার্ত"}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { (lot.health / 115f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(0.85f)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${BanglaStrings.EST_VALUE}: ${BanglaStrings.formatTaka(value)} (${BanglaStrings.PROFIT_LABEL}: ${BanglaStrings.formatTaka(profit)})",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (profit >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { onSellCattle(lot.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            modifier = Modifier.testTag("sell_cattle_${lot.id}")
                        ) {
                            Icon(Icons.Default.Sell, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(BanglaStrings.SELL_BTN)
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = BanglaStrings.BUY_CATTLE_TITLE,
                style = MaterialTheme.typography.titleMedium
            )
        }

        items(LivestockBreed.entries) { breed ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${breed.nameBn} (${breed.tagBn})",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "দাম: ${BanglaStrings.formatTaka(breed.buyPrice)} • সম্ভাব্য বিক্রয়: ${BanglaStrings.formatTaka(breed.baseSellPrice)} • ${BanglaStrings.DAILY_UPKEEP}: ${BanglaStrings.formatTaka(breed.dailyUpkeep)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onBuyCattle(breed) },
                        modifier = Modifier.testTag("buy_${breed.name.lowercase()}")
                    ) {
                        Text(BanglaStrings.BUY_BTN)
                    }
                }
            }
        }
    }
}

@Composable
private fun AllBusinessesTab(
    portfolio: BusinessPortfolio,
    onUnlockOrSelectBusiness: (BusinessType) -> Unit,
    onUpgradeBusiness: (BusinessType) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .height(400.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        items(portfolio.businesses) { unit ->
            val isActive = portfolio.activeBusiness == unit.type
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isActive) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = unit.type.titleBn,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = unit.type.subtitleBn,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        if (unit.unlocked) {
                            AssistChip(
                                onClick = { onUnlockOrSelectBusiness(unit.type) },
                                label = {
                                    Text(
                                        if (isActive) "${BanglaStrings.ACTIVE_BUSINESS_TAG} • ধাপ ${BanglaStrings.toBanglaDigits(unit.level)}"
                                        else "ধাপ ${BanglaStrings.toBanglaDigits(unit.level)}"
                                    )
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (unit.unlocked) {
                        Text(
                            text = "দৈনিক আয়: ${BanglaStrings.formatTaka(unit.dailyIncome(portfolio.marketEvent))} • খরচ: ${BanglaStrings.formatTaka(unit.dailyUpkeep())}",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!isActive) {
                                OutlinedButton(onClick = { onUnlockOrSelectBusiness(unit.type) }) {
                                    Text("প্রধান ব্যবসা করুন")
                                }
                            }
                            if (unit.level < 5) {
                                Button(
                                    onClick = { onUpgradeBusiness(unit.type) },
                                    modifier = Modifier.testTag("upgrade_${unit.type.name.lowercase()}")
                                ) {
                                    Icon(Icons.Default.TrendingUp, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("${BanglaStrings.UPGRADE_BUSINESS} (${BanglaStrings.formatTaka(unit.upgradeCost())})")
                                }
                            } else {
                                Text("সর্বোচ্চ ধাপে উন্নীত!", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    } else {
                        Button(
                            onClick = { onUnlockOrSelectBusiness(unit.type) },
                            modifier = Modifier.testTag("unlock_${unit.type.name.lowercase()}")
                        ) {
                            Icon(Icons.Default.AddCircle, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("${BanglaStrings.UNLOCK_BUSINESS} (${BanglaStrings.formatTaka(unit.type.unlockCost)})")
                        }
                    }
                }
            }
        }

        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Text("সাম্প্রতিক লেনদেনের খাতা", style = MaterialTheme.typography.titleMedium)
        }

        items(portfolio.recentLogs) { entry ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "দিন ${BanglaStrings.toBanglaDigits(entry.day)}: ${entry.messageBn}",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = (if (entry.deltaCash >= 0) "+" else "") + BanglaStrings.formatTaka(entry.deltaCash),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (entry.deltaCash >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}
