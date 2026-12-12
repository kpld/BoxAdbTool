package com.box.adbtool.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.box.adbtool.data.InstalledApp
import com.box.adbtool.ui.LocalStrings

@Composable
fun UninstallAppDialog(
    apps: List<InstalledApp>,
    isLoading: Boolean,
    isUninstalling: Boolean,
    searchQuery: String,
    showSystemApps: Boolean,
    onSearchChange: (String) -> Unit,
    onToggleShowSystem: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onUninstall: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var pendingConfirmApp by remember { mutableStateOf<InstalledApp?>(null) }
    val strings = LocalStrings.current

    val filteredApps = remember(apps, searchQuery, showSystemApps) {
        val q = searchQuery.trim()
        apps.filter { app ->
            (showSystemApps || !app.isSystem) &&
                (q.isEmpty() ||
                    app.appName.contains(q, ignoreCase = true) ||
                    app.packageName.contains(q, ignoreCase = true))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(strings.dialogInstalledTitle(filteredApps.size))
                IconButton(onClick = onRefresh, enabled = !isLoading) {
                    Icon(Icons.Default.Refresh, contentDescription = strings.refreshDesc)
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text(strings.searchPkgPlaceholder) }
                )

                Spacer(modifier = Modifier.height(6.dp))

                val chipColors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !showSystemApps,
                        onClick = { onToggleShowSystem(false) },
                        label = { Text(strings.chipThirdPartyOnly) },
                        leadingIcon = if (!showSystemApps) {
                            { Icon(Icons.Default.Check, contentDescription = null) }
                        } else null,
                        colors = chipColors
                    )
                    FilterChip(
                        selected = showSystemApps,
                        onClick = { onToggleShowSystem(true) },
                        label = { Text(strings.chipAllApps) },
                        leadingIcon = if (showSystemApps) {
                            { Icon(Icons.Default.Check, contentDescription = null) }
                        } else null,
                        colors = chipColors
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                } else if (filteredApps.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.noMatchingApps,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp)
                    ) {
                        items(filteredApps, key = { it.packageName }) { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.appName,
                                        style = MaterialTheme.typography.bodyLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${app.packageName} · ${if (app.isSystem) strings.tagSystemApp else strings.tagThirdPartyApp}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = if (app.isSystem) Color(0xFF757575) else Color(0xFF1565C0),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                IconButton(
                                    onClick = { pendingConfirmApp = app },
                                    enabled = !isUninstalling
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = strings.uninstallDesc,
                                        tint = Color(0xFFC62828)
                                    )
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.dialogClose)
            }
        }
    )

    pendingConfirmApp?.let { targetApp ->
        AlertDialog(
            onDismissRequest = { pendingConfirmApp = null },
            title = { Text(strings.confirmUninstallTitle) },
            text = {
                val display = if (targetApp.appName != targetApp.packageName) {
                    "${targetApp.appName}\n(${targetApp.packageName})"
                } else {
                    targetApp.packageName
                }
                Text(strings.confirmUninstallBody(display, targetApp.isSystem))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val pkg = targetApp.packageName
                        pendingConfirmApp = null
                        onUninstall(pkg)
                    }
                ) {
                    Text(strings.confirmUninstallAction, color = Color(0xFFC62828))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirmApp = null }) {
                    Text(strings.dialogCancel)
                }
            }
        )
    }
}
