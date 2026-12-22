package com.example.data.cloud

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties

data class AuthUserInfo(
    val uid: String,
    val displayName: String,
    val email: String,
    val photoUrl: String? = null
)

enum class SyncStatus {
    GUEST_LOCAL_ONLY,
    IDLE_SYNCED,
    SYNCING,
    OFFLINE_PENDING,
    ACCOUNT_MISMATCH,
    ERROR
}

enum class SyncErrorKind {
    NONE,
    OFFLINE,
    QUOTA_EXCEEDED,
    PERMISSION_DENIED,
    AUTH_FAILED,
    AUTH_CONFIG_MISSING,
    GENERIC
}

data class SyncSummary(
    val pushedCount: Int = 0,
    val pulledCount: Int = 0,
    val deletedCount: Int = 0,
    val syncedAtMillis: Long = System.currentTimeMillis()
)

data class CloudSyncState(
    val user: AuthUserInfo? = null,
    val status: SyncStatus = SyncStatus.GUEST_LOCAL_ONLY,
    val isOnline: Boolean = true,
    val isAuthLoading: Boolean = false,
    val lastSyncedAtMillis: Long? = null,
    val pendingTombstoneCount: Int = 0,
    val previousOwnerEmail: String? = null,
    val errorKind: SyncErrorKind = SyncErrorKind.NONE,
    val errorMessage: String? = null,
    val lastSummary: SyncSummary? = null
)

enum class SyncDecision {
    PUSH_LOCAL,
    PULL_REMOTE,
    DELETE_LOCAL,
    PUSH_DELETE,
    NO_OP
}

object SyncConflictResolver {
    /**
     * Deterministic last-write-wins resolver using updatedAtMillis + deletion tombstones.
     * Prevents duplicate creation and prevents resurrection of deleted records.
     */
    fun decide(
        localUpdatedAtMillis: Long?,
        localDeletedAtMillis: Long?,
        remoteUpdatedAtMillis: Long?,
        remoteDeleted: Boolean
    ): SyncDecision {
        // Case 1: Only local exists (active)
        if (remoteUpdatedAtMillis == null && localUpdatedAtMillis != null) {
            return if (localDeletedAtMillis != null && localDeletedAtMillis >= localUpdatedAtMillis) {
                SyncDecision.PUSH_DELETE
            } else {
                SyncDecision.PUSH_LOCAL
            }
        }
        // Case 2: Only local tombstone exists (never uploaded or already deleted locally)
        if (remoteUpdatedAtMillis == null && localDeletedAtMillis != null) {
            return SyncDecision.PUSH_DELETE
        }
        // Case 3: Only remote exists
        if (localUpdatedAtMillis == null && localDeletedAtMillis == null && remoteUpdatedAtMillis != null) {
            return if (remoteDeleted) SyncDecision.NO_OP else SyncDecision.PULL_REMOTE
        }
        // Case 4: Local tombstone vs remote record
        if (localDeletedAtMillis != null && remoteUpdatedAtMillis != null) {
            if (remoteDeleted) return SyncDecision.NO_OP
            return if (localDeletedAtMillis >= remoteUpdatedAtMillis) {
                SyncDecision.PUSH_DELETE
            } else {
                SyncDecision.PULL_REMOTE
            }
        }
        // Case 5: Both local active and remote exist
        if (localUpdatedAtMillis != null && remoteUpdatedAtMillis != null) {
            if (remoteDeleted) {
                return if (remoteUpdatedAtMillis >= localUpdatedAtMillis) {
                    SyncDecision.DELETE_LOCAL
                } else {
                    SyncDecision.PUSH_LOCAL
                }
            }
            return when {
                remoteUpdatedAtMillis > localUpdatedAtMillis -> SyncDecision.PULL_REMOTE
                localUpdatedAtMillis > remoteUpdatedAtMillis -> SyncDecision.PUSH_LOCAL
                else -> SyncDecision.NO_OP
            }
        }
        return SyncDecision.NO_OP
    }

    fun isValidFirestoreId(id: String): Boolean {
        if (id.isBlank() || id.length > 128) return false
        return VALID_ID_REGEX.matches(id)
    }

    fun sanitizeEpochMillis(value: Long): Long {
        return value.coerceIn(0L, MAX_EPOCH_MILLIS)
    }

    fun safeTrim(value: String, maxLength: Int): String {
        val trimmed = value
        return if (trimmed.length <= maxLength) trimmed else trimmed.take(maxLength)
    }

    private val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]+$")
    private const val MAX_EPOCH_MILLIS = 4_102_444_800_000L
}

@Keep
@IgnoreExtraProperties
data class SyncUserProfilePayload(
    val userId: String = "",
    val personalName: String = "",
    val businessType: String = "",
    val businessName: String = "",
    val businessAddress: String = "",
    val defaultAvatar: String = "NONE",
    val updatedAtMillis: Long = 0L
)
