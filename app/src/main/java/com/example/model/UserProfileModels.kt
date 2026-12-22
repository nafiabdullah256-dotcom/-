package com.example.model

enum class DefaultAvatar {
    NONE,
    MALE,
    FEMALE;

    companion object {
        fun fromStored(value: String?): DefaultAvatar {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: NONE
        }
    }
}

data class UserProfile(
    val personalName: String = "",
    val businessType: String = "",
    val businessName: String = "",
    val businessAddress: String = "",
    val profileImagePath: String? = null,
    val defaultAvatar: DefaultAvatar = DefaultAvatar.NONE,
    val updatedAt: Long = 0L
) {
    val isEmpty: Boolean
        get() = personalName.isBlank() &&
            businessType.isBlank() &&
            businessName.isBlank() &&
            businessAddress.isBlank() &&
            profileImagePath.isNullOrBlank() &&
            defaultAvatar == DefaultAvatar.NONE
}

enum class ProfileFormError {
    PERSONAL_NAME_REQUIRED
}

data class ProfileFormState(
    val personalName: String = "",
    val businessType: String = "",
    val businessName: String = "",
    val businessAddress: String = "",
    val personalNameError: ProfileFormError? = null
)

enum class ProfileFieldType {
    PERSONAL_NAME,
    BUSINESS_TYPE,
    BUSINESS_NAME,
    BUSINESS_ADDRESS
}
