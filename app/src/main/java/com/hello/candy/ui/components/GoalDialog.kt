/**
 * GoalDialog.kt
 *
 * Dialog for adjusting the daily step goal.
 */
package com.hello.candy.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hello.candy.R
import com.hello.candy.ui.utils.HapticHelper

@Composable
fun GoalDialog(currentGoal: Int, onDismiss: () -> Unit, onConfirm: (Int, Int) -> Unit) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var goalValue by remember { mutableIntStateOf(currentGoal) }
    var testStepsText by remember { mutableStateOf("0") }
    var isEditingManually by remember { mutableStateOf(false) }
    var manualGoalText by remember { mutableStateOf(goalValue.toString()) }

    val titleText = stringResource(R.string.adjust_goal)
    val subtitleText = stringResource(R.string.set_goal)
    val addTestText = stringResource(R.string.add_steps_test)
    val saveText = stringResource(R.string.save)
    val cancelText = stringResource(R.string.cancel)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(titleText, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    FilledTonalIconButton(
                        onClick = {
                            HapticHelper.performButtonHaptic(context, haptic)
                            goalValue = (goalValue - 500).coerceAtLeast(500)
                            manualGoalText = goalValue.toString()
                        },
                        modifier = Modifier.size(48.dp),
                        shape = CircleShape
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Decrease")
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                            .clickable {
                                HapticHelper.performButtonHaptic(context, haptic)
                                isEditingManually = true
                                manualGoalText = goalValue.toString()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isEditingManually) {
                            BasicTextField(
                                value = manualGoalText,
                                onValueChange = {
                                    if (it.length <= 5) {
                                        manualGoalText = it
                                        it.toIntOrNull()?.let { newVal ->
                                            goalValue = newVal.coerceIn(1, 99999)
                                        }
                                    }
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                textStyle = MaterialTheme.typography.displayMedium.copy(
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Black
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary)
                            )
                        } else {
                            Text(
                                text = "$goalValue",
                                style = MaterialTheme.typography.displayMedium,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    FilledTonalIconButton(
                        onClick = {
                            HapticHelper.performButtonHaptic(context, haptic)
                            goalValue = (goalValue + 500).coerceAtMost(99999)
                            manualGoalText = goalValue.toString()
                        },
                        modifier = Modifier.size(48.dp),
                        shape = CircleShape
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Increase")
                    }
                }

                if (com.hello.candy.BuildConfig.DEBUG) {
                    Spacer(modifier = Modifier.height(24.dp))

                    OutlinedTextField(
                        value = testStepsText,
                        onValueChange = {
                            if (it.isEmpty() || it == "-" || it.toIntOrNull() != null) {
                                testStepsText = it
                            }
                        },
                        label = { Text(addTestText, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        textStyle = LocalTextStyle.current.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    HapticHelper.performButtonHaptic(context, haptic)
                    onConfirm(goalValue.coerceIn(500, 99999), testStepsText.toIntOrNull() ?: 0)
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(saveText, fontWeight = FontWeight.Black)
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    HapticHelper.performButtonHaptic(context, haptic)
                    onDismiss()
                }
            ) {
                Text(cancelText, fontWeight = FontWeight.Black)
            }
        },
        shape = RoundedCornerShape(28.dp)
    )
}
