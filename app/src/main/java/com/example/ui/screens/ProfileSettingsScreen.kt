package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import com.example.R
import com.example.data.cloud.CloudSyncState
import com.example.model.AppLanguage
import com.example.model.AppMode
import com.example.model.DefaultAvatar
import com.example.model.ProfileFieldType
import com.example.model.UserProfile
import com.example.ui.components.CloudAccountCard
import com.example.ui.components.HisabLogoBadge
import com.example.ui.components.ProfileAvatar
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.profile
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseRose

private val DirectSuggestedBusinessTypes = listOf(
    "মুদি দোকান" to "Retail Shop",
    "পাইকারি ব্যবসা" to "Wholesale",
    "অনলাইন শপ" to "Online Shop",
    "ফার্মেসি" to "Pharmacy",
    "রেস্টুরেন্ট" to "Restaurant",
    "সেবা / সার্ভিস" to "Service"
)

@Composable
fun ProfileSettingsScreen(
    language: AppLanguage,
    selectedMode: AppMode,
    userProfile: UserProfile,
    onLanguageSelected: (AppLanguage) -> Unit,
    onModeSelected: (AppMode) -> Unit,
    onEditProfile: () -> Unit,
    onProfileImagePicked: (Uri) -> Unit,
    onRemoveProfileImage: () -> Unit,
    onSelectDefaultAvatar: (DefaultAvatar) -> Unit = {},
    onUpdateProfileField: (ProfileFieldType, String) -> Unit = { _, _ -> },
    onReturnToWelcome: () -> Unit,
    cloudSyncState: CloudSyncState = CloudSyncState(),
    onGoogleSignInClick: () -> Unit = {},
    onGoogleSignOutClick: () -> Unit = {},
    onSyncNowClick: () -> Unit = {},
    onMergeAccountClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var showPhotoOptionsDialog by remember { mutableStateOf(false) }
    var editingField by remember { mutableStateOf<ProfileFieldType?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onProfileImagePicked(uri)
        }
    }

    val displayName = userProfile.personalName.ifBlank { strings.profile.profileSetupPromptTitle }
    val hasPhoto = !userProfile.profileImagePath.isNullOrBlank()
    val hasDetails = userProfile.personalName.isNotBlank() ||
        userProfile.businessType.isNotBlank() ||
        userProfile.businessName.isNotBlank() ||
        userProfile.businessAddress.isNotBlank()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("profile_settings_list"),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = strings.profileTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Profile Header Card (Persistent Room Profile + Native Photo Picker)
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { showPhotoOptionsDialog = true }
                                    .testTag("profile_avatar_button"),
                                contentAlignment = Alignment.BottomEnd
                            ) {
                                ProfileAvatar(
                                    imagePath = userProfile.profileImagePath,
                                    displayName = userProfile.personalName,
                                    defaultAvatar = userProfile.defaultAvatar,
                                    size = 76.dp
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = EmeraldPrimary,
                                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface),
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.CameraAlt,
                                            contentDescription = strings.profile.profileChangePhotoAction,
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("profile_display_name")
                                )
                                if (userProfile.businessName.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = userProfile.businessName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("profile_display_business_name")
                                    )
                                }
                                if (userProfile.businessType.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = userProfile.businessType,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("profile_display_business_type")
                                    )
                                } else if (!hasDetails) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = strings.profile.profileSetupPromptSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (userProfile.businessAddress.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocationOn,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = userProfile.businessAddress,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.testTag("profile_display_business_address")
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onEditProfile,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldPrimary,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("edit_profile_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.profile.editProfileAction,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = { showPhotoOptionsDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("change_photo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoLibrary,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.profile.profileChangePhotoAction,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Default Muslim Avatar selector (never assumes gender)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = strings.profile.avatarSectionTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                DefaultAvatarOptionCard(
                                    avatarResId = R.drawable.img_avatar_muslim_male,
                                    label = strings.profile.avatarMaleLabel,
                                    isSelected = userProfile.defaultAvatar == DefaultAvatar.MALE,
                                    onClick = { onSelectDefaultAvatar(DefaultAvatar.MALE) },
                                    testTag = "default_avatar_male_option",
                                    modifier = Modifier.weight(1f)
                                )
                                DefaultAvatarOptionCard(
                                    avatarResId = R.drawable.img_avatar_muslim_female,
                                    label = strings.profile.avatarFemaleLabel,
                                    isSelected = userProfile.defaultAvatar == DefaultAvatar.FEMALE,
                                    onClick = { onSelectDefaultAvatar(DefaultAvatar.FEMALE) },
                                    testTag = "default_avatar_female_option",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (hasPhoto) {
                                Text(
                                    text = strings.profile.avatarPhotoActiveHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.testTag("avatar_photo_active_hint")
                                )
                            }
                        }
                    }
                }
            }

            // Cloud Account & Sync Card (Google Sign-In + Guest Mode preservation)
            item {
                CloudAccountCard(
                    cloudState = cloudSyncState,
                    onSignInClick = onGoogleSignInClick,
                    onSyncNowClick = onSyncNowClick,
                    onSignOutClick = onGoogleSignOutClick,
                    onMergeMismatchClick = onMergeAccountClick
                )
            }

            // Personal & Business Details Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = strings.profile.profileDetailsCardTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        EditableProfileFieldRow(
                            icon = Icons.Rounded.PersonOutline,
                            title = strings.profile.profilePersonalNameLabel.replace(" *", ""),
                            value = userProfile.personalName.ifBlank { strings.profile.profileNotSetLabel },
                            isPlaceholder = userProfile.personalName.isBlank(),
                            editContentDescription = strings.profile.profilePersonalNameLabel.replace(" *", ""),
                            rowTestTag = "profile_field_personal_name",
                            editButtonTestTag = "profile_field_edit_personal_name",
                            onEdit = { editingField = ProfileFieldType.PERSONAL_NAME }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        EditableProfileFieldRow(
                            icon = Icons.Rounded.Category,
                            title = strings.profile.profileBusinessTypeLabel,
                            value = userProfile.businessType.ifBlank { strings.profile.profileNotSetLabel },
                            isPlaceholder = userProfile.businessType.isBlank(),
                            editContentDescription = strings.profile.profileBusinessTypeLabel,
                            rowTestTag = "profile_field_business_type",
                            editButtonTestTag = "profile_field_edit_business_type",
                            onEdit = { editingField = ProfileFieldType.BUSINESS_TYPE }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        EditableProfileFieldRow(
                            icon = Icons.Rounded.Business,
                            title = strings.profile.profileBusinessNameLabel,
                            value = userProfile.businessName.ifBlank { strings.profile.profileNotSetLabel },
                            isPlaceholder = userProfile.businessName.isBlank(),
                            editContentDescription = strings.profile.profileBusinessNameLabel,
                            rowTestTag = "profile_field_business_name",
                            editButtonTestTag = "profile_field_edit_business_name",
                            onEdit = { editingField = ProfileFieldType.BUSINESS_NAME }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        EditableProfileFieldRow(
                            icon = Icons.Rounded.LocationOn,
                            title = strings.profile.profileBusinessAddressLabel,
                            value = userProfile.businessAddress.ifBlank { strings.profile.profileNotSetLabel },
                            isPlaceholder = userProfile.businessAddress.isBlank(),
                            editContentDescription = strings.profile.profileBusinessAddressLabel,
                            rowTestTag = "profile_field_business_address",
                            editButtonTestTag = "profile_field_edit_business_address",
                            onEdit = { editingField = ProfileFieldType.BUSINESS_ADDRESS }
                        )
                    }
                }
            }

            // Language Selection Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        SectionTitleHeader(
                            icon = Icons.Rounded.Language,
                            title = strings.languageSectionTitle,
                            subtitle = strings.languageSectionSubtitle
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SelectableOptionCard(
                                label = "বাংলা",
                                subLabel = "Bengali",
                                isSelected = language == AppLanguage.BN,
                                onClick = { onLanguageSelected(AppLanguage.BN) },
                                testTag = "lang_option_bn",
                                modifier = Modifier.weight(1f)
                            )
                            SelectableOptionCard(
                                label = "English",
                                subLabel = "ইংরেজি",
                                isSelected = language == AppLanguage.EN,
                                onClick = { onLanguageSelected(AppLanguage.EN) },
                                testTag = "lang_option_en",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Workspace Mode Switcher Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        SectionTitleHeader(
                            icon = Icons.Rounded.Verified,
                            title = strings.modeSectionTitle,
                            subtitle = strings.modeSectionSubtitle
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ModeOptionChipCard(
                                icon = Icons.Rounded.Storefront,
                                label = strings.businessModeTitle,
                                isSelected = selectedMode == AppMode.BUSINESS,
                                onClick = { onModeSelected(AppMode.BUSINESS) },
                                testTag = "profile_mode_business",
                                modifier = Modifier.weight(1f)
                            )
                            ModeOptionChipCard(
                                icon = Icons.Rounded.MenuBook,
                                label = strings.studentModeTitle,
                                isSelected = selectedMode == AppMode.STUDENT,
                                onClick = { onModeSelected(AppMode.STUDENT) },
                                testTag = "profile_mode_student",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Preferences & App Info
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = strings.aboutSectionTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        InfoSettingRow(
                            icon = Icons.Rounded.CurrencyExchange,
                            title = strings.currencyRowTitle,
                            value = strings.currencyRowValue
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        InfoSettingRow(
                            icon = Icons.Rounded.Info,
                            title = strings.versionRowTitle,
                            value = strings.versionRowValue
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                HisabLogoBadge(size = 38.dp, cornerRadius = 10.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.foundationNoteTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = EmeraldDeep,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = strings.foundationNoteBody,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Return to Welcome screen button
            item {
                OutlinedButton(
                    onClick = onReturnToWelcome,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("return_to_welcome_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.returnToWelcomeLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showPhotoOptionsDialog) {
        AlertDialog(
            onDismissRequest = { showPhotoOptionsDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = strings.profile.profilePhotoSheetTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.profile.profilePhotoSheetSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DefaultAvatarOptionCard(
                            avatarResId = R.drawable.img_avatar_muslim_male,
                            label = strings.profile.avatarMaleLabel,
                            isSelected = userProfile.defaultAvatar == DefaultAvatar.MALE,
                            onClick = { onSelectDefaultAvatar(DefaultAvatar.MALE) },
                            testTag = "dialog_avatar_male_option",
                            modifier = Modifier.weight(1f)
                        )
                        DefaultAvatarOptionCard(
                            avatarResId = R.drawable.img_avatar_muslim_female,
                            label = strings.profile.avatarFemaleLabel,
                            isSelected = userProfile.defaultAvatar == DefaultAvatar.FEMALE,
                            onClick = { onSelectDefaultAvatar(DefaultAvatar.FEMALE) },
                            testTag = "dialog_avatar_female_option",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            showPhotoOptionsDialog = false
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("photo_option_gallery")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.profile.profileChooseFromGallery)
                    }
                    if (hasPhoto) {
                        OutlinedButton(
                            onClick = {
                                showPhotoOptionsDialog = false
                                onRemoveProfileImage()
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ExpenseRose.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("photo_option_remove")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = ExpenseRose,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.profile.profileRemovePhotoAction,
                                color = ExpenseRose
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = { showPhotoOptionsDialog = false },
                    modifier = Modifier.testTag("photo_option_cancel")
                ) {
                    Text(strings.cancelAction)
                }
            }
        )
    }

    editingField?.let { field ->
        val initialValue = when (field) {
            ProfileFieldType.PERSONAL_NAME -> userProfile.personalName
            ProfileFieldType.BUSINESS_TYPE -> userProfile.businessType
            ProfileFieldType.BUSINESS_NAME -> userProfile.businessName
            ProfileFieldType.BUSINESS_ADDRESS -> userProfile.businessAddress
        }
        ProfileFieldEditDialog(
            field = field,
            initialValue = initialValue,
            onSave = { newValue ->
                onUpdateProfileField(field, newValue)
                editingField = null
            },
            onDismiss = { editingField = null }
        )
    }
}

@Composable
private fun EditableProfileFieldRow(
    icon: ImageVector,
    title: String,
    value: String,
    isPlaceholder: Boolean,
    editContentDescription: String,
    rowTestTag: String,
    editButtonTestTag: String,
    onEdit: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onEdit)
            .padding(vertical = 8.dp)
            .testTag(rowTestTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isPlaceholder) {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                fontWeight = if (isPlaceholder) FontWeight.Normal else FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(
            onClick = onEdit,
            modifier = Modifier.testTag(editButtonTestTag)
        ) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = editContentDescription,
                tint = EmeraldPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ProfileFieldEditDialog(
    field: ProfileFieldType,
    initialValue: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val focusManager = LocalFocusManager.current
    var draft by remember(field, initialValue) { mutableStateOf(initialValue) }
    var showRequiredError by remember(field, initialValue) { mutableStateOf(false) }

    val (label, placeholder, icon) = when (field) {
        ProfileFieldType.PERSONAL_NAME -> Triple(
            strings.profile.profilePersonalNameLabel,
            strings.profile.profilePersonalNamePlaceholder,
            Icons.Rounded.PersonOutline
        )
        ProfileFieldType.BUSINESS_TYPE -> Triple(
            strings.profile.profileBusinessTypeLabel,
            strings.profile.profileBusinessTypePlaceholder,
            Icons.Rounded.Category
        )
        ProfileFieldType.BUSINESS_NAME -> Triple(
            strings.profile.profileBusinessNameLabel,
            strings.profile.profileBusinessNamePlaceholder,
            Icons.Rounded.Business
        )
        ProfileFieldType.BUSINESS_ADDRESS -> Triple(
            strings.profile.profileBusinessAddressLabel,
            strings.profile.profileBusinessAddressPlaceholder,
            Icons.Rounded.LocationOn
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = label.replace(" *", ""),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = {
                        draft = it
                        if (showRequiredError && it.isNotBlank()) {
                            showRequiredError = false
                        }
                    },
                    label = { Text(label) },
                    placeholder = { Text(placeholder) },
                    isError = showRequiredError,
                    supportingText = if (showRequiredError) {
                        { Text(strings.profile.errorPersonalNameRequired) }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = if (field == ProfileFieldType.BUSINESS_ADDRESS) ImeAction.Default else ImeAction.Done
                    ),
                    singleLine = field != ProfileFieldType.BUSINESS_ADDRESS,
                    maxLines = if (field == ProfileFieldType.BUSINESS_ADDRESS) 3 else 1,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        focusedLabelColor = EmeraldPrimary,
                        cursorColor = EmeraldPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_direct_field_input")
                )

                if (field == ProfileFieldType.BUSINESS_TYPE) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(DirectSuggestedBusinessTypes) { (bn, en) ->
                            val chipLabel = if (language == AppLanguage.BN) bn else en
                            val selected = draft.trim().equals(chipLabel, ignoreCase = true)
                            FilterChip(
                                selected = selected,
                                onClick = { draft = chipLabel },
                                label = { Text(chipLabel, style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldPrimary.copy(alpha = 0.14f),
                                    selectedLabelColor = EmeraldPrimary
                                ),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.testTag("direct_type_chip_${en.lowercase().replace(" ", "_")}")
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    focusManager.clearFocus(force = true)
                    if (field == ProfileFieldType.PERSONAL_NAME && draft.trim().isEmpty()) {
                        showRequiredError = true
                    } else {
                        onSave(draft)
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("profile_direct_field_save_button")
            ) {
                Text(strings.saveAction, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    focusManager.clearFocus(force = true)
                    onDismiss()
                },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("profile_direct_field_cancel_button")
            ) {
                Text(strings.cancelAction)
            }
        }
    )
}

@Composable
private fun SectionTitleHeader(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(EmeraldContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SelectableOptionCard(
    label: String,
    subLabel: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val bgColor = if (isSelected) EmeraldContainer.copy(alpha = 0.72f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant

    Surface(
        modifier = modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(if (isSelected) 1.6.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isSelected) EmeraldDeep else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun ModeOptionChipCard(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val bgColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    val contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface

    Surface(
        modifier = modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = bgColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun InfoSettingRow(
    icon: ImageVector,
    title: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun DefaultAvatarOptionCard(
    avatarResId: Int,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val bgColor = if (isSelected) {
        EmeraldContainer.copy(alpha = 0.72f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
    }
    val borderColor = if (isSelected) {
        EmeraldPrimary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(if (isSelected) 1.6.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Image(
                painter = painterResource(id = avatarResId),
                contentDescription = label,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (isSelected) EmeraldDeep else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
