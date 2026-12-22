package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Local AI Assistant chat history strictly scoped by [ownerScope] and [mode].
 * - Signed-in user: "uid:<firebaseUid>"
 * - Guest mode:     "guest"
 * Prevents cross-user chat leakage while keeping history available offline.
 */
@Entity(
    tableName = "ai_chat_messages",
    indices = [
        Index(value = ["ownerScope", "mode", "createdAtMillis"])
    ]
)
data class AiChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val ownerScope: String,
    val mode: String,
    val role: String,
    val content: String,
    val createdAtMillis: Long
)

@Dao
interface AiChatDao {
    @Query(
        """
        SELECT * FROM ai_chat_messages
        WHERE ownerScope = :ownerScope AND mode = :mode
        ORDER BY createdAtMillis ASC, id ASC
        """
    )
    fun observeMessages(ownerScope: String, mode: String): Flow<List<AiChatMessageEntity>>

    @Query(
        """
        SELECT * FROM ai_chat_messages
        WHERE ownerScope = :ownerScope AND mode = :mode
        ORDER BY createdAtMillis ASC, id ASC
        """
    )
    suspend fun getMessages(ownerScope: String, mode: String): List<AiChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(entity: AiChatMessageEntity): Long

    @Query(
        """
        DELETE FROM ai_chat_messages
        WHERE ownerScope = :ownerScope AND mode = :mode
        """
    )
    suspend fun clearConversation(ownerScope: String, mode: String)

    @Query("SELECT COUNT(*) FROM ai_chat_messages WHERE ownerScope = :ownerScope")
    suspend fun countForOwner(ownerScope: String): Int
}
