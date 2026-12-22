package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = :id LIMIT 1")
    fun observeProfile(id: Int = UserProfileEntity.SINGLETON_ID): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = :id LIMIT 1")
    suspend fun getProfile(id: Int = UserProfileEntity.SINGLETON_ID): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)

    @Query("UPDATE user_profile SET profileImagePath = :imagePath, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateProfileImagePath(
        imagePath: String?,
        updatedAt: Long = System.currentTimeMillis(),
        id: Int = UserProfileEntity.SINGLETON_ID
    )

    @Query("UPDATE user_profile SET defaultAvatar = :defaultAvatar, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateDefaultAvatar(
        defaultAvatar: String,
        updatedAt: Long = System.currentTimeMillis(),
        id: Int = UserProfileEntity.SINGLETON_ID
    )
}
