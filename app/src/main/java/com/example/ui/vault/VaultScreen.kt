package com.example.ui.vault

import android.text.format.DateUtils
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.VaultDocumentEntity
import com.example.data.local.VaultDocumentWithFolder
import com.example.data.local.VaultFolderEntity
import com.example.ui.VaultFilter
import com.example.ui.theme.LocalReadingTheme
import com.example.ui.theme.ReaderSettings
import com.example.ui.theme.ReadingTheme
import com.example.ui.theme.parseComposeColor
import kotlin.math.roundToInt

@Composable
fun VaultScreen(
    documents: List<VaultDocumentWithFolder>,
    folders: List<VaultFolderEntity>,
    searchQuery: String,
    activeFilter: VaultFilter,
    readerSettings: ReaderSettings,
    onSearchQueryChange: (String) -> Unit,
    onSelectFilter: (VaultFilter) -> Unit,
    onOpenDocument: (Long) -> Unit,
    onOpenPasteStudio: () -> Unit,
    onImportTexClick: () -> Unit,
    onCreateFolder: (name: String, accentHex: String) -> Unit,
    onDeleteFolder: (VaultFolderEntity) -> Unit,
    onEditSource: (Long) -> Unit,
    onRenameDocument: (Long, String) -> Unit,
    onMoveDocument: (Long, Long?) -> Unit,
    onToggleFavorite: (VaultDocumentEntity) -> Unit,
    onExportDocument: (VaultDocumentEntity) -> Unit,
    onDeleteDocument: (VaultDocumentEntity) -> Unit,
    onSelectTheme: (ReadingTheme) -> Unit
) {
    val activeTheme = LocalReadingTheme.current
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var renamingDoc by remember { mutableStateOf<VaultDocumentEntity?>(null) }
    var movingDoc by remember { mutableStateOf<VaultDocumentEntity?>(null) }
    var deletingDoc by remember { mutableStateOf<VaultDocumentEntity?>(null) }
    var showThemeQuickMenu by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.navigationBarsPadding()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shadowElevation = 2.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = "Import .tex",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    SmallFloatingActionButton(
                        onClick = onImportTexClick,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("import_tex_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FileOpen,
                            contentDescription = "Import .tex file from storage"
                        )
                    }
                }

                ExtendedFloatingActionButton(
                    onClick = onOpenPasteStudio,
                    icon = {
                        Icon(
                            imageVector = Icons.Filled.Code,
                            contentDescription = null
                        )
                    },
                    text = {
                        Text(
                            text = "Paste LaTeX",
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("paste_latex_fab")
                )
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
                    .widthIn(max = 720.dp)
            ) {
                // Editorial Masthead
                VaultHeader(
                    documentCount = documents.size,
                    activeTheme = activeTheme,
                    showThemeMenu = showThemeQuickMenu,
                    onToggleThemeMenu = { showThemeQuickMenu = it },
                    onSelectTheme = {
                        onSelectTheme(it)
                        showThemeQuickMenu = false
                    },
                    onAddFolderClick = { showCreateFolderDialog = true }
                )

                // Search Bar across titles & parsed LaTeX content
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = {
                        Text(
                            text = "Search titles, formulas, or topics…",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search vault",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        AnimatedVisibility(
                            visible = searchQuery.isNotEmpty(),
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier.testTag("clear_vault_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear search"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("vault_search_input")
                )

                // Folder & Favorites Filter Rail
                FolderFilterRow(
                    folders = folders,
                    activeFilter = activeFilter,
                    onSelectFilter = onSelectFilter,
                    onAddFolderClick = { showCreateFolderDialog = true },
                    onDeleteFolder = onDeleteFolder
                )

                Spacer(Modifier.height(6.dp))

                // Document List or Empty State
                if (documents.isEmpty()) {
                    VaultEmptyState(
                        isFiltered = searchQuery.isNotBlank() || activeFilter != VaultFilter.All,
                        onClearFilters = {
                            onSearchQueryChange("")
                            onSelectFilter(VaultFilter.All)
                        },
                        onPasteClick = onOpenPasteStudio,
                        onImportClick = onImportTexClick,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = 148.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("vault_document_list")
                    ) {
                        items(
                            items = documents,
                            key = { it.document.id }
                        ) { item ->
                            VaultDocumentCard(
                                item = item,
                                onClick = { onOpenDocument(item.document.id) },
                                onToggleFavorite = { onToggleFavorite(item.document) },
                                onEditSource = { onEditSource(item.document.id) },
                                onRename = { renamingDoc = item.document },
                                onMoveFolder = { movingDoc = item.document },
                                onExport = { onExportDocument(item.document) },
                                onDelete = { deletingDoc = item.document }
                            )
                        }
                    }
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

    renamingDoc?.let { doc ->
        RenameDocumentDialog(
            document = doc,
            onDismiss = { renamingDoc = null },
            onConfirm = { newTitle ->
                onRenameDocument(doc.id, newTitle)
                renamingDoc = null
            }
        )
    }

    movingDoc?.let { doc ->
        MoveToFolderDialog(
            document = doc,
            folders = folders,
            onDismiss = { movingDoc = null },
            onSelectFolder = { folderId ->
                onMoveDocument(doc.id, folderId)
                movingDoc = null
            }
        )
    }

    deletingDoc?.let { doc ->
        DeleteDocumentDialog(
            document = doc,
            onDismiss = { deletingDoc = null },
            onConfirmDelete = {
                onDeleteDocument(doc)
                deletingDoc = null
            }
        )
    }
}

@Composable
private fun VaultHeader(
    documentCount: Int,
    activeTheme: ReadingTheme,
    showThemeMenu: Boolean,
    onToggleThemeMenu: (Boolean) -> Unit,
    onSelectTheme: (ReadingTheme) -> Unit,
    onAddFolderClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 10.dp, top = 14.dp, bottom = 6.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "TeXRead",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "$documentCount ${if (documentCount == 1) "DOC" else "DOCS"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                text = "Offline Study Vault · ${activeTheme.displayName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box {
                IconButton(
                    onClick = { onToggleThemeMenu(true) },
                    modifier = Modifier.testTag("vault_theme_picker_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Palette,
                        contentDescription = "Switch Eye-Care Reading Theme",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                DropdownMenu(
                    expanded = showThemeMenu,
                    onDismissRequest = { onToggleThemeMenu(false) }
                ) {
                    ReadingTheme.entries.forEach { theme ->
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(theme.bgColor)
                                            .border(
                                                width = if (theme == activeTheme) 2.dp else 1.dp,
                                                color = if (theme == activeTheme) theme.accentColor else theme.outlineColor,
                                                shape = CircleShape
                                            )
                                    )
                                    Column {
                                        Text(
                                            text = theme.displayName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (theme == activeTheme) FontWeight.Bold else FontWeight.Normal
                                        )
                                        Text(
                                            text = theme.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            },
                            onClick = { onSelectTheme(theme) }
                        )
                    }
                }
            }

            IconButton(
                onClick = onAddFolderClick,
                modifier = Modifier.testTag("vault_add_folder_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.CreateNewFolder,
                    contentDescription = "Create new subject folder",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun FolderFilterRow(
    folders: List<VaultFolderEntity>,
    activeFilter: VaultFilter,
    onSelectFilter: (VaultFilter) -> Unit,
    onAddFolderClick: () -> Unit,
    onDeleteFolder: (VaultFolderEntity) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        item(key = "filter_all") {
            FilterChip(
                selected = activeFilter == VaultFilter.All,
                onClick = { onSelectFilter(VaultFilter.All) },
                label = { Text("All") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("filter_chip_all")
            )
        }

        item(key = "filter_favorites") {
            FilterChip(
                selected = activeFilter == VaultFilter.Favorites,
                onClick = { onSelectFilter(VaultFilter.Favorites) },
                label = { Text("Favorites") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("filter_chip_favorites")
            )
        }

        items(folders, key = { "folder_${it.id}" }) { folder ->
            val selected = (activeFilter as? VaultFilter.Folder)?.folderId == folder.id
            val accent = parseComposeColor(folder.accentHex, MaterialTheme.colorScheme.primary)
            var showDeleteMenu by remember { mutableStateOf(false) }

            Box {
                FilterChip(
                    selected = selected,
                    onClick = {
                        if (selected) {
                            showDeleteMenu = true
                        } else {
                            onSelectFilter(VaultFilter.Folder(folder.id))
                        }
                    },
                    label = { Text(folder.name) },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(if (selected) MaterialTheme.colorScheme.onPrimary else accent)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("filter_chip_folder_${folder.id}")
                )

                DropdownMenu(
                    expanded = showDeleteMenu,
                    onDismissRequest = { showDeleteMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Show All Documents") },
                        onClick = {
                            showDeleteMenu = false
                            onSelectFilter(VaultFilter.All)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Remove Folder \"${folder.name}\"") },
                        leadingIcon = {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = null)
                        },
                        onClick = {
                            showDeleteMenu = false
                            onDeleteFolder(folder)
                        }
                    )
                }
            }
        }

        item(key = "add_folder_chip") {
            FilterChip(
                selected = false,
                onClick = onAddFolderClick,
                label = { Text("Folder") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                modifier = Modifier.testTag("filter_chip_new_folder")
            )
        }
    }
}

@Composable
private fun VaultDocumentCard(
    item: VaultDocumentWithFolder,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEditSource: () -> Unit,
    onRename: () -> Unit,
    onMoveFolder: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit
) {
    val doc = item.document
    val folder = item.folder
    val ribbonColor = folder?.let { parseComposeColor(it.accentHex, MaterialTheme.colorScheme.primary) }
        ?: MaterialTheme.colorScheme.primary
    var menuExpanded by remember { mutableStateOf(false) }

    val progressPercent = (doc.readingProgress * 100f).roundToInt().coerceIn(0, 100)
    val relativeTime = remember(doc.lastReadAt) {
        DateUtils.getRelativeTimeSpanString(
            doc.lastReadAt,
            System.currentTimeMillis(),
            DateUtils.MINUTE_IN_MILLIS,
            DateUtils.FORMAT_ABBREV_RELATIVE
        ).toString()
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("vault_doc_card_${doc.id}")
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            // Subtle vertical subject ribbon
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(142.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(ribbonColor, ribbonColor.copy(alpha = 0.55f))
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        if (folder != null) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ribbonColor.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Bookmark,
                                        contentDescription = null,
                                        tint = ribbonColor,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = folder.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ribbonColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                        }

                        Text(
                            text = doc.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier.testTag("favorite_doc_${doc.id}")
                        ) {
                            Icon(
                                imageVector = if (doc.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = if (doc.isFavorite) "Remove from favorites" else "Add to favorites",
                                tint = if (doc.isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Box {
                            IconButton(
                                onClick = { menuExpanded = true },
                                modifier = Modifier.testTag("doc_menu_${doc.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MoreVert,
                                    contentDescription = "Document actions",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Edit LaTeX Source") },
                                    leadingIcon = { Icon(Icons.Filled.EditNote, contentDescription = null) },
                                    onClick = { menuExpanded = false; onEditSource() }
                                )
                                DropdownMenuItem(
                                    text = { Text("Rename") },
                                    leadingIcon = { Icon(Icons.Filled.DriveFileRenameOutline, contentDescription = null) },
                                    onClick = { menuExpanded = false; onRename() }
                                )
                                DropdownMenuItem(
                                    text = { Text("Move to Folder") },
                                    leadingIcon = { Icon(Icons.Filled.DriveFileMove, contentDescription = null) },
                                    onClick = { menuExpanded = false; onMoveFolder() }
                                )
                                DropdownMenuItem(
                                    text = { Text("Export / Share .tex") },
                                    leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null) },
                                    onClick = { menuExpanded = false; onExport() }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Delete",
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Filled.DeleteOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = { menuExpanded = false; onDelete() }
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Metrics row: Sections, Equations, Last Read
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    MetricChip(
                        icon = Icons.Outlined.FormatListBulleted,
                        text = "${doc.sectionCount} sec"
                    )
                    MetricChip(
                        icon = Icons.Filled.Functions,
                        text = "${doc.equationCount} eq"
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = relativeTime,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Reading Progress Bar (0–100%)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 8.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { doc.readingProgress.coerceIn(0f, 1f) },
                        color = ribbonColor,
                        trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                    Text(
                        text = "$progressPercent%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun VaultEmptyState(
    isFiltered: Boolean,
    onClearFilters: () -> Unit,
    onPasteClick: () -> Unit,
    onImportClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier.padding(32.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.AutoStories,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = if (isFiltered) "No matching documents" else "Your study vault is empty",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (isFiltered) {
                "Try a different keyword or clear the active folder filter."
            } else {
                "Import a .tex file from your device or paste LaTeX directly to reflow it for effortless mobile study."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(20.dp))
        if (isFiltered) {
            androidx.compose.material3.OutlinedButton(onClick = onClearFilters) {
                Text("Clear Filters")
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                androidx.compose.material3.OutlinedButton(onClick = onImportClick) {
                    Text("Import .tex")
                }
                androidx.compose.material3.Button(onClick = onPasteClick) {
                    Text("Paste LaTeX")
                }
            }
        }
    }
}
