package com.box.adbtool.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.box.adbtool.data.AdbEngineType
import com.box.adbtool.data.ConnectedDeviceInfo
import com.box.adbtool.ui.LocalStrings
import com.box.adbtool.ui.label

@Composable
fun ConnectionBar(
    ipInput: String,
    ipHistory: List<String>,
    engineType: AdbEngineType,
    isConnecting: Boolean,
    connectedDevice: ConnectedDeviceInfo?,
    onIpChange: (String) -> Unit,
    onEngineChange: (AdbEngineType) -> Unit,
    onSelectHistory: (String) -> Unit,
    onRemoveHistory: (String) -> Unit,
    onConnectClick: () -> Unit
) {
    var historyExpanded by remember { mutableStateOf(false) }
    val isConnected = connectedDevice != null
    val strings = LocalStrings.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = ipInput,
                        onValueChange = onIpChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        enabled = !isConnected && !isConnecting,
                        label = { Text(strings.ipFieldLabel) },
                        trailingIcon = {
                            if (ipHistory.isNotEmpty() && !isConnected) {
                                IconButton(onClick = { historyExpanded = true }) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = strings.historyDesc
                                    )
                                }
                            }
                        }
                    )

                    DropdownMenu(
                        expanded = historyExpanded,
                        onDismissRequest = { historyExpanded = false }
                    ) {
                        ipHistory.forEach { item ->
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(item, modifier = Modifier.weight(1f))
                                        if (ipHistory.size > 1) {
                                            IconButton(
                                                onClick = { onRemoveHistory(item) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = strings.deleteDesc,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                },
                                onClick = {
                                    onSelectHistory(item)
                                    historyExpanded = false
                                }
                            )
                        }
                    }
                }

                Button(
                    onClick = onConnectClick,
                    enabled = !isConnecting,
                    colors = if (isConnected) {
                        ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828))
                    } else {
                        ButtonDefaults.buttonColors()
                    }
                ) {
                    if (isConnecting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Text(if (isConnected) strings.disconnect else strings.connect)
                    }
                }
            }

            // 引擎模式切换（内置双架构 ADB 二进制 / 纯 Kotlin 协议）
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = strings.engineLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val engineChipColors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                )
                AdbEngineType.entries.forEach { type ->
                    val selected = engineType == type
                    FilterChip(
                        selected = selected,
                        enabled = !isConnected && !isConnecting,
                        onClick = { onEngineChange(type) },
                        leadingIcon = if (selected) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        label = { Text(type.label(strings), fontSize = 12.sp) },
                        colors = engineChipColors
                    )
                }
            }

            // 连接状态条
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                val dotColor = when {
                    isConnected -> Color(0xFF2E7D32)
                    isConnecting -> Color(0xFFEF6C00)
                    else -> Color(0xFF9E9E9E)
                }
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        connectedDevice != null ->
                            "${strings.statusConnectedPrefix}${connectedDevice.model} (Android ${connectedDevice.androidVersion}) · ${connectedDevice.endpoint}"
                        isConnecting -> strings.statusConnecting
                        else -> strings.statusDisconnected
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
