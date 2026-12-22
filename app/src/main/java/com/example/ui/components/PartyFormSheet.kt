package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.R
import com.example.domain.CurrencyUtils
import com.example.model.PartyFormError
import com.example.model.PartyFormState
import com.example.model.PartyType
import com.example.ui.localization.AppStrings
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.DuesAmber
import com.example.ui.theme.EmeraldPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartyFormSheet(
    formState: PartyFormState,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onOpeningBalanceChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    onOpeningDueDateChange: (Long?) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDueDatePicker by remember { mutableStateOf(false) }
    val isEditing = formState.editingPartyId != null
    val isCustomer = formState.type == PartyType.CUSTOMER
    val accentColor = if (isCustomer) EmeraldPrimary else DuesAmber

    val title = when {
        isEditing && isCustomer -> strings.editCustomerTitle
        isEditing && !isCustomer -> strings.editSupplierTitle
        isCustomer -> strings.addCustomerAction
        else -> strings.addSupplierAction
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("party_form_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(id = R.string.cd_close)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = formState.name,
                onValueChange = onNameChange,
                label = { Text(strings.partyNameLabel) },
                placeholder = { Text(strings.partyNamePlaceholder) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.PersonOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                isError = formState.nameError != null,
                supportingText = formState.nameError?.let { err ->
                    { Text(partyFormErrorMessage(err, strings)) }
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Next
                ),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentColor,
                    focusedLabelColor = accentColor,
                    cursorColor = accentColor
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("party_form_name_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = formState.phone,
                onValueChange = onPhoneChange,
                label = { Text(strings.partyPhoneLabel) },
                placeholder = { Text(strings.partyPhonePlaceholder) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Phone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                isError = formState.phoneError != null,
                supportingText = formState.phoneError?.let { err ->
                    { Text(partyFormErrorMessage(err, strings)) }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentColor,
                    focusedLabelColor = accentColor,
                    cursorColor = accentColor
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("party_form_phone_input")
            )

            if (!isEditing) {
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = formState.openingBalanceInput,
                    onValueChange = onOpeningBalanceChange,
                    label = {
                        Text(if (isCustomer) strings.openingDueLabel else strings.openingPayableLabel)
                    },
                    placeholder = { Text(strings.openingBalancePlaceholder) },
                    prefix = {
                        Text(
                            text = "৳ ",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                    },
                    isError = formState.openingBalanceError != null,
                    supportingText = formState.openingBalanceError?.let { err ->
                        { Text(partyFormErrorMessage(err, strings)) }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accentColor,
                        focusedLabelColor = accentColor,
                        cursorColor = accentColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("party_form_opening_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("party_form_due_date_field")
                        .clickable { showDueDatePicker = true },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = strings.dueDateOptionalLabel,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.dueDateOptionalLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formState.openingDueDateEpochMillis?.let {
                                    CurrencyUtils.formatDateLabel(it, language)
                                } ?: strings.dueDateNotSet,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        if (formState.openingDueDateEpochMillis != null) {
                            IconButton(
                                onClick = { onOpeningDueDateChange(null) },
                                modifier = Modifier.testTag("party_form_clear_due_date")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = strings.clearDueDateLabel,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(0.4f)
                        .height(52.dp)
                        .testTag("party_form_cancel_button")
                ) {
                    Text(strings.cancelAction)
                }

                Button(
                    onClick = onSave,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(0.6f)
                        .height(52.dp)
                        .testTag("party_form_save_button")
                ) {
                    Text(
                        text = strings.saveAction,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showDueDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = formState.openingDueDateEpochMillis ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDueDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        onOpeningDueDateChange(pickerState.selectedDateMillis)
                        showDueDatePicker = false
                    }
                ) {
                    Text(strings.saveAction)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDueDatePicker = false }) {
                    Text(strings.cancelAction)
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

fun partyFormErrorMessage(error: PartyFormError, strings: AppStrings): String = when (error) {
    PartyFormError.NAME_REQUIRED -> strings.errorNameRequired
    PartyFormError.PHONE_REQUIRED -> strings.errorPhoneRequired
    PartyFormError.PHONE_INVALID -> strings.errorPhoneInvalid
    PartyFormError.OPENING_BALANCE_INVALID -> strings.errorOpeningBalanceInvalid
    PartyFormError.AMOUNT_REQUIRED -> strings.errorAmountRequired
    PartyFormError.AMOUNT_INVALID -> strings.errorAmountInvalid
    PartyFormError.AMOUNT_EXCEEDS_DUE -> strings.errorAmountExceedsDue
    PartyFormError.DATE_INVALID -> strings.errorDateInvalid
}
