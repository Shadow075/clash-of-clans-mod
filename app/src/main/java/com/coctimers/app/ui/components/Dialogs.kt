package com.coctimers.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.coctimers.app.data.local.UpgradeTimerEntity
import com.coctimers.app.data.model.UpgradeCategory
import com.coctimers.app.data.model.VillageType

@Composable
fun ManualJsonImportDialog(
    onDismiss: () -> Unit,
    onImport: (String) -> Unit
) {
    var jsonText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Вставить JSON вручную") },
        text = {
            Column {
                Text("Скопируйте экспорт из Clash of Clans (Настройки → Дополнительные → Экспортировать данные) и вставьте ниже:")
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = jsonText,
                    onValueChange = { jsonText = it },
                    placeholder = { Text("{\"tag\":\"#...\",\"buildings\":[...]}") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onImport(jsonText)
                    onDismiss()
                },
                enabled = jsonText.isNotBlank()
            ) {
                Text("Импортировать")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddManualTimerDialog(
    defaultVillage: VillageType,
    onDismiss: () -> Unit,
    onConfirm: (
        name: String,
        category: UpgradeCategory,
        village: VillageType,
        currentLevel: Int?,
        days: Int,
        hours: Int,
        minutes: Int
    ) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedCategory by remember {
        mutableStateOf(
            if (defaultVillage == VillageType.BUILDER_BASE) UpgradeCategory.BUILDER_BASE
            else UpgradeCategory.BUILDER
        )
    }
    var categoryExpanded by remember { mutableStateOf(false) }
    var levelStr by remember { mutableStateOf("") }
    var daysStr by remember { mutableStateOf("0") }
    var hoursStr by remember { mutableStateOf("1") }
    var minutesStr by remember { mutableStateOf("0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новый таймер") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Название") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                ExposedDropdownMenuBox(
                    expanded = categoryExpanded,
                    onExpandedChange = { categoryExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedCategory.titleRu,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Категория") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = { categoryExpanded = false }
                    ) {
                        UpgradeCategory.entries.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.titleRu) },
                                onClick = {
                                    selectedCategory = cat
                                    categoryExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = levelStr,
                    onValueChange = { levelStr = it.filter(Char::isDigit) },
                    label = { Text("Текущий уровень (необязательно)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = daysStr,
                        onValueChange = { daysStr = it.filter(Char::isDigit) },
                        label = { Text("Дни") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = hoursStr,
                        onValueChange = { hoursStr = it.filter(Char::isDigit) },
                        label = { Text("Часы") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minutesStr,
                        onValueChange = { minutesStr = it.filter(Char::isDigit) },
                        label = { Text("Мин") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val village = if (selectedCategory == UpgradeCategory.BUILDER_BASE) {
                        VillageType.BUILDER_BASE
                    } else {
                        defaultVillage
                    }
                    onConfirm(
                        name,
                        selectedCategory,
                        village,
                        levelStr.toIntOrNull(),
                        daysStr.toIntOrNull() ?: 0,
                        hoursStr.toIntOrNull() ?: 0,
                        minutesStr.toIntOrNull() ?: 0
                    )
                    onDismiss()
                },
                enabled = name.isNotBlank()
            ) {
                Text("Добавить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}

@Composable
fun RenameTimerDialog(
    timer: UpgradeTimerEntity,
    onDismiss: () -> Unit,
    onConfirm: (newName: String, saveForDataId: Boolean) -> Unit
) {
    var name by remember(timer.id) { mutableStateOf(timer.name) }
    var saveForDataId by remember(timer.id) { mutableStateOf(timer.dataId != null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Переименовать объект") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Новое название") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (timer.dataId != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = saveForDataId,
                            onCheckedChange = { saveForDataId = it }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Запомнить для ID #${timer.dataId}")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(name, saveForDataId)
                    onDismiss()
                },
                enabled = name.isNotBlank()
            ) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}
