package com.goodscollecting.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.goodscollecting.app.model.BackupImportMode
import com.goodscollecting.app.ui.theme.CardGameColors

@Composable
fun BackupDialog(
    onDismiss: () -> Unit,
    onExportClick: () -> Unit,
    onImportClick: (BackupImportMode) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardGameColors.CardSurface,
        titleContentColor = CardGameColors.IvoryText,
        textContentColor = CardGameColors.SlateText,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = "金库档案 · 备份与恢复",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "GoodsCollecting 完全离线运行、不联网上传。定期导出 JSON 备份文件，换机或重装都不会丢失心愿与达成记录。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CardGameColors.SlateText
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CardGameColors.CardInnerWell,
                    border = BorderStroke(1.dp, CardGameColors.FrameHairline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onExportClick,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CardGameColors.SovereignGold,
                                contentColor = Color(0xFF1D1302)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("导出 JSON 备份文件", style = MaterialTheme.typography.labelLarge)
                        }

                        OutlinedButton(
                            onClick = { onImportClick(BackupImportMode.MERGE) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CardGameColors.EmeraldEnergy.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "合并导入备份（保留现有）",
                                style = MaterialTheme.typography.labelLarge,
                                color = CardGameColors.EmeraldEnergy
                            )
                        }

                        OutlinedButton(
                            onClick = { onImportClick(BackupImportMode.REPLACE) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CardGameColors.CrimsonDanger.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "覆盖恢复备份（清空后还原）",
                                style = MaterialTheme.typography.labelLarge,
                                color = CardGameColors.CrimsonDanger
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("关闭", color = CardGameColors.SlateText)
            }
        }
    )
}
