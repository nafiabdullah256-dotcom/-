package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val personalName: String = "",
    val businessType: String = "",
    val businessName: String = "",
    val businessAddress: String = "",
    val profileImagePath: String? = null,
    val defaultAvatar: String = "NONE",
    val updatedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val SINGLETON_ID = 1
    }
}
