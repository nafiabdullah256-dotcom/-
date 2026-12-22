package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.cloud.CloudSyncState
import com.example.data.cloud.SyncErrorKind
import com.example.data.cloud.SyncStatus
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.cloud
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseRose
import java.text.DateFormat
import java.util.Date

@Composable
fun CloudAccountCard(
    cloudState: CloudSyncState,
    onSignInClick: () -> Unit,
    onSyncNowClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onMergeMismatchClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val cs = strings.cloud
    var showSignOutDialog by remember { mutableStateOf(false) }

    val user = cloudState.user
    val errorText = when (cloudState.errorKind) {
        SyncErrorKind.NONE -> null
        SyncErrorKind.OFFLINE -> cs.errorOffline
        SyncErrorKind.QUOTA_EXCEEDED -> cs.errorQuotaExceeded
        SyncErrorKind.PERMISSION_DENIED -> cs.errorPermissionDenied
        SyncErrorKind.AUTH_FAILED -> cs.errorAuthFailed
        SyncErrorKind.AUTH_CONFIG_MISSING -> cs.errorAuthConfigMissing
        SyncErrorKind.GENERIC -> cloudState.errorMessage?.takeIf { it.isNotBlank() } ?: cs.errorGeneric
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cloud_account_card"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(EmeraldContainer, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when {
                                user == null -> Icons.Rounded.CloudQueue
                                cloudState.status == SyncStatus.SYNCING -> Icons.Rounded.CloudSync
                                cloudState.status == SyncStatus.IDLE_SYNCED -> Icons.Rounded.CloudDone
                                cloudState.status == SyncStatus.OFFLINE_PENDING -> Icons.Rounded.CloudOff
                                else -> Icons.Rounded.ErrorOutline
                            },
                            contentDescription = cs.sectionTitle,
                            tint = EmeraldDeep,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = cs.sectionTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                StatusChip(
                    label = if (user == null) cs.guestBadge else cs.connectedBadge,
                    isPositive = user != null && cloudState.status == SyncStatus.IDLE_SYNCED,
                    isWarning = user != null && (cloudState.status == SyncStatus.OFFLINE_PENDING || cloudState.status == SyncStatus.ACCOUNT_MISMATCH),
                    isError = user != null && cloudState.status == SyncStatus.ERROR
                )
            }

            if (user == null) {
                Text(
                    text = cs.guestSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = cs.guestDataSafeHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (errorText != null) {
                    ErrorNoticeBanner(text = errorText)
                }

                Button(
                    onClick = onSignInClick,
                    enabled = !cloudState.isAuthLoading,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("google_sign_in_button")
                ) {
                    if (cloudState.isAuthLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(cs.signingIn, fontWeight = FontWeight.SemiBold)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AccountCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(cs.signInWithGoogle, fontWeight = FontWeight.SemiBold)
                    }
                }
            } else {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountCircle,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(32.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = user.displayName.ifBlank { user.email },
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("cloud_account_name")
                        )
                        if (user.email.isNotBlank()) {
                            Text(
                                text = user.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("cloud_account_email")
                            )
                        }
                    }
                }

                // Sync status line
                val statusLabel = when (cloudState.status) {
                    SyncStatus.SYNCING -> cs.statusSyncing
                    SyncStatus.IDLE_SYNCED -> cs.statusSynced
                    SyncStatus.OFFLINE_PENDING -> cs.statusOfflinePending
                    SyncStatus.ERROR -> cs.statusError
                    SyncStatus.ACCOUNT_MISMATCH -> cs.statusMismatchTitle
                    SyncStatus.GUEST_LOCAL_ONLY -> cs.guestBadge
                }
                val lastSyncStr = cloudState.lastSyncedAtMillis?.let {
                    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(it))
                } ?: cs.neverSyncedLabel

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "$statusLabel • ${cs.lastSyncedLabel}: $lastSyncStr",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("cloud_sync_status_text")
                    )
                    if (cloudState.pendingTombstoneCount > 0) {
                        Text(
                            text = "${cloudState.pendingTombstoneCount} ${cs.pendingDeletesSuffix}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (cloudState.status == SyncStatus.ACCOUNT_MISMATCH) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFFF4E5),
                        border = BorderStroke(1.dp, Color(0xFFE6A23C).copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cloud_account_mismatch_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = Color(0xFFB45309),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = cs.statusMismatchTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF92400E)
                                )
                            }
                            Text(
                                text = "${cs.statusMismatchBodyPrefix} ${cloudState.previousOwnerEmail.orEmpty()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF78350F)
                            )
                            Button(
                                onClick = onMergeMismatchClick,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldPrimary,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("cloud_merge_account_button")
                            ) {
                                Text(cs.mergeLocalAction, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                if (errorText != null && cloudState.status != SyncStatus.ACCOUNT_MISMATCH) {
                    ErrorNoticeBanner(text = errorText)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onSyncNowClick,
                        enabled = cloudState.status != SyncStatus.SYNCING && cloudState.status != SyncStatus.ACCOUNT_MISMATCH,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("cloud_sync_now_button")
                    ) {
                        if (cloudState.status == SyncStatus.SYNCING) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (cloudState.status == SyncStatus.SYNCING) cs.statusSyncing else cs.syncNowAction,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = { showSignOutDialog = true },
                        enabled = !cloudState.isAuthLoading,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ExpenseRose.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("google_sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            tint = ExpenseRose,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = cs.signOutAction,
                            color = ExpenseRose,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(cs.signOutConfirmTitle, fontWeight = FontWeight.Bold) },
            text = { Text(cs.signOutConfirmBody) },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutDialog = false
                        onSignOutClick()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ExpenseRose,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("confirm_sign_out_button")
                ) {
                    Text(cs.signOutAction)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSignOutDialog = false },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(strings.cancelAction)
                }
            }
        )
    }
}

@Composable
private fun StatusChip(
    label: String,
    isPositive: Boolean,
    isWarning: Boolean,
    isError: Boolean
) {
    val bg = when {
        isError -> ExpenseRose.copy(alpha = 0.12f)
        isWarning -> Color(0xFFFFF4E5)
        isPositive -> EmeraldContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val fg = when {
        isError -> ExpenseRose
        isWarning -> Color(0xFF92400E)
        isPositive -> EmeraldDeep
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = bg
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun ErrorNoticeBanner(text: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ExpenseRose.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, ExpenseRose.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cloud_error_banner")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = ExpenseRose,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = ExpenseRose
            )
        }
    }
}
