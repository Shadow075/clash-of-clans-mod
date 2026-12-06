package com.coctimers.app.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.coctimers.app.data.local.UpgradeTimerEntity
import com.coctimers.app.data.model.UpgradeCategory
import com.coctimers.app.ui.theme.ColorBuilder
import com.coctimers.app.ui.theme.ColorBuilderBase
import com.coctimers.app.ui.theme.ColorHero
import com.coctimers.app.ui.theme.ColorLab
import com.coctimers.app.ui.theme.ColorPet
import com.coctimers.app.util.TimeFormatters

@Composable
fun TimerCard(
    timer: UpgradeTimerEntity,
    nowMillis: Long,
    onSubtractHour: () -> Unit,
    onApplyPotion: () -> Unit,
    onCompleteNow: () -> Unit,
    onDelete: () -> Unit,
    onRenameClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val remainingMillis = (timer.endTimestampMillis - nowMillis).coerceAtLeast(0L)
    val isFinished = timer.isCompleted || remainingMillis == 0L
    val totalMillis = (timer.totalDurationSeconds * 1000L).coerceAtLeast(1L)
    val progress = if (isFinished) {
        1f
    } else {
        (1f - remainingMillis.toFloat() / totalMillis.toFloat()).coerceIn(0f, 1f)
    }

    val categoryColor = categoryColor(timer.category)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(categoryColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                val levelText = if (timer.currentLevel != null && timer.targetLevel != null) {
                    ": ур. ${timer.currentLevel} → ${timer.targetLevel}"
                } else ""
                Text(
                    text = "${timer.name}$levelText",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onRenameClick,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Переименовать",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = timer.category.titleRu,
                    style = MaterialTheme.typography.labelMedium,
                    color = categoryColor
                )
                Text(
                    text = if (isFinished) {
                        "Завершено"
                    } else {
                        "Финиш: ${TimeFormatters.formatCompletionTime(timer.endTimestampMillis, nowMillis)}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = TimeFormatters.formatCountdown(remainingMillis),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isFinished) Color(0xFF4CAF50) else MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (isFinished) Color(0xFF4CAF50) else categoryColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (!isFinished) {
                    OutlinedButton(
                        onClick = onSubtractHour,
                        modifier = Modifier.height(34.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                    ) {
                        Text("-1ч", style = MaterialTheme.typography.labelMedium)
                    }
                    FilledTonalButton(
                        onClick = onApplyPotion,
                        modifier = Modifier.height(34.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                    ) {
                        Text("Зелье (-9ч)", style = MaterialTheme.typography.labelMedium)
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    IconButton(
                        onClick = onCompleteNow,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Завершить сейчас",
                            tint = Color(0xFF4CAF50)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Удалить",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

private fun categoryColor(category: UpgradeCategory): Color = when (category) {
    UpgradeCategory.BUILDER -> ColorBuilder
    UpgradeCategory.LAB -> ColorLab
    UpgradeCategory.HERO -> ColorHero
    UpgradeCategory.PET -> ColorPet
    UpgradeCategory.BUILDER_BASE -> ColorBuilderBase
    UpgradeCategory.FORGE -> ColorBuilder
}
