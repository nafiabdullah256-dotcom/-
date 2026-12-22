package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import com.example.R
import com.example.model.AppLanguage
import com.example.model.ProfileFormError
import com.example.model.ProfileFormState
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.profile
import com.example.ui.theme.EmeraldPrimary

private val SuggestedBusinessTypes = listOf(
    "মুদি দোকান" to "Retail Shop",
    "পাইকারি ব্যবসা" to "Wholesale",
    "অনলাইন শপ" to "Online Shop",
    "ফার্মেসি" to "Pharmacy",
    "রেস্টুরেন্ট" to "Restaurant",
    "সেবা / সার্ভিস" to "Service"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileEditSheet(
    formState: ProfileFormState,
    onPersonalNameChange: (String) -> Unit,
    onBusinessTypeChange: (String) -> Unit,
    onBusinessNameChange: (String) -> Unit,
    onBusinessAddressChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = EmeraldPrimary,
        focusedLabelColor = EmeraldPrimary,
        cursorColor = EmeraldPrimary
    )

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
                    text = strings.profile.editProfileTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("profile_edit_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(id = R.string.cd_close)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Personal Name (Required, Unicode Bengali & English)
            OutlinedTextField(
                value = formState.personalName,
                onValueChange = onPersonalNameChange,
                label = { Text(strings.profile.profilePersonalNameLabel) },
                placeholder = { Text(strings.profile.profilePersonalNamePlaceholder) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.PersonOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                isError = formState.personalNameError != null,
                supportingText = formState.personalNameError?.let { err ->
                    {
                        Text(
                            when (err) {
                                ProfileFormError.PERSONAL_NAME_REQUIRED -> strings.profile.errorPersonalNameRequired
                            }
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Next
                ),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_personal_name_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Business Type (Editable Unicode text + quick bilingual suggestions)
            OutlinedTextField(
                value = formState.businessType,
                onValueChange = onBusinessTypeChange,
                label = { Text(strings.profile.profileBusinessTypeLabel) },
                placeholder = { Text(strings.profile.profileBusinessTypePlaceholder) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Category,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Next
                ),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_business_type_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SuggestedBusinessTypes) { (bn, en) ->
                    val label = if (language == AppLanguage.BN) bn else en
                    val selected = formState.businessType.trim().equals(label, ignoreCase = true)
                    FilterChip(
                        selected = selected,
                        onClick = { onBusinessTypeChange(label) },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldPrimary.copy(alpha = 0.14f),
                            selectedLabelColor = EmeraldPrimary
                        ),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.testTag("profile_type_chip_${en.lowercase().replace(" ", "_")}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Business Name (Unicode Bengali & English)
            OutlinedTextField(
                value = formState.businessName,
                onValueChange = onBusinessNameChange,
                label = { Text(strings.profile.profileBusinessNameLabel) },
                placeholder = { Text(strings.profile.profileBusinessNamePlaceholder) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Business,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Next
                ),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_business_name_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Business Address (Unicode Bengali & English, multiline)
            OutlinedTextField(
                value = formState.businessAddress,
                onValueChange = onBusinessAddressChange,
                label = { Text(strings.profile.profileBusinessAddressLabel) },
                placeholder = { Text(strings.profile.profileBusinessAddressPlaceholder) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                maxLines = 2,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_business_address_input")
            )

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
                        .testTag("profile_edit_cancel_button")
                ) {
                    Text(strings.cancelAction)
                }

                Button(
                    onClick = onSave,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(0.6f)
                        .height(52.dp)
                        .testTag("profile_edit_save_button")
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
}
