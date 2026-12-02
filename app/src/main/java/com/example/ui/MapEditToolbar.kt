package com.example.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.banglaLocalization.BanglaStrings
import com.example.mapEditor.MapEditTool
import com.example.mapEditor.MapEditorEngine
import com.example.mapEditor.StructureCategory
import com.example.mapEditor.StructureType
import com.example.mapEditor.TileType

@Composable
fun MapEditToolbar(
    activeTool: MapEditTool,
    selectedStructure: StructureType,
    selectedPaintTile: TileType,
    mapCols: Int,
    mapRows: Int,
    onSelectTool: (MapEditTool) -> Unit,
    onSelectStructure: (StructureType) -> Unit,
    onSelectPaintTile: (TileType) -> Unit,
    onExpandMap: () -> Unit,
    onFinishEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf<StructureCategory?>(null) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = activeTool == MapEditTool.PLACE,
                        onClick = { onSelectTool(MapEditTool.PLACE) },
                        label = { Text(BanglaStrings.TOOL_PLACE) },
                        leadingIcon = { Icon(Icons.Default.AddLocationAlt, contentDescription = null) },
                        modifier = Modifier.testTag("edit_tool_place")
                    )
                    FilterChip(
                        selected = activeTool == MapEditTool.PAINT_TILE,
                        onClick = { onSelectTool(MapEditTool.PAINT_TILE) },
                        label = { Text(BanglaStrings.TOOL_PAINT) },
                        leadingIcon = { Icon(Icons.Default.Landscape, contentDescription = null) },
                        modifier = Modifier.testTag("edit_tool_paint")
                    )
                    FilterChip(
                        selected = activeTool == MapEditTool.MOVE,
                        onClick = { onSelectTool(MapEditTool.MOVE) },
                        label = { Text(BanglaStrings.TOOL_MOVE) },
                        leadingIcon = { Icon(Icons.Default.OpenWith, contentDescription = null) },
                        modifier = Modifier.testTag("edit_tool_move")
                    )
                    FilterChip(
                        selected = activeTool == MapEditTool.REMOVE,
                        onClick = { onSelectTool(MapEditTool.REMOVE) },
                        label = { Text(BanglaStrings.TOOL_REMOVE) },
                        leadingIcon = { Icon(Icons.Default.DeleteOutline, contentDescription = null) },
                        modifier = Modifier.testTag("edit_tool_remove")
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Button(
                    onClick = onFinishEdit,
                    modifier = Modifier.testTag("edit_mode_done")
                ) {
                    Icon(Icons.Default.Check, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(BanglaStrings.MAP_EDIT_DONE)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Map Expand Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ম্যাপ: ${BanglaStrings.toBanglaDigits(mapCols)}×${BanglaStrings.toBanglaDigits(mapRows)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                FilledTonalButton(
                    onClick = onExpandMap,
                    modifier = Modifier.testTag("expand_map_button")
                ) {
                    Icon(Icons.Default.AspectRatio, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("${BanglaStrings.EXPAND_MAP_BTN} (${BanglaStrings.formatTaka(MapEditorEngine.EXPAND_COST)})")
                }
            }

            if (activeTool == MapEditTool.PLACE) {
                Spacer(modifier = Modifier.height(6.dp))
                // Category filter chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("সব") }
                    )
                    StructureCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.titleBn) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val items = StructureType.entries.filter { selectedCategory == null || it.category == selectedCategory }
                    items.forEach { item ->
                        val housingNote = if (item.housingCapacity > 0) " • +${BanglaStrings.toBanglaDigits(item.housingCapacity)} জন" else ""
                        val bonusNote = if (item.cityBonusPercent > 0) " • +${BanglaStrings.toBanglaDigits(item.cityBonusPercent)}% আয়" else ""
                        FilterChip(
                            selected = selectedStructure == item,
                            onClick = { onSelectStructure(item) },
                            label = {
                                Text("${item.titleBn} (${BanglaStrings.formatTaka(item.buildCost)}$housingNote$bonusNote)")
                            },
                            modifier = Modifier.testTag("build_${item.name.lowercase()}")
                        )
                    }
                }
            } else if (activeTool == MapEditTool.PAINT_TILE) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TileType.entries.forEach { tile ->
                        FilterChip(
                            selected = selectedPaintTile == tile,
                            onClick = { onSelectPaintTile(tile) },
                            label = {
                                Text("${tile.labelBn} (${BanglaStrings.formatTaka(tile.paintCost)})")
                            },
                            modifier = Modifier.testTag("paint_${tile.name.lowercase()}")
                        )
                    }
                }
            }
        }
    }
}
