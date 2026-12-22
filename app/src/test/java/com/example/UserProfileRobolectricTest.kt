package com.example

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.HisabDatabase
import com.example.data.local.ProfileImageStorage
import com.example.data.local.UserProfileRepository
import com.example.model.AppLanguage
import com.example.model.AppMode
import com.example.model.DefaultAvatar
import com.example.model.ProfileFieldType
import com.example.model.ProfileFormState
import com.example.model.UserProfile
import com.example.ui.components.ProfileEditSheet
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.theme.HisabBondhuTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UserProfileRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private val dbName = "user_profile_test.db"
    private lateinit var db: HisabDatabase
    private lateinit var repo: UserProfileRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(dbName)
        File(context.filesDir, "profile").deleteRecursively()
        db = Room.databaseBuilder(context, HisabDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        repo = UserProfileRepository(db.userProfileDao(), context)
    }

    @After
    fun tearDown() {
        db.close()
        context.deleteDatabase(dbName)
        File(context.filesDir, "profile").deleteRecursively()
    }

    private fun makeJpegBytes(color: Int): ByteArray {
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(color)
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
        bmp.recycle()
        return out.toByteArray()
    }

    @Test
    fun saveAndReloadProfile_persistsBengaliAndEnglishAcrossDbReopen() = runTest {
        val path = ProfileImageStorage.copyFromBytes(context, makeJpegBytes(0xFF059669.toInt()))
        requireNotNull(path)
        repo.saveProfileImagePath(path)

        repo.saveProfileDetails(
            personalName = "নাজমুল হাসান (Nazmul)",
            businessType = "পাইকারি ও খুচরা ব্যবসা",
            businessName = "হাসান এন্টারপ্রাইজ — ক্ষুদ্র শিল্প",
            businessAddress = "মিরপুর-১০, ঢাকা ১২১৬ (Mirpur)"
        )

        // Close and reopen DB to simulate full app restart
        db.close()
        val reopenedDb = Room.databaseBuilder(context, HisabDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        try {
            val reopenedRepo = UserProfileRepository(reopenedDb.userProfileDao(), context)
            val loaded = reopenedRepo.profileFlow.first()
            assertEquals("নাজমুল হাসান (Nazmul)", loaded?.personalName)
            assertEquals("পাইকারি ও খুচরা ব্যবসা", loaded?.businessType)
            assertEquals("হাসান এন্টারপ্রাইজ — ক্ষুদ্র শিল্প", loaded?.businessName)
            assertEquals("মিরপুর-১০, ঢাকা ১২১৬ (Mirpur)", loaded?.businessAddress)
            assertEquals(path, loaded?.profileImagePath)
            assertTrue(File(path).exists())
        } finally {
            reopenedDb.close()
        }
    }

    @Test
    fun replaceAndRemoveProfilePhoto_cleansOldFileAndUpdatesRoom() = runTest {
        val firstPath = ProfileImageStorage.copyFromBytes(context, makeJpegBytes(0xFF059669.toInt()))!!
        repo.saveProfileImagePath(firstPath)
        assertTrue(File(firstPath).exists())

        // Ensure unique filename timestamp on replace
        Thread.sleep(5)
        val secondPath = ProfileImageStorage.copyFromBytes(context, makeJpegBytes(0xFF0D9488.toInt()))!!
        assertNotEquals(firstPath, secondPath)
        repo.saveProfileImagePath(secondPath)

        assertFalse("Replaced profile photo file should be removed", File(firstPath).exists())
        assertTrue("New profile photo file should exist", File(secondPath).exists())
        assertEquals(secondPath, repo.getProfile()?.profileImagePath)

        // Updating text details must preserve profileImagePath
        repo.saveProfileDetails("Rahim Uddin", "Retail Shop", "Rahim Store", "Dhaka")
        assertEquals(secondPath, repo.getProfile()?.profileImagePath)

        // Removing photo clears Room and deletes owned file
        repo.removeProfileImage()
        assertNull(repo.getProfile()?.profileImagePath)
        assertFalse(File(secondPath).exists())
    }

    @Test
    fun profileEditSheet_acceptsBengaliAndEnglishInAllFourFields() {
        var form by mutableStateOf(ProfileFormState())
        var saved = false
        var cancelled = false

        composeTestRule.setContent {
            HisabBondhuTheme {
                ProfileEditSheet(
                    formState = form,
                    onPersonalNameChange = { form = form.copy(personalName = it) },
                    onBusinessTypeChange = { form = form.copy(businessType = it) },
                    onBusinessNameChange = { form = form.copy(businessName = it) },
                    onBusinessAddressChange = { form = form.copy(businessAddress = it) },
                    onSave = { saved = true },
                    onDismiss = { cancelled = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("profile_personal_name_input").performTextInput("করিম আহমেদ")
        composeTestRule.onNodeWithTag("profile_business_type_input").performTextInput("মুদি দোকান")
        composeTestRule.onNodeWithTag("profile_business_name_input").performTextInput("Karim Traders — করিম")
        composeTestRule.onNodeWithTag("profile_business_address_input").performTextInput("ধানমন্ডি ২৭, ঢাকা")
        composeTestRule.waitForIdle()

        assertEquals("করিম আহমেদ", form.personalName)
        assertEquals("মুদি দোকান", form.businessType)
        assertEquals("Karim Traders — করিম", form.businessName)
        assertEquals("ধানমন্ডি ২৭, ঢাকা", form.businessAddress)
        composeTestRule.onNodeWithTag("profile_personal_name_input").assertTextContains("করিম আহমেদ")

        composeTestRule.onNodeWithTag("profile_edit_save_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(saved)
        assertFalse(cancelled)
    }

    @Test
    fun profileSettingsScreen_showsSavedDetailsAndPhotoRemoveOption() = runTest {
        val photoPath = ProfileImageStorage.copyFromBytes(context, makeJpegBytes(0xFF059669.toInt()))!!
        val profile = UserProfile(
            personalName = "তাসনিম জাহান",
            businessType = "অনলাইন শপ",
            businessName = "জাহান ফ্যাশন",
            businessAddress = "মিরপুর, ঢাকা",
            profileImagePath = photoPath
        )
        var editClicked = false
        var removeClicked = false

        composeTestRule.setContent {
            HisabBondhuTheme {
                ProfileSettingsScreen(
                    language = AppLanguage.BN,
                    selectedMode = AppMode.BUSINESS,
                    userProfile = profile,
                    onLanguageSelected = {},
                    onModeSelected = {},
                    onEditProfile = { editClicked = true },
                    onProfileImagePicked = {},
                    onRemoveProfileImage = { removeClicked = true },
                    onReturnToWelcome = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("profile_display_name").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_display_business_name").assertIsDisplayed()
        composeTestRule.onNodeWithTag("edit_profile_button").performClick()
        assertTrue(editClicked)

        composeTestRule.onNodeWithTag("change_photo_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("photo_option_gallery").assertIsDisplayed()
        composeTestRule.onNodeWithTag("photo_option_remove").performClick()
        composeTestRule.waitForIdle()
        assertTrue(removeClicked)
    }

    @Test
    fun defaultMuslimAvatars_selectSwitchUploadRemoveRestoresDefaultAndPersists() = runTest {
        // Fresh user has no assumed gender
        assertNull(repo.getProfile())

        // 1. Select Male default avatar and verify persistence
        repo.setDefaultAvatar(DefaultAvatar.MALE)
        assertEquals(DefaultAvatar.MALE, repo.getProfile()?.defaultAvatar)
        assertNull(repo.getProfile()?.profileImagePath)

        // 2. Switch to Female default avatar
        repo.setDefaultAvatar(DefaultAvatar.FEMALE)
        assertEquals(DefaultAvatar.FEMALE, repo.getProfile()?.defaultAvatar)

        // 3. Upload personal gallery photo — replaces default visually while preserving preference
        val photoPath = ProfileImageStorage.copyFromBytes(context, makeJpegBytes(0xFF059669.toInt()))!!
        repo.saveProfileImagePath(photoPath)
        assertEquals(photoPath, repo.getProfile()?.profileImagePath)
        assertEquals(DefaultAvatar.FEMALE, repo.getProfile()?.defaultAvatar)

        // 4. Remove uploaded photo — must restore previously selected Female default avatar
        repo.removeProfileImage()
        assertNull(repo.getProfile()?.profileImagePath)
        assertEquals(DefaultAvatar.FEMALE, repo.getProfile()?.defaultAvatar)
        assertFalse(File(photoPath).exists())

        // 5. Reopen DB to simulate app restart and verify persistence
        db.close()
        val reopenedDb = Room.databaseBuilder(context, HisabDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        try {
            val reopenedRepo = UserProfileRepository(reopenedDb.userProfileDao(), context)
            val reloaded = reopenedRepo.getProfile()
            assertEquals(DefaultAvatar.FEMALE, reloaded?.defaultAvatar)
            assertNull(reloaded?.profileImagePath)
        } finally {
            reopenedDb.close()
        }
    }

    @Test
    fun profileSettingsScreen_allowsSelectingMaleAndFemaleDefaultAvatars() {
        var selectedAvatar by mutableStateOf(DefaultAvatar.NONE)

        composeTestRule.setContent {
            HisabBondhuTheme {
                ProfileSettingsScreen(
                    language = AppLanguage.BN,
                    selectedMode = AppMode.BUSINESS,
                    userProfile = UserProfile(defaultAvatar = selectedAvatar),
                    onLanguageSelected = {},
                    onModeSelected = {},
                    onEditProfile = {},
                    onProfileImagePicked = {},
                    onRemoveProfileImage = {},
                    onSelectDefaultAvatar = { selectedAvatar = it },
                    onReturnToWelcome = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("default_avatar_male_option").performClick()
        composeTestRule.waitForIdle()
        assertEquals(DefaultAvatar.MALE, selectedAvatar)

        composeTestRule.onNodeWithTag("default_avatar_female_option").performClick()
        composeTestRule.waitForIdle()
        assertEquals(DefaultAvatar.FEMALE, selectedAvatar)
    }

    @Test
    fun profileSettingsScreen_directFieldEditing_savesAllFourFieldsAndPreservesOnRestart() = runTest {
        // Seed existing avatar and photo to confirm single-field edits preserve them
        val photoPath = ProfileImageStorage.copyFromBytes(context, makeJpegBytes(0xFF059669.toInt()))!!
        repo.setDefaultAvatar(DefaultAvatar.MALE)
        repo.saveProfileImagePath(photoPath)

        var currentProfile by mutableStateOf(repo.getProfile()!!)
        val updates = mutableListOf<Pair<ProfileFieldType, String>>()

        composeTestRule.setContent {
            HisabBondhuTheme {
                ProfileSettingsScreen(
                    language = AppLanguage.BN,
                    selectedMode = AppMode.BUSINESS,
                    userProfile = currentProfile,
                    onLanguageSelected = {},
                    onModeSelected = {},
                    onEditProfile = {},
                    onProfileImagePicked = {},
                    onRemoveProfileImage = {},
                    onUpdateProfileField = { field, value ->
                        updates.add(field to value)
                        currentProfile = when (field) {
                            ProfileFieldType.PERSONAL_NAME -> currentProfile.copy(personalName = value.trim())
                            ProfileFieldType.BUSINESS_TYPE -> currentProfile.copy(businessType = value.trim())
                            ProfileFieldType.BUSINESS_NAME -> currentProfile.copy(businessName = value.trim())
                            ProfileFieldType.BUSINESS_ADDRESS -> currentProfile.copy(businessAddress = value.trim())
                        }
                    },
                    onReturnToWelcome = {}
                )
            }
        }

        fun scrollToAndClickField(tag: String) {
            composeTestRule.onNodeWithTag("profile_settings_list")
                .performScrollToNode(hasAnyDescendant(hasTestTag(tag)))
            composeTestRule.onNodeWithTag(tag).performScrollTo().performClick()
        }

        // 1. Personal Name — tap row, verify Cancel discards, then tap edit icon & save Bengali + English
        scrollToAndClickField("profile_field_personal_name")
        composeTestRule.onNodeWithTag("profile_direct_field_input").performTextInput("বাতিল নাম")
        composeTestRule.onNodeWithTag("profile_direct_field_cancel_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(updates.isEmpty())

        scrollToAndClickField("profile_field_edit_personal_name")
        composeTestRule.onNodeWithTag("profile_direct_field_input").performTextInput("রাফিউজ্জামান (Rafi)")
        composeTestRule.onNodeWithTag("profile_direct_field_save_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("রাফিউজ্জামান (Rafi)", currentProfile.personalName)

        // 2. Business Type — tap row, enter Bengali type
        scrollToAndClickField("profile_field_business_type")
        composeTestRule.onNodeWithTag("profile_direct_field_input").performTextInput("পাইকারি ও খুচরা")
        composeTestRule.onNodeWithTag("profile_direct_field_save_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("পাইকারি ও খুচরা", currentProfile.businessType)

        // 3. Business Name — tap edit icon
        scrollToAndClickField("profile_field_edit_business_name")
        composeTestRule.onNodeWithTag("profile_direct_field_input").performTextInput("Rafi Traders — রাফি")
        composeTestRule.onNodeWithTag("profile_direct_field_save_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("Rafi Traders — রাফি", currentProfile.businessName)

        // 4. Business Address — tap row
        scrollToAndClickField("profile_field_business_address")
        composeTestRule.onNodeWithTag("profile_direct_field_input").performTextInput("উত্তরা-৭, ঢাকা")
        composeTestRule.onNodeWithTag("profile_direct_field_save_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("উত্তরা-৭, ঢাকা", currentProfile.businessAddress)

        // Verify blank Personal Name is blocked
        scrollToAndClickField("profile_field_edit_personal_name")
        composeTestRule.onNodeWithTag("profile_direct_field_input").performTextClearance()
        composeTestRule.onNodeWithTag("profile_direct_field_save_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("profile_direct_field_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_direct_field_cancel_button").performClick()

        // Persist all 4 edits via repository, then reopen DB to simulate full app restart
        updates.forEach { (field, value) -> repo.updateProfileField(field, value) }

        db.close()
        val reopenedDb = Room.databaseBuilder(context, HisabDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        try {
            val reopenedRepo = UserProfileRepository(reopenedDb.userProfileDao(), context)
            val saved = reopenedRepo.getProfile()
            assertEquals("রাফিউজ্জামান (Rafi)", saved?.personalName)
            assertEquals("পাইকারি ও খুচরা", saved?.businessType)
            assertEquals("Rafi Traders — রাফি", saved?.businessName)
            assertEquals("উত্তরা-৭, ঢাকা", saved?.businessAddress)
            assertEquals(DefaultAvatar.MALE, saved?.defaultAvatar)
            assertEquals(photoPath, saved?.profileImagePath)
        } finally {
            reopenedDb.close()
        }
    }
}
