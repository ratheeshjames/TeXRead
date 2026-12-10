package com.example.ui.vault

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.VaultDocumentEntity
import com.example.data.local.VaultFolderEntity
import com.example.ui.theme.FolderAccentPalette
import com.example.ui.theme.parseComposeColor

private val DialogCorner = RoundedCornerShape(10.dp)
private val ControlCorner = RoundedCornerShape(6.dp)

@Composable
fun CreateFolderDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, accentHex: String) -> Unit
) {
    var folderName by remember { mutableStateOf("") }
    var selectedHex by remember { mutableStateOf(FolderAccentPalette.first().first) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DialogCorner,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "New Folder",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    label = { Text("Folder name") },
                    placeholder = { Text("e.g. Fluid Mechanics") },
                    singleLine = true,
                    shape = ControlCorner,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("folder_name_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Color",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FolderAccentPalette.forEach { (hex, label) ->
                            val swatch = parseComposeColor(hex)
                            val isSelected = selectedHex == hex
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(swatch)
                                    .border(
                                        width = if (isSelected) 2.dp else 0.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .clickable { selectedHex = hex }
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Selected $label",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (folderName.isNotBlank()) {
                        onCreate(folderName.trim(), selectedHex)
                    }
                },
                enabled = folderName.isNotBlank(),
                shape = ControlCorner,
                modifier = Modifier.testTag("confirm_create_folder_button")
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shape = ControlCorner) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun RenameDocumentDialog(
    document: VaultDocumentEntity,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var title by remember(document.id) { mutableStateOf(document.title) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DialogCorner,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Rename Document",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
            )
        },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                singleLine = true,
                shape = ControlCorner,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rename_document_input")
            )
        },
        confirmButton = {
            Button(
                onClick = { if (title.isNotBlank()) onConfirm(title.trim()) },
                enabled = title.isNotBlank(),
                shape = ControlCorner,
                modifier = Modifier.testTag("confirm_rename_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shape = ControlCorner) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun MoveToFolderDialog(
    document: VaultDocumentEntity,
    folders: List<VaultFolderEntity>,
    onDismiss: () -> Unit,
    onSelectFolder: (Long?) -> Unit
) {
    var selectedId by remember(document.id) { mutableStateOf(document.folderId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DialogCorner,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Move to Folder",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
            )
        },
        text = {
            Column {
                FolderSelectRow(
                    label = "Uncategorized",
                    markerColor = MaterialTheme.colorScheme.outline,
                    selected = selectedId == null,
                    onClick = { selectedId = null }
                )
                folders.forEach { folder ->
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    FolderSelectRow(
                        label = folder.name,
                        markerColor = parseComposeColor(folder.accentHex),
                        selected = selectedId == folder.id,
                        onClick = { selectedId = folder.id }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSelectFolder(selectedId) },
                shape = ControlCorner,
                modifier = Modifier.testTag("confirm_move_folder_button")
            ) {
                Text("Move")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shape = ControlCorner) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun FolderSelectRow(
    label: String,
    markerColor: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp, horizontal = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(markerColor)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "Selected",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun DeleteDocumentDialog(
    document: VaultDocumentEntity,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DialogCorner,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Delete Document",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
            )
        },
        text = {
            Column {
                Text(
                    text = "Remove \"${document.title}\" and its local offline .tex file from your library?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                shape = ControlCorner,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier.testTag("confirm_delete_document_button")
            ) {
                Text("Delete")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shape = ControlCorner) {
                Text("Cancel")
            }
        }
    )
}
