package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.banglaLocalization.BanglaStrings
import com.example.ui.BusinessModalSheet
import com.example.ui.MapEditToolbar
import com.example.ui.NpcChatSheet
import com.example.ui.TownMapCanvas
import com.example.ui.theme.YasinsHaatTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            YasinsHaatTheme {
                val viewModel: GameViewModel = viewModel()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                YasinsHaatScreen(
                    uiState = uiState,
                    isCloudAiEnabled = viewModel.isCloudAiEnabled,
                    viewModel = viewModel
                )
            }
        }
    }
}

@Composable
fun YasinsHaatScreen(
    uiState: GameUiState,
    isCloudAiEnabled: Boolean,
    viewModel: GameViewModel
) {
    if (uiState.isEditMode) {
        BackHandler { viewModel.toggleEditMode(false) }
    } else if (uiState.showBusinessSheet) {
        BackHandler { viewModel.setBusinessSheetVisible(false) }
    } else if (uiState.selectedNpc != null) {
        BackHandler { viewModel.closeNpcChat() }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background
    ) { _ ->
        if (!uiState.isLoaded) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("ইয়াসিনের ৩ডি গ্রাম-হাট প্রস্তুত হচ্ছে...", style = MaterialTheme.typography.titleMedium)
                }
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Compact HUD with Yasin's Lifelike Portrait, Population, Time & Market
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_yasin_human_1796248316770),
                                contentDescription = BanglaStrings.YASIN_NAME,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "${BanglaStrings.APP_TITLE} • ${uiState.portfolio.statusTitleBn()}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${uiState.timePeriodBn()} ${BanglaStrings.toBanglaDigits(uiState.hourOfDay.toInt())}:০০ • ${uiState.portfolio.marketEvent.titleBn}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        IconButton(
                            onClick = { viewModel.resetWorld() },
                            modifier = Modifier.testTag("reset_world_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = BanglaStrings.RESET_WORLD
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HudStatPill(
                            label = BanglaStrings.CAPITAL_LABEL,
                            value = BanglaStrings.formatTaka(uiState.portfolio.cash),
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                        HudStatPill(
                            label = BanglaStrings.POPULATION_LABEL,
                            value = "${BanglaStrings.toBanglaDigits(uiState.npcs.size)}/${BanglaStrings.toBanglaDigits(uiState.mapState.totalHousingCapacity())}",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        )
                        HudStatPill(
                            label = BanglaStrings.DAY_LABEL,
                            value = BanglaStrings.toBanglaDigits(uiState.portfolio.day),
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer
                        )
                        HudStatPill(
                            label = "গরু-ছাগল",
                            value = BanglaStrings.toBanglaDigits(uiState.portfolio.livestock.size),
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        FilterChip(
                            selected = uiState.autoVillageGrowth,
                            onClick = { viewModel.toggleAutoVillageGrowth() },
                            label = {
                                Text(
                                    if (uiState.autoVillageGrowth) BanglaStrings.AUTO_LIFE_ON else BanglaStrings.AUTO_LIFE_OFF,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("toggle_auto_growth")
                        )
                    }
                }
            }

            // Main Interactive 3D Town Canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                TownMapCanvas(
                    uiState = uiState,
                    onWorldTap = { wx, wy -> viewModel.onWorldTapped(wx, wy) },
                    onOrbitCamera = { dy, dp -> viewModel.orbitCamera(dy, dp) },
                    onZoomCamera = { z -> viewModel.zoomCamera(z) },
                    onPanCamera = { dx, dy -> viewModel.panCamera(dx, dy) },
                    onResetCamera = { viewModel.resetCamera() },
                    modifier = Modifier.fillMaxSize()
                )

                androidx.compose.animation.AnimatedVisibility(
                    visible = uiState.statusBannerBn != null,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp, start = 12.dp, end = 96.dp)
                ) {
                    Card(
                        onClick = { viewModel.dismissBanner() },
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                    ) {
                        Text(
                            text = uiState.statusBannerBn.orEmpty(),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }

                // Quick NPC Portrait Chips
                if (!uiState.isEditMode) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.npcs.forEach { npc ->
                            AssistChip(
                                onClick = { viewModel.openNpcChat(npc) },
                                label = {
                                    Text(
                                        text = "${npc.nameBn} • ${npc.activity.statusBn}",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                leadingIcon = {
                                    Image(
                                        painter = painterResource(id = npc.portraitRes),
                                        contentDescription = npc.nameBn,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                    )
                                },
                                modifier = Modifier
                                    .background(
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .testTag("npc_chip_${npc.id}")
                            )
                        }
                    }
                }
            }

            if (uiState.isEditMode) {
                MapEditToolbar(
                    activeTool = uiState.activeEditTool,
                    selectedStructure = uiState.selectedBuildType,
                    selectedPaintTile = uiState.selectedPaintTile,
                    mapCols = uiState.mapState.cols,
                    mapRows = uiState.mapState.rows,
                    onSelectTool = { viewModel.selectEditTool(it) },
                    onSelectStructure = { viewModel.selectBuildStructure(it) },
                    onSelectPaintTile = { viewModel.selectPaintTile(it) },
                    onExpandMap = { viewModel.expandMap() },
                    onFinishEdit = { viewModel.toggleEditMode(false) },
                    modifier = Modifier.padding(8.dp)
                )
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { viewModel.setBusinessSheetVisible(true) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("open_business_button")
                        ) {
                            Icon(Icons.Default.Storefront, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(BanglaStrings.BUSINESS_BTN)
                        }

                        FilledTonalButton(
                            onClick = { viewModel.toggleEditMode(true) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("open_map_edit_button")
                        ) {
                            Icon(Icons.Default.Build, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(BanglaStrings.MAP_EDIT_BTN)
                        }

                        Button(
                            onClick = { viewModel.advanceDay() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("next_day_button")
                        ) {
                            Icon(Icons.Default.WbSunny, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(BanglaStrings.NEXT_DAY_BTN)
                        }
                    }
                }
            }
        }

        if (uiState.showBusinessSheet) {
            BusinessModalSheet(
                portfolio = uiState.portfolio,
                onBuyCattle = { viewModel.buyCattle(it) },
                onFeedAll = { viewModel.feedAllLivestock() },
                onSellCattle = { viewModel.sellCattle(it) },
                onUnlockOrSelectBusiness = { viewModel.unlockOrSelectBusiness(it) },
                onUpgradeBusiness = { viewModel.upgradeBusiness(it) },
                onAdvanceDay = { viewModel.advanceDay() },
                onDismiss = { viewModel.setBusinessSheetVisible(false) }
            )
        }

        val selectedNpc = uiState.selectedNpc
        if (selectedNpc != null) {
            NpcChatSheet(
                npc = selectedNpc,
                messages = uiState.npcChatMessages,
                isCloudAiEnabled = isCloudAiEnabled,
                isAiReplying = uiState.isAiReplying,
                onSendMessage = { viewModel.sendNpcMessage(it) },
                onDismiss = { viewModel.closeNpcChat() }
            )
        }
    }
}

@Composable
private fun HudStatPill(
    label: String,
    value: String,
    containerColor: androidx.compose.ui.graphics.Color
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$label: ",
                style = MaterialTheme.typography.labelMedium
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
