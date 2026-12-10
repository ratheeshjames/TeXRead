package com.example.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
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
import com.example.ui.theme.parseComposeColor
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
        shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
        dragHandle = null,
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
        ) {
            // Minimal Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Text(
                    text = "Reading Comfort",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Done",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }

            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

            // Eye-Care Themes (with equation ink preview)
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(vertical = 16.dp)
            ) {
                QuietSectionLabel("Theme", Modifier.padding(horizontal = 20.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(ReadingTheme.entries, key = { it.id }) { theme ->
                        val isSelected = settings.theme == theme
                        val mathPreviewColor = parseComposeColor(theme.mathInkHex, theme.accentColor)
                        Column(
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .width(114.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(theme.bgColor)
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) theme.accentColor else theme.outlineColor,
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .clickable { onSelectTheme(theme) }
                                .padding(10.dp)
                                .testTag("theme_card_${theme.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Aa",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = theme.inkColor
                                )
                                Text(
                                    text = "∑x",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = mathPreviewColor
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = theme.displayName,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.sp
                                ),
                                color = theme.inkColor,
                                maxLines = 1
                            )
                            Text(
                                text = theme.subtitle,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                                color = theme.mutedInkColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Text Size (13sp - 24sp)
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    QuietSectionLabel("Text Size")
                    Text(
                        text = String.format("%.1f sp", settings.fontSizeSp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    StepSquareButton(
                        icon = Icons.Filled.Remove,
                        contentDescription = "Decrease font size",
                        onClick = { onFontSizeChange((settings.fontSizeSp - 0.5f).coerceAtLeast(13f)) },
                        modifier = Modifier.testTag("font_size_decrease")
                    )
                    Slider(
                        value = settings.fontSizeSp,
                        onValueChange = { raw ->
                            onFontSizeChange((raw * 2f).roundToInt() / 2f)
                        },
                        valueRange = 13f..24f,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("font_size_slider")
                    )
                    StepSquareButton(
                        icon = Icons.Filled.Add,
                        contentDescription = "Increase font size",
                        onClick = { onFontSizeChange((settings.fontSizeSp + 0.5f).coerceAtMost(24f)) },
                        modifier = Modifier.testTag("font_size_increase")
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Line Spacing
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    QuietSectionLabel("Line Spacing")
                    Text(
                        text = String.format("%.2f×", settings.lineHeight),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = settings.lineHeight,
                    onValueChange = { raw ->
                        onLineHeightChange((raw * 20f).roundToInt() / 20f)
                    },
                    valueRange = 1.30f..1.85f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("line_height_slider")
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Typeface
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                QuietSectionLabel("Typeface")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp))
                ) {
                    ReaderFontFamily.entries.forEachIndexed { idx, family ->
                        val selected = settings.fontFamily == family
                        val composeFamily = when (family) {
                            ReaderFontFamily.SANS -> NotoSansFontFamily
                            ReaderFontFamily.SERIF -> NotoSerifFontFamily
                            ReaderFontFamily.MONO_SANS -> JetBrainsMonoFontFamily
                        }
                        if (idx > 0) {
                            VerticalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.background
                                )
                                .clickable { onFontFamilyChange(family) }
                                .padding(vertical = 12.dp, horizontal = 6.dp)
                                .testTag("font_family_${family.id}")
                        ) {
                            Text(
                                text = "Aa",
                                fontFamily = composeFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = family.label,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Spacing Rhythm
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                QuietSectionLabel("Spacing")
                SegmentedRow(
                    items = SpacingPreset.entries.map { it.label to "spacing_preset_${it.id}" },
                    selectedIndex = SpacingPreset.entries.indexOf(settings.spacingPreset),
                    onSelect = { idx -> onSpacingPresetChange(SpacingPreset.entries[idx]) }
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Page Margins
            val marginOptions = listOf(12, 18, 26)
            val marginLabels = listOf("Narrow", "Balanced", "Wide")
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                QuietSectionLabel("Margins")
                SegmentedRow(
                    items = marginOptions.mapIndexed { i, dpVal -> marginLabels[i] to "page_margin_$dpVal" },
                    selectedIndex = marginOptions.indexOf(settings.horizontalMarginDp).coerceAtLeast(1),
                    onSelect = { idx -> onHorizontalMarginChange(marginOptions[idx]) }
                )
            }
        }
    }
}

@Composable
private fun QuietSectionLabel(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title,
        style = MaterialTheme.typography.bodySmall.copy(
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.5.sp
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
}

@Composable
private fun StepSquareButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(48.dp)
            .clip(RoundedCornerShape(6.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SegmentedRow(
    items: List<Pair<String, String>>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(6.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp))
    ) {
        items.forEachIndexed { idx, (label, tag) ->
            val selected = idx == selectedIndex
            if (idx > 0) {
                VerticalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.background
                    )
                    .clickable { onSelect(idx) }
                    .testTag(tag)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        fontSize = 13.sp
                    ),
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
