package com.box.adbtool.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.box.adbtool.data.BuiltinCommands
import com.box.adbtool.ui.components.BuiltinCommandDialog
import com.box.adbtool.ui.components.ConnectionBar
import com.box.adbtool.ui.components.UninstallAppDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoxAdbApp(viewModel: MainViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()
    val outerScrollState = rememberScrollState()
    val strings = remember(state.language) { stringsFor(state.language) }

    val apkPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.installApkFromUri(uri)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.shareEvents.collect { intent ->
            context.startActivity(intent)
        }
    }

    val filteredLogs = remember(state.logs, state.logFilter) {
        val filter = state.logFilter.trim()
        if (filter.isEmpty()) state.logs
        else state.logs.filter { it.contains(filter, ignoreCase = true) }
    }

    LaunchedEffect(filteredLogs.size, state.autoScroll) {
        if (state.autoScroll && filteredLogs.isNotEmpty()) {
            listState.scrollToItem(filteredLogs.size - 1)
        }
    }

    // 连接成功后自动将顶部 IP/ADB 配置区上滑收起，断开时再滚回顶部
    LaunchedEffect(state.isConnected) {
        if (state.isConnected) {
            outerScrollState.animateScrollTo(outerScrollState.maxValue)
        } else {
            outerScrollState.animateScrollTo(0)
        }
    }

    CompositionLocalProvider(
        LocalStrings provides strings,
        LocalLanguage provides state.language
    ) {
    Scaffold(
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(38.dp)
                        .padding(start = 12.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val titleText = state.connectedDevice?.let {
                        "${strings.appTitle} · ${it.model} (${it.endpoint})"
                    } ?: strings.appTitle
                    Text(
                        text = titleText,
                        fontSize = 15.sp,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .weight(1f)
                            .basicMarquee(
                                iterations = Int.MAX_VALUE,
                                initialDelayMillis = 1200,
                                repeatDelayMillis = 1500
                            )
                    )
                    androidx.compose.material3.TextButton(
                        onClick = viewModel::toggleLanguage,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text(strings.langToggleLabel, fontSize = 13.sp)
                    }
                }
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val workspaceHeight = maxHeight

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(outerScrollState)
                    .padding(horizontal = 10.dp)
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                // 1. 顶部连接配置区（可向上划出屏幕）
                ConnectionBar(
                    ipInput = state.ipInput,
                    ipHistory = state.ipHistory,
                    engineType = state.engineType,
                    isConnecting = state.isConnecting,
                    connectedDevice = state.connectedDevice,
                    onIpChange = viewModel::onIpInputChanged,
                    onEngineChange = viewModel::onEngineChanged,
                    onSelectHistory = viewModel::onSelectHistoryIp,
                    onRemoveHistory = viewModel::onRemoveHistoryIp,
                    onConnectClick = viewModel::connectOrDisconnect
                )

                Spacer(modifier = Modifier.height(8.dp))

                // 2. 核心操作与终端日志区（占满整屏高度，划掉顶部配置区后全屏专注看日志与操作）
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(workspaceHeight)
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // 核心功能按钮行：内置命令 / 安装APK / 卸载App
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { viewModel.setBuiltinDialogVisible(true) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Menu, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(strings.btnBuiltinCmds, fontSize = 13.sp, maxLines = 1)
                        }

                        FilledTonalButton(
                            onClick = {
                                apkPickerLauncher.launch(
                                    arrayOf("application/vnd.android.package-archive", "*/*")
                                )
                            },
                            enabled = state.isConnected && !state.isInstallingApk,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                        ) {
                            if (state.isInstallingApk) {
                                CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(strings.btnInstallApk, fontSize = 13.sp, maxLines = 1)
                        }

                        FilledTonalButton(
                            onClick = viewModel::openUninstallDialog,
                            enabled = state.isConnected,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(strings.btnUninstallApp, fontSize = 13.sp, maxLines = 1)
                        }
                    }

                    // 一排横向快捷按钮
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BuiltinCommands.quickShortcuts.forEach { preset ->
                            AssistChip(
                                onClick = {
                                    viewModel.onCommandInputChanged(preset.command)
                                    if (state.isConnected) {
                                        viewModel.runCommand(preset.command)
                                    } else {
                                        Toast.makeText(context, strings.toastFilledConnectFirst, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                label = { Text(preset.localizedTitle(state.language), fontSize = 12.sp) }
                            )
                        }
                    }

                    // 命令输入与执行/停止按钮（等高 40dp 对齐）
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CompactInputField(
                            value = state.commandInput,
                            onValueChange = viewModel::onCommandInputChanged,
                            placeholder = strings.cmdPlaceholder,
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (state.isConnected && !state.isRunningCommand) {
                                        viewModel.runCommand()
                                    }
                                }
                            )
                        )

                        if (state.isRunningCommand) {
                            Button(
                                onClick = viewModel::stopCommand,
                                modifier = Modifier.height(40.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828))
                            ) {
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.btnStop, fontSize = 14.sp)
                            }
                        } else {
                            Button(
                                onClick = { viewModel.runCommand() },
                                enabled = state.isConnected,
                                modifier = Modifier.height(40.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.btnRun, fontSize = 14.sp)
                            }
                        }
                    }

                    // 日志工具栏（过滤框等高 40dp 对齐）
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        CompactInputField(
                            value = state.logFilter,
                            onValueChange = viewModel::onLogFilterChanged,
                            placeholder = strings.filterPlaceholder,
                            modifier = Modifier.weight(1f)
                        )

                        IconButton(
                            onClick = viewModel::onToggleAutoScroll,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = strings.autoScrollDesc,
                                tint = if (state.autoScroll) MaterialTheme.colorScheme.primary else Color.Gray
                            )
                        }
                        androidx.compose.material3.TextButton(
                            onClick = {
                                val text = viewModel.getFilteredLogsText()
                                if (text.isNotEmpty()) {
                                    clipboard.setText(AnnotatedString(text))
                                    Toast.makeText(context, strings.toastCopiedLines(filteredLogs.size), Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.height(36.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                        ) {
                            Text(strings.btnCopy, fontSize = 12.sp)
                        }
                        IconButton(
                            onClick = viewModel::exportLogsToTxt,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = strings.exportDesc)
                        }
                        IconButton(
                            onClick = viewModel::onClearLogs,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = strings.clearDesc)
                        }
                    }

                    // 终端日志输出区
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF10141A))
                            .padding(8.dp)
                    ) {
                        if (filteredLogs.isEmpty()) {
                            Text(
                                text = strings.noOutput,
                                color = Color(0xFF78909C),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        } else {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                itemsIndexed(filteredLogs) { _, line ->
                                    val lineColor = when {
                                        line.startsWith("$ ") -> Color(0xFF64B5F6)
                                        line.startsWith("[连接成功]") || line.startsWith("[安装成功]") || line.startsWith("[卸载成功]") ->
                                            Color(0xFF81C784)
                                        line.startsWith("[错误]") || line.startsWith("[连接失败]") || line.startsWith("[安装失败]") || line.startsWith("[卸载失败]") ||
                                            line.contains(" E/") || line.contains(" E ") ->
                                            Color(0xFFEF9A9A)
                                        line.contains(" W/") || line.contains(" W ") ->
                                            Color(0xFFFFE082)
                                        line.startsWith("[") -> Color(0xFFB0BEC5)
                                        else -> Color(0xFFE0E6ED)
                                    }
                                    Text(
                                        text = line,
                                        color = lineColor,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.5.sp,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.showBuiltinDialog) {
        BuiltinCommandDialog(
            onDismiss = { viewModel.setBuiltinDialogVisible(false) },
            onSelectCommand = { preset ->
                viewModel.setBuiltinDialogVisible(false)
                viewModel.onCommandInputChanged(preset.command)
                if (state.isConnected) {
                    viewModel.runCommand(preset.command)
                } else {
                    Toast.makeText(context, strings.toastFilledConnectFirst, Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    if (state.showUninstallDialog) {
        UninstallAppDialog(
            apps = state.installedApps,
            isLoading = state.isLoadingApps,
            isUninstalling = state.isUninstalling,
            searchQuery = state.appSearchQuery,
            showSystemApps = state.showSystemApps,
            onSearchChange = viewModel::onAppSearchChanged,
            onToggleShowSystem = viewModel::onToggleShowSystemApps,
            onRefresh = viewModel::refreshInstalledApps,
            onUninstall = viewModel::uninstallPackage,
            onDismiss = viewModel::closeUninstallDialog
        )
    }
    }
}

@Composable
private fun CompactInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val borderColor = MaterialTheme.colorScheme.outline
    val textColor = MaterialTheme.colorScheme.onSurface
    val placeholderColor = MaterialTheme.colorScheme.onSurfaceVariant

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TextStyle(
            color = textColor,
            fontSize = 13.5.sp
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        modifier = modifier
            .height(40.dp)
            .border(1.dp, borderColor, RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp),
        decorationBox = { innerTextField ->
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = placeholderColor,
                        fontSize = 13.sp,
                        maxLines = 1
                    )
                }
                innerTextField()
            }
        }
    )
}
