package com.example.ui.editor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.VaultFolderEntity
import com.example.domain.parser.LatexReflowParser
import com.example.ui.EditorDraft
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.parseComposeColor
import com.example.ui.vault.CreateFolderDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun PasteTexSheet(
    draft: EditorDraft,
    folders: List<VaultFolderEntity>,
    onClose: () -> Unit,
    onCreateFolder: (name: String, accentHex: String) -> Unit,
    onSaveAndOpen: (title: String, rawLatex: String, folderId: Long?) -> Unit
) {
    BackHandler { onClose() }

    val clipboardManager = LocalClipboardManager.current
    val isEditMode = draft.documentId != null

    var title by remember(draft) { mutableStateOf(draft.title) }
    var rawLatex by remember(draft) { mutableStateOf(draft.rawLatex) }
    var selectedFolderId by remember(draft) { mutableStateOf(draft.folderId) }
    var suggestedTitle by remember { mutableStateOf("Untitled LaTeX Note") }
    var sectionCount by remember { mutableIntStateOf(0) }
    var equationCount by remember { mutableIntStateOf(0) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }

    LaunchedEffect(rawLatex) {
        if (rawLatex.isBlank()) {
            suggestedTitle = "Untitled LaTeX Note"
            sectionCount = 0
            equationCount = 0
            return@LaunchedEffect
        }
        delay(180)
        val (autoTitle, sections, equations) = withContext(Dispatchers.Default) {
            LatexReflowParser.quickAnalyze(rawLatex)
        }
        suggestedTitle = autoTitle
        sectionCount = sections
        equationCount = equations
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.22f)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        // Left live telemetry
                        Text(
                            text = "$sectionCount sec  ·  $equationCount eq",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 20.dp)
                        )

                        VerticalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

                        // Right primary Save & Open action
                        val enabled = rawLatex.isNotBlank()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxHeight()
                                .background(
                                    if (enabled) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceContainerLow
                                )
                                .clickable(enabled = enabled) {
                                    onSaveAndOpen(
                                        title.ifBlank { suggestedTitle },
                                        rawLatex,
                                        selectedFolderId
                                    )
                                }
                                .padding(horizontal = 22.dp)
                                .testTag("save_to_vault_open_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = if (enabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isEditMode) "Save & Reflow" else "Save & Open",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (enabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
            ) {
                // 1. Minimal Top Bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("paste_studio_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }

                    Text(
                        text = if (isEditMode) "Edit LaTeX" else "New Document",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )

                    TextButton(
                        onClick = {
                            clipboardManager.getText()?.text?.let { pasted ->
                                if (pasted.isNotBlank()) rawLatex = pasted
                            }
                        },
                        modifier = Modifier.testTag("paste_from_clipboard_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentPaste,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("Paste")
                    }

                    if (rawLatex.isNotEmpty()) {
                        IconButton(
                            onClick = { rawLatex = "" },
                            modifier = Modifier.testTag("clear_latex_source_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteSweep,
                                contentDescription = "Clear LaTeX input",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

                // 2. Borderless Title Row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (title.isEmpty()) {
                            Text(
                                text = "Title (auto: $suggestedTitle)",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                maxLines = 1
                            )
                        }
                        BasicTextField(
                            value = title,
                            onValueChange = { title = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("paste_title_input")
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // 3. Minimal Folder Strip
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item(key = "folder_none") {
                        SwissEditorFolderTab(
                            label = "Uncategorized",
                            selected = selectedFolderId == null,
                            markerColor = null,
                            onClick = { selectedFolderId = null }
                        )
                    }
                    items(folders, key = { it.id }) { folder ->
                        SwissEditorFolderTab(
                            label = folder.name,
                            selected = selectedFolderId == folder.id,
                            markerColor = parseComposeColor(folder.accentHex, MaterialTheme.colorScheme.primary),
                            onClick = { selectedFolderId = folder.id }
                        )
                    }
                    item(key = "folder_create_inline") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .height(42.dp)
                                .clickable { showCreateFolderDialog = true }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Create folder",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "New",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // 4. Full-Bleed Monospace LaTeX Canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                        if (rawLatex.isEmpty()) {
                            Text(
                                text = "\\documentclass{article}\n\\begin{document}\n\\section*{Fluid Mechanics Notes}\nBernoulli's equation:\n\$\$P + \\frac{1}{2}\\rho v^2 + \\rho g h = \\text{const}\$\$\n\\end{document}",
                                style = TextStyle(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 13.sp,
                                    lineHeight = 20.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                )
                            )
                        }
                        BasicTextField(
                            value = rawLatex,
                            onValueChange = { rawLatex = it },
                            textStyle = TextStyle(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("paste_latex_code_input")
                        )
                }
            }
        }
    }

    if (showCreateFolderDialog) {
        CreateFolderDialog(
            onDismiss = { showCreateFolderDialog = false },
            onCreate = { name, hex ->
                onCreateFolder(name, hex)
                showCreateFolderDialog = false
            }
        )
    }
}

@Composable
private fun SwissEditorFolderTab(
    label: String,
    selected: Boolean,
    markerColor: Color?,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.Start,
        modifier = Modifier
            .width(IntrinsicSize.Max)
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.height(40.dp)
        ) {
            if (markerColor != null) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(markerColor)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
        )
    }
}
