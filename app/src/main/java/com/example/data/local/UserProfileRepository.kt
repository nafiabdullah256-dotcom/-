package com.example.data.local

import android.content.Context
import android.net.Uri
import com.example.model.DefaultAvatar
import com.example.model.ProfileFieldType
import com.example.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class UserProfileRepository(
    private val dao: UserProfileDao,
    private val appContext: Context? = null
) {
    val profileFlow: Flow<UserProfile?> = dao.observeProfile().map { entity ->
        entity?.toDomain()
    }

    suspend fun getProfile(): UserProfile? = dao.getProfile()?.toDomain()

    suspend fun saveProfileDetails(
        personalName: String,
        businessType: String,
        businessName: String,
        businessAddress: String
    ): UserProfile {
        val existing = dao.getProfile()
        val updated = UserProfileEntity(
            id = UserProfileEntity.SINGLETON_ID,
            personalName = personalName.trim(),
            businessType = businessType.trim(),
            businessName = businessName.trim(),
            businessAddress = businessAddress.trim(),
            profileImagePath = existing?.profileImagePath,
            defaultAvatar = existing?.defaultAvatar ?: DefaultAvatar.NONE.name,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertProfile(updated)
        return updated.toDomain()
    }

    suspend fun updateProfileField(field: ProfileFieldType, value: String): UserProfile {
        val existing = dao.getProfile()
        val trimmed = value.trim()
        val updated = UserProfileEntity(
            id = UserProfileEntity.SINGLETON_ID,
            personalName = if (field == ProfileFieldType.PERSONAL_NAME) trimmed else existing?.personalName.orEmpty(),
            businessType = if (field == ProfileFieldType.BUSINESS_TYPE) trimmed else existing?.businessType.orEmpty(),
            businessName = if (field == ProfileFieldType.BUSINESS_NAME) trimmed else existing?.businessName.orEmpty(),
            businessAddress = if (field == ProfileFieldType.BUSINESS_ADDRESS) trimmed else existing?.businessAddress.orEmpty(),
            profileImagePath = existing?.profileImagePath,
            defaultAvatar = existing?.defaultAvatar ?: DefaultAvatar.NONE.name,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertProfile(updated)
        return updated.toDomain()
    }

    suspend fun setDefaultAvatar(avatar: DefaultAvatar) {
        val existing = dao.getProfile()
        if (existing == null) {
            dao.upsertProfile(
                UserProfileEntity(
                    id = UserProfileEntity.SINGLETON_ID,
                    defaultAvatar = avatar.name,
                    updatedAt = System.currentTimeMillis()
                )
            )
        } else {
            dao.updateDefaultAvatar(
                defaultAvatar = avatar.name,
                updatedAt = System.currentTimeMillis()
            )
        }
    }

    suspend fun saveProfileImageFromUri(uri: Uri): String? {
        val context = appContext ?: return null
        val newPath = ProfileImageStorage.copyFromUri(context, uri) ?: return null
        persistNewImagePath(context, newPath)
        return newPath
    }

    suspend fun saveProfileImagePath(newPath: String): String {
        val context = appContext
        persistNewImagePath(context, newPath)
        return newPath
    }

    suspend fun removeProfileImage() {
        val existing = dao.getProfile() ?: return
        val oldPath = existing.profileImagePath
        // Only clear profileImagePath so the user's selected defaultAvatar is automatically restored.
        dao.updateProfileImagePath(imagePath = null, updatedAt = System.currentTimeMillis())
        appContext?.let { ProfileImageStorage.deleteIfOwned(it, oldPath) }
    }

    private suspend fun persistNewImagePath(context: Context?, newPath: String) {
        val existing = dao.getProfile()
        val oldPath = existing?.profileImagePath
        if (existing == null) {
            dao.upsertProfile(
                UserProfileEntity(
                    id = UserProfileEntity.SINGLETON_ID,
                    profileImagePath = newPath,
                    defaultAvatar = DefaultAvatar.NONE.name,
                    updatedAt = System.currentTimeMillis()
                )
            )
        } else {
            dao.updateProfileImagePath(imagePath = newPath, updatedAt = System.currentTimeMillis())
        }
        if (context != null && oldPath != null && oldPath != newPath) {
            ProfileImageStorage.deleteIfOwned(context, oldPath)
        }
    }

    private fun UserProfileEntity.toDomain(): UserProfile = UserProfile(
        personalName = personalName,
        businessType = businessType,
        businessName = businessName,
        businessAddress = businessAddress,
        profileImagePath = profileImagePath,
        defaultAvatar = DefaultAvatar.fromStored(defaultAvatar),
        updatedAt = updatedAt
    )
}
