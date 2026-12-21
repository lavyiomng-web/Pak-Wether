package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.TemperatureUnit
import com.example.data.model.WindUnit
import com.example.ui.theme.AqiUnhealthy
import com.example.ui.theme.CrescentAmber
import com.example.ui.theme.DeepSkySurface
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.IvoryPrimary
import com.example.ui.theme.MargallaEmerald
import com.example.ui.theme.MistSecondary
import com.example.ui.theme.NightCanvas
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateTertiary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreferencesSheet(
    userDisplayName: String?,
    userEmail: String?,
    temperatureUnit: TemperatureUnit,
    windUnit: WindUnit,
    onSelectTemperatureUnit: (TemperatureUnit) -> Unit,
    onSelectWindUnit: (WindUnit) -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeepSkySurface,
        contentColor = IvoryPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium.copy(color = IvoryPrimary)
                )
                Text(
                    text = "Synced with your Firebase account",
                    style = MaterialTheme.typography.bodyMedium.copy(color = MistSecondary)
                )
            }

            // Account card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SlateSurface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, GlassStroke)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountCircle,
                        contentDescription = null,
                        tint = CrescentAmber,
                        modifier = Modifier.size(36.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = userDisplayName?.takeIf { it.isNotBlank() } ?: "Google Account",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = IvoryPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        if (!userEmail.isNullOrBlank()) {
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodySmall.copy(color = MistSecondary)
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.CloudDone,
                        contentDescription = "Cloud sync active",
                        tint = MargallaEmerald,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.temp_unit_label),
                    style = MaterialTheme.typography.titleSmall.copy(color = MistSecondary)
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    TemperatureUnit.entries.forEachIndexed { idx, unit ->
                        SegmentedButton(
                            selected = temperatureUnit == unit,
                            onClick = { onSelectTemperatureUnit(unit) },
                            shape = SegmentedButtonDefaults.itemShape(idx, TemperatureUnit.entries.size),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = CrescentAmber,
                                activeContentColor = NightCanvas,
                                inactiveContainerColor = SlateSurface,
                                inactiveContentColor = IvoryPrimary,
                                activeBorderColor = CrescentAmber,
                                inactiveBorderColor = GlassStroke
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("unit_temp_${unit.name.lowercase()}")
                        ) {
                            Text(text = unit.label, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.wind_unit_label),
                    style = MaterialTheme.typography.titleSmall.copy(color = MistSecondary)
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    WindUnit.entries.forEachIndexed { idx, unit ->
                        SegmentedButton(
                            selected = windUnit == unit,
                            onClick = { onSelectWindUnit(unit) },
                            shape = SegmentedButtonDefaults.itemShape(idx, WindUnit.entries.size),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = CrescentAmber,
                                activeContentColor = NightCanvas,
                                inactiveContainerColor = SlateSurface,
                                inactiveContentColor = IvoryPrimary,
                                activeBorderColor = CrescentAmber,
                                inactiveBorderColor = GlassStroke
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("unit_wind_${unit.name.lowercase()}")
                        ) {
                            Text(text = unit.label, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onSignOut()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sign_out_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, AqiUnhealthy.copy(alpha = 0.55f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AqiUnhealthy)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(text = "Sign out", fontWeight = FontWeight.SemiBold)
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SlateSurface.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, GlassStroke.copy(alpha = 0.16f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.data_source_footer),
                        style = MaterialTheme.typography.bodySmall.copy(color = SlateTertiary)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
