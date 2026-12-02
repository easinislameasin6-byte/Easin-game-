package com.example

import android.app.Activity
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.banglaLocalization.BanglaStrings
import com.example.cloud.AuthViewModel
import com.example.ui.AuthScreen
import com.example.ui.BuildingInspectorSheet
import com.example.ui.BusinessModalSheet
import com.example.ui.MapEditToolbar
import com.example.ui.TownMapCanvas
import com.example.ui.theme.YasinsHaatTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            YasinsHaatTheme {
                val authViewModel: AuthViewModel = viewModel()
                val authState by authViewModel.uiState.collectAsStateWithLifecycle()
                val activity = LocalContext.current as? Activity

                LaunchedEffect(activity) {
                    if (activity != null) {
                        authViewModel.tryAutoSignIn(activity)
                    }
                }

                val currentUser = authState.user
                if (currentUser == null) {
                    AuthScreen(
                        isLoading = authState.isLoading,
                        errorMessageBn = authState.errorMessageBn,
                        onGoogleSignInClick = {
                            if (activity != null) {
                                authViewModel.signInWithGoogle(activity)
                            }
                        }
                    )
                } else {
                    key(currentUser.uid) {
                        val gameViewModel: GameViewModel = viewModel(
                            key = currentUser.uid,
                            factory = GameViewModel.factory(application, currentUser.uid)
                        )
                        val uiState by gameViewModel.uiState.collectAsStateWithLifecycle()
                        YasinsHaatScreen(
                            uiState = uiState,
                            userDisplayName = currentUser.displayName ?: currentUser.email ?: "গুগল অ্যাকাউন্ট",
                            userEmail = currentUser.email ?: "",
                            onSignOut = { authViewModel.signOut() },
                            viewModel = gameViewModel
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun YasinsHaatScreen(
    uiState: GameUiState,
    userDisplayName: String,
    userEmail: String,
    onSignOut: () -> Unit,
    viewModel: GameViewModel
) {
    var showAccountDialog by remember { mutableStateOf(false) }
    val inspectedStructure = uiState.selectedStructure()

    if (uiState.isEditMode) {
        BackHandler { viewModel.toggleEditMode(false) }
    } else if (uiState.showBusinessSheet) {
        BackHandler { viewModel.setBusinessSheetVisible(false) }
    } else if (inspectedStructure != null) {
        BackHandler { viewModel.dismissBuildingInspector() }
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
                    Text("ইয়াসিনের এইচডি থ্রিডি শহর প্রস্তুত হচ্ছে...", style = MaterialTheme.typography.titleMedium)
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
            // Premium Top HUD Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                                    MaterialTheme.colorScheme.surface,
                                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.22f)
                                )
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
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
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .border(2.2.dp, MaterialTheme.colorScheme.tertiary, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "${BanglaStrings.APP_TITLE} • ${uiState.portfolio.statusTitleBn()}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${uiState.timePeriodBn()} ${BanglaStrings.toBanglaDigits(uiState.hourOfDay.toInt())}:০০ • ${uiState.portfolio.marketEvent.titleBn}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                                shape = CircleShape
                            ) {
                                IconButton(
                                    onClick = { showAccountDialog = true },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag("account_menu_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AccountCircle,
                                        contentDescription = "গুগল অ্যাকাউন্ট",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
                                shape = CircleShape
                            ) {
                                IconButton(
                                    onClick = { viewModel.resetWorld() },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag("reset_world_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = BanglaStrings.RESET_WORLD,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PremiumStatBadge(
                            label = BanglaStrings.CAPITAL_LABEL,
                            value = BanglaStrings.formatTaka(uiState.portfolio.cash),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        PremiumStatBadge(
                            label = BanglaStrings.POPULATION_LABEL,
                            value = "${BanglaStrings.toBanglaDigits(uiState.npcs.size)}/${BanglaStrings.toBanglaDigits(uiState.mapState.totalHousingCapacity())}",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        PremiumStatBadge(
                            label = "ব্যবসা বোনাস",
                            value = "+${BanglaStrings.toBanglaDigits(uiState.totalBusinessBonusPercent())}%",
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        PremiumStatBadge(
                            label = BanglaStrings.DAY_LABEL,
                            value = BanglaStrings.toBanglaDigits(uiState.portfolio.day),
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        PremiumStatBadge(
                            label = "গরু-ছাগল",
                            value = BanglaStrings.toBanglaDigits(uiState.portfolio.livestock.size),
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FilterChip(
                            selected = uiState.autoVillageGrowth,
                            onClick = { viewModel.toggleAutoVillageGrowth() },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            ),
                            label = {
                                Text(
                                    if (uiState.autoVillageGrowth) "স্বয়ংক্রিয় শহর: চালু" else "স্বয়ংক্রিয় শহর: বন্ধ",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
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

            // Main Interactive HD 3D Town Canvas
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
                        .padding(top = 10.dp, start = 12.dp, end = 100.dp)
                ) {
                    Card(
                        onClick = { viewModel.dismissBanner() },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                        modifier = Modifier.border(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                            RoundedCornerShape(16.dp)
                        )
                    ) {
                        Text(
                            text = uiState.statusBannerBn.orEmpty(),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    }
                }

                // Subtle clean hint pill at bottom-left (no cluttered NPC chat strip!)
                if (!uiState.isEditMode && inspectedStructure == null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(20.dp),
                        tonalElevation = 4.dp,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 12.dp, bottom = 10.dp)
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.30f),
                                RoundedCornerShape(20.dp)
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = BanglaStrings.TAP_BUILDING_HINT,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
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
                // Premium Floating Bottom Action Bar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp,
                    shadowElevation = 10.dp,
                    shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { viewModel.setBusinessSheetVisible(true) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("open_business_button")
                        ) {
                            Icon(Icons.Default.Storefront, contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(BanglaStrings.BUSINESS_BTN, fontWeight = FontWeight.Bold)
                        }

                        FilledTonalButton(
                            onClick = { viewModel.toggleEditMode(true) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("open_map_edit_button")
                        ) {
                            Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(BanglaStrings.MAP_EDIT_BTN, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { viewModel.advanceDay() },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("next_day_button")
                        ) {
                            Icon(Icons.Default.WbSunny, contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(BanglaStrings.NEXT_DAY_BTN, fontWeight = FontWeight.Bold)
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

        if (inspectedStructure != null) {
            BuildingInspectorSheet(
                structure = inspectedStructure,
                mapState = uiState.mapState,
                npcs = uiState.npcs,
                portfolio = uiState.portfolio,
                dailyStats = uiState.buildingStats[inspectedStructure.id] ?: BuildingDailyStats(),
                totalBusinessBonusPercent = uiState.totalBusinessBonusPercent(),
                onUpgradeStructure = { viewModel.upgradeStructure(it) },
                onOpenBusiness = { viewModel.openBusinessFromInspector() },
                onDismiss = { viewModel.dismissBuildingInspector() }
            )
        }

        if (showAccountDialog) {
            AlertDialog(
                onDismissRequest = { showAccountDialog = false },
                icon = {
                    Icon(
                        imageVector = Icons.Default.CloudDone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                title = {
                    Text(
                        text = "লগইন অ্যাকাউন্ট",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = userDisplayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (userEmail.isNotBlank()) {
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = uiState.cloudSyncErrorBn ?: "আপনার শহর ও ব্যবসার ডেটা এই গুগল অ্যাকাউন্টে নিরাপদে সংরক্ষিত আছে।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    OutlinedButton(
                        onClick = {
                            showAccountDialog = false
                            onSignOut()
                        },
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("অ্যাকাউন্ট পরিবর্তন / লগআউট")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAccountDialog = false }) {
                        Text("বন্ধ করুন")
                    }
                }
            )
        }
    }
}

@Composable
private fun PremiumStatBadge(
    label: String,
    value: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 2.dp,
        modifier = Modifier.border(
            width = 1.dp,
            color = contentColor.copy(alpha = 0.14f),
            shape = RoundedCornerShape(14.dp)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$label: ",
                style = MaterialTheme.typography.labelMedium,
                color = contentColor.copy(alpha = 0.85f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
        }
    }
}
