package com.coctimers.app.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.coctimers.app.data.local.UpgradeTimerEntity
import com.coctimers.app.data.model.VillageType
import com.coctimers.app.ui.components.AddManualTimerDialog
import com.coctimers.app.ui.components.ManualJsonImportDialog
import com.coctimers.app.ui.components.RenameTimerDialog
import com.coctimers.app.ui.components.TimerCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: MainViewModel,
    onReadClipboard: () -> String?
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showManualJsonDialog by remember { mutableStateOf(false) }
    var showAddTimerDialog by remember { mutableStateOf(false) }
    var renamingTimer by remember { mutableStateOf<UpgradeTimerEntity?>(null) }
    var profileMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "CoC Timers",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = state.activeProfile?.tag ?: "#MAIN",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                actions = {
                    if (state.selectedVillage == VillageType.HOME) {
                        IconButton(onClick = { viewModel.applyBuilderPotionToAll() }) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = "Зелье строителя для всех",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Box {
                        IconButton(onClick = { profileMenuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "Профили"
                            )
                        }
                        DropdownMenu(
                            expanded = profileMenuExpanded,
                            onDismissRequest = { profileMenuExpanded = false }
                        ) {
                            state.profiles.forEach { profile ->
                                DropdownMenuItem(
                                    text = {
                                        val marker = if (profile.isActive) "✓ " else ""
                                        Text("$marker${profile.tag} (${profile.totalBuilders} стр.)")
                                    },
                                    onClick = {
                                        profileMenuExpanded = false
                                        viewModel.switchProfile(profile.tag)
                                    }
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddTimerDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Добавить таймер")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Button(
                    onClick = {
                        val clip = onReadClipboard()
                        if (clip.isNullOrBlank()) {
                            showManualJsonDialog = true
                        } else {
                            viewModel.importJson(clip)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.ContentPaste, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Вставить из буфера")
                }

                OutlinedButton(
                    onClick = { showManualJsonDialog = true },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.EditNote, contentDescription = "Ввод JSON")
                }
            }

            SummaryBanner(
                busyBuilders = state.busyBuildersCount,
                totalBuilders = state.totalBuildersCount,
                isLabBusy = state.isLabBusy,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            TabRow(
                selectedTabIndex = state.selectedVillage.ordinal,
                containerColor = MaterialTheme.colorScheme.background
            ) {
                VillageType.entries.forEach { village ->
                    Tab(
                        selected = state.selectedVillage == village,
                        onClick = { viewModel.selectVillage(village) },
                        text = { Text(village.titleRu) }
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                TimerFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = state.selectedFilter == filter,
                        onClick = { viewModel.selectFilter(filter) },
                        label = { Text(filter.label) }
                    )
                }
            }

            if (state.activeTimers.isEmpty() && state.completedTimers.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp)
                ) {
                    Text(
                        text = "Нет активных улучшений.\nСкопируйте JSON из Clash of Clans и нажмите «Вставить из буфера» или добавьте таймер кнопкой +.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = 88.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.activeTimers, key = { it.id }) { timer ->
                        TimerCard(
                            timer = timer,
                            nowMillis = state.nowMillis,
                            onSubtractHour = { viewModel.subtractOneHour(timer.id) },
                            onApplyPotion = { viewModel.applyBuilderPotionSingle(timer.id) },
                            onCompleteNow = { viewModel.completeNow(timer.id) },
                            onDelete = { viewModel.deleteTimer(timer.id) },
                            onRenameClick = { renamingTimer = timer }
                        )
                    }

                    if (state.completedTimers.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Завершённые (${state.completedTimers.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        items(state.completedTimers, key = { it.id }) { timer ->
                            TimerCard(
                                timer = timer,
                                nowMillis = state.nowMillis,
                                onSubtractHour = {},
                                onApplyPotion = {},
                                onCompleteNow = {},
                                onDelete = { viewModel.deleteTimer(timer.id) },
                                onRenameClick = { renamingTimer = timer }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showManualJsonDialog) {
        ManualJsonImportDialog(
            onDismiss = { showManualJsonDialog = false },
            onImport = { viewModel.importJson(it) }
        )
    }

    if (showAddTimerDialog) {
        AddManualTimerDialog(
            defaultVillage = state.selectedVillage,
            onDismiss = { showAddTimerDialog = false },
            onConfirm = { name, category, village, lvl, d, h, m ->
                viewModel.addManualTimer(name, category, village, lvl, d, h, m)
            }
        )
    }

    renamingTimer?.let { target ->
        RenameTimerDialog(
            timer = target,
            onDismiss = { renamingTimer = null },
            onConfirm = { newName, saveForDataId ->
                viewModel.renameTimer(target.id, newName, saveForDataId)
            }
        )
    }
}

@Composable
private fun SummaryBanner(
    busyBuilders: Int,
    totalBuilders: Int,
    isLabBusy: Boolean,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = "Строители: $busyBuilders/$totalBuilders",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = if (isLabBusy) "Лаборатория: занята" else "Лаборатория: свободна",
                style = MaterialTheme.typography.labelLarge,
                color = if (isLabBusy) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
