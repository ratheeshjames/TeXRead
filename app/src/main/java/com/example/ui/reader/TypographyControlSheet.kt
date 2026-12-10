package com.example.ui.reader

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NotoSansFontFamily
import com.example.ui.theme.NotoSerifFontFamily
import com.example.ui.theme.ReaderFontFamily
import com.example.ui.theme.ReaderSettings
import com.example.ui.theme.ReadingTheme
import com.example.ui.theme.SpacingPreset
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TypographyControlSheet(
    settings: ReaderSettings,
    onDismiss: () -> Unit,
    onSelectTheme: (ReadingTheme) -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onLineHeightChange: (Float) -> Unit,
    onSpacingPresetChange: (SpacingPreset) -> Unit,
    onFontFamilyChange: (ReaderFontFamily) -> Unit,
    onHorizontalMarginChange: (Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Reading Comfort & Eye-Care",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            // 1. 5 Curated Eye-Care Reading Themes
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("EYE-CARE THEME")
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(ReadingTheme.entries, key = { it.id }) { theme ->
                        val isSelected = settings.theme == theme
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = theme.bgColor,
                            border = BorderStroke(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) theme.accentColor else theme.outlineColor
                            ),
                            modifier = Modifier
                                .width(112.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectTheme(theme) }
                                .testTag("theme_card_${theme.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Aa",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = theme.inkColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(theme.accentColor)
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "Selected ${theme.displayName}",
                                                tint = theme.bgColor,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = theme.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = theme.inkColor,
                                    maxLines = 1
                                )
                                Text(
                                    text = theme.subtitle,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                                    color = theme.mutedInkColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // 2. Font Size Slider (13sp - 24sp)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SectionLabel("FONT SIZE")
                    Text(
                        text = String.format("%.1f sp", settings.fontSizeSp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilledTonalIconButton(
                        onClick = { onFontSizeChange((settings.fontSizeSp - 0.5f).coerceAtLeast(13f)) },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("font_size_decrease")
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Decrease font size")
                    }
                    Slider(
                        value = settings.fontSizeSp,
                        onValueChange = { raw ->
                            val snapped = (raw * 2f).roundToInt() / 2f
                            onFontSizeChange(snapped)
                        },
                        valueRange = 13f..24f,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("font_size_slider")
                    )
                    FilledTonalIconButton(
                        onClick = { onFontSizeChange((settings.fontSizeSp + 0.5f).coerceAtMost(24f)) },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("font_size_increase")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Increase font size")
                    }
                }
            }

            // 3. Line Spacing (Leading) Slider (1.30x - 1.85x)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SectionLabel("LINE SPACING (LEADING)")
                    Text(
                        text = String.format("%.2fx", settings.lineHeight),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = settings.lineHeight,
                    onValueChange = { raw ->
                        val snapped = (raw * 20f).roundToInt() / 20f
                        onLineHeightChange(snapped)
                    },
                    valueRange = 1.30f..1.85f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("line_height_slider")
                )
            }

            // 4. Reading Font Family
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("READING TYPEFACE")
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ReaderFontFamily.entries.forEach { family ->
                        val selected = settings.fontFamily == family
                        val composeFamily = when (family) {
                            ReaderFontFamily.SANS -> NotoSansFontFamily
                            ReaderFontFamily.SERIF -> NotoSerifFontFamily
                            ReaderFontFamily.MONO_SANS -> JetBrainsMonoFontFamily
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onFontFamilyChange(family) }
                                .testTag("font_family_${family.id}")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
                            ) {
                                Text(
                                    text = "Aa",
                                    fontFamily = composeFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 18.sp,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = family.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // 5. Block & List Spacing Presets
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("BLOCK & LIST SPACING")
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SpacingPreset.entries.forEach { preset ->
                        val selected = settings.spacingPreset == preset
                        SegmentedOptionChip(
                            label = preset.label,
                            selected = selected,
                            onClick = { onSpacingPresetChange(preset) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("spacing_preset_${preset.id}")
                        )
                    }
                }
            }

            // 6. Horizontal Page Margins (12dp, 18dp, 26dp)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("PAGE MARGINS")
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(12 to "12 dp", 18 to "18 dp", 26 to "26 dp").forEach { (dpVal, label) ->
                        SegmentedOptionChip(
                            label = label,
                            selected = settings.horizontalMarginDp == dpVal,
                            onClick = { onHorizontalMarginChange(dpVal) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("page_margin_${dpVal}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun SegmentedOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
