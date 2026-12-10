package com.example.ui.vault

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    var isSearchOpen by remember { mutableStateOf(searchQuery.isNotEmpty()) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var renamingDoc by remember { mutableStateOf<VaultDocumentEntity?>(null) }
    var movingDoc by remember { mutableStateOf<VaultDocumentEntity?>(null) }
    var deletingDoc by remember { mutableStateOf<VaultDocumentEntity?>(null) }
    var showThemeQuickMenu by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            VaultBottomBar(
                onImportTexClick = onImportTexClick,
                onOpenPasteStudio = onOpenPasteStudio
            )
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
                // 1. Minimal Quiet Header
                VaultHeaderBar(
                    isSearchOpen = isSearchOpen,
                    activeTheme = activeTheme,
                    showThemeMenu = showThemeQuickMenu,
                    onToggleSearch = {
                        if (isSearchOpen) {
                            isSearchOpen = false
                            if (searchQuery.isNotEmpty()) onSearchQueryChange("")
                        } else {
                            isSearchOpen = true
                        }
                    },
                    onToggleThemeMenu = { showThemeQuickMenu = it },
                    onSelectTheme = {
                        onSelectTheme(it)
                        showThemeQuickMenu = false
                    },
                    onAddFolderClick = { showCreateFolderDialog = true }
                )

                // 2. Collapsible Search Strip (hidden until tapped)
                AnimatedVisibility(
                    visible = isSearchOpen || searchQuery.isNotEmpty(),
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        CollapsibleSearchStrip(
                            query = searchQuery,
                            onQueryChange = onSearchQueryChange,
                            onClose = {
                                onSearchQueryChange("")
                                isSearchOpen = false
                            }
                        )
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                }

                // 3. Quiet Folder Filter Tabs
                FolderFilterStrip(
                    folders = folders,
                    activeFilter = activeFilter,
                    onSelectFilter = onSelectFilter,
                    onAddFolderClick = { showCreateFolderDialog = true },
                    onDeleteFolder = onDeleteFolder
                )

                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                // 4. Clean Document List (Title, Folder, Progress)
                if (documents.isEmpty()) {
                    VaultEmptyState(
                        isFiltered = searchQuery.isNotBlank() || activeFilter != VaultFilter.All,
                        onClearFilters = {
                            onSearchQueryChange("")
                            isSearchOpen = false
                            onSelectFilter(VaultFilter.All)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(top = 6.dp, bottom = 24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("vault_document_list")
                    ) {
                        items(
                            items = documents,
                            key = { item -> item.document.id }
                        ) { item ->
                            CleanDocumentRow(
                                item = item,
                                onClick = { onOpenDocument(item.document.id) },
                                onToggleFavorite = { onToggleFavorite(item.document) },
                                onEditSource = { onEditSource(item.document.id) },
                                onRename = { renamingDoc = item.document },
                                onMoveFolder = { movingDoc = item.document },
                                onExport = { onExportDocument(item.document) },
                                onDelete = { deletingDoc = item.document }
                            )
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                                modifier = Modifier.padding(horizontal = 20.dp)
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
private fun VaultHeaderBar(
    isSearchOpen: Boolean,
    activeTheme: ReadingTheme,
    showThemeMenu: Boolean,
    onToggleSearch: () -> Unit,
    onToggleThemeMenu: (Boolean) -> Unit,
    onSelectTheme: (ReadingTheme) -> Unit,
    onAddFolderClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 8.dp)
    ) {
        Text(
            text = "TeXRead",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp
            ),
            color = MaterialTheme.colorScheme.onBackground
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onToggleSearch,
                modifier = Modifier.testTag("vault_search_toggle_button")
            ) {
                Icon(
                    imageVector = if (isSearchOpen) Icons.Filled.Close else Icons.Filled.Search,
                    contentDescription = if (isSearchOpen) "Close search" else "Search vault",
                    tint = if (isSearchOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(21.dp)
                )
            }

            Box {
                IconButton(
                    onClick = { onToggleThemeMenu(true) },
                    modifier = Modifier.testTag("vault_theme_picker_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(activeTheme.bgColor)
                            .border(1.5.dp, activeTheme.accentColor, RoundedCornerShape(3.dp))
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
                                            .size(16.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(theme.bgColor)
                                            .border(
                                                width = if (theme == activeTheme) 2.dp else 1.dp,
                                                color = if (theme == activeTheme) theme.accentColor else theme.outlineColor,
                                                shape = RoundedCornerShape(2.dp)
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
                    contentDescription = "New folder",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun CollapsibleSearchStrip(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .height(50.dp)
            .padding(start = 20.dp, end = 6.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(12.dp))
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier.weight(1f)
        ) {
            if (query.isEmpty()) {
                Text(
                    text = "Search titles or topics…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .testTag("vault_search_input")
            )
        }
        IconButton(
            onClick = {
                if (query.isNotEmpty()) onQueryChange("") else onClose()
            },
            modifier = Modifier.testTag("clear_vault_search_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Clear search",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun FolderFilterStrip(
    folders: List<VaultFolderEntity>,
    activeFilter: VaultFilter,
    onSelectFilter: (VaultFilter) -> Unit,
    onAddFolderClick: () -> Unit,
    onDeleteFolder: (VaultFolderEntity) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        item(key = "filter_all") {
            QuietFilterTab(
                label = "All",
                selected = activeFilter == VaultFilter.All,
                markerColor = null,
                onClick = { onSelectFilter(VaultFilter.All) },
                modifier = Modifier.testTag("filter_chip_all")
            )
        }

        item(key = "filter_favorites") {
            QuietFilterTab(
                label = "Starred",
                selected = activeFilter == VaultFilter.Favorites,
                markerColor = MaterialTheme.colorScheme.secondary,
                onClick = { onSelectFilter(VaultFilter.Favorites) },
                modifier = Modifier.testTag("filter_chip_favorites")
            )
        }

        items(folders, key = { "folder_${it.id}" }) { folder ->
            val selected = (activeFilter as? VaultFilter.Folder)?.folderId == folder.id
            val accent = parseComposeColor(folder.accentHex, MaterialTheme.colorScheme.primary)
            var showMenu by remember { mutableStateOf(false) }

            Box {
                QuietFilterTab(
                    label = folder.name,
                    selected = selected,
                    markerColor = accent,
                    onClick = {
                        if (selected) showMenu = true else onSelectFilter(VaultFilter.Folder(folder.id))
                    },
                    modifier = Modifier.testTag("filter_chip_folder_${folder.id}")
                )

                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Show all documents") },
                        onClick = {
                            showMenu = false
                            onSelectFilter(VaultFilter.All)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Remove \"${folder.name}\"") },
                        leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null) },
                        onClick = {
                            showMenu = false
                            onDeleteFolder(folder)
                        }
                    )
                }
            }
        }

        item(key = "add_folder_tab") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(44.dp)
                    .clickable(onClick = onAddFolderClick)
                    .testTag("filter_chip_new_folder")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Add folder",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    text = "Folder",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun QuietFilterTab(
    label: String,
    selected: Boolean,
    markerColor: Color?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.Start,
        modifier = modifier
            .width(IntrinsicSize.Max)
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.height(42.dp)
        ) {
            if (markerColor != null) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(markerColor)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.5.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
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

@Composable
private fun CleanDocumentRow(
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
    val accent = folder?.let { parseComposeColor(it.accentHex, MaterialTheme.colorScheme.primary) }
        ?: MaterialTheme.colorScheme.primary
    var menuExpanded by remember { mutableStateOf(false) }

    val progressPercent = (doc.readingProgress * 100f).roundToInt().coerceIn(0, 100)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 20.dp, end = 6.dp, top = 16.dp, bottom = 16.dp)
            .testTag("vault_doc_card_${doc.id}")
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        ) {
            // Folder label (quiet, understated)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(accent)
                )
                Text(
                    text = folder?.name ?: "Uncategorized",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(6.dp))

            // Document Title
            Text(
                text = doc.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 16.5.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(12.dp))

            // Hairline Reading Progress
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.outlineVariant)
                ) {
                    val fraction = doc.readingProgress.coerceIn(0f, 1f)
                    if (fraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction)
                                .fillMaxHeight()
                                .background(accent)
                        )
                    }
                }
                Text(
                    text = "$progressPercent%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Right minimal actions (48dp touch targets)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("favorite_doc_${doc.id}")
            ) {
                Icon(
                    imageVector = if (doc.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = if (doc.isFavorite) "Remove from starred" else "Star document",
                    tint = if (doc.isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(19.dp)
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
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Edit LaTeX source") },
                        leadingIcon = { Icon(Icons.Filled.EditNote, contentDescription = null) },
                        onClick = { menuExpanded = false; onEditSource() }
                    )
                    DropdownMenuItem(
                        text = { Text("Rename") },
                        leadingIcon = { Icon(Icons.Filled.DriveFileRenameOutline, contentDescription = null) },
                        onClick = { menuExpanded = false; onRename() }
                    )
                    DropdownMenuItem(
                        text = { Text("Move to folder") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.DriveFileMove, contentDescription = null) },
                        onClick = { menuExpanded = false; onMoveFolder() }
                    )
                    DropdownMenuItem(
                        text = { Text("Export .tex") },
                        leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null) },
                        onClick = { menuExpanded = false; onExport() }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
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
}

@Composable
private fun VaultBottomBar(
    onImportTexClick: () -> Unit,
    onOpenPasteStudio: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(onClick = onImportTexClick)
                        .testTag("import_tex_fab")
                ) {
                    Icon(
                        imageVector = Icons.Filled.FileOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Import .tex",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                VerticalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable(onClick = onOpenPasteStudio)
                        .testTag("paste_latex_fab")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Code,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Paste LaTeX",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun VaultEmptyState(
    isFiltered: Boolean,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start,
        modifier = modifier.padding(horizontal = 28.dp)
    ) {
        Text(
            text = if (isFiltered) "No matching documents" else "Your library is empty",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (isFiltered) {
                "Try a different search term or clear your active filter."
            } else {
                "Import a .tex file or paste LaTeX below to start reading offline."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (isFiltered) {
            Spacer(Modifier.height(14.dp))
            TextButton(onClick = onClearFilters) {
                Text("Show all documents")
            }
        }
    }
}
