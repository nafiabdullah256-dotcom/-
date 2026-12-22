package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.ProfileImageStorage
import com.example.model.DefaultAvatar
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Reusable circular profile avatar with strict priority:
 * 1. User's uploaded gallery photo (internal app storage)
 * 2. User's selected default Muslim avatar (MALE or FEMALE)
 * 3. Neutral emerald monogram/person icon (never assumes gender)
 */
@Composable
fun ProfileAvatar(
    imagePath: String?,
    displayName: String,
    defaultAvatar: DefaultAvatar = DefaultAvatar.NONE,
    size: Dp = 72.dp,
    modifier: Modifier = Modifier
) {
    val imageBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = imagePath) {
        value = if (imagePath.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                ProfileImageStorage.decodeScaledBitmap(imagePath)?.asImageBitmap()
            }
        }
    }

    val avatarResId = when (defaultAvatar) {
        DefaultAvatar.MALE -> R.drawable.img_avatar_muslim_male
        DefaultAvatar.FEMALE -> R.drawable.img_avatar_muslim_female
        DefaultAvatar.NONE -> null
    }

    Surface(
        modifier = modifier
            .size(size)
            .clip(CircleShape),
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
    ) {
        val loaded = imageBitmap
        when {
            loaded != null -> {
                Image(
                    bitmap = loaded,
                    contentDescription = stringResource(id = R.string.cd_profile_avatar),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            avatarResId != null -> {
                Image(
                    painter = painterResource(id = avatarResId),
                    contentDescription = stringResource(id = R.string.cd_profile_avatar),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                val initial = displayName.trim().firstOrNull()?.uppercaseChar()
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(EmeraldPrimary, EmeraldDeep)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (initial != null && !initial.isWhitespace()) {
                        Text(
                            text = initial.toString(),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = (size.value * 0.38f).sp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = stringResource(id = R.string.cd_profile_avatar),
                            tint = Color.White,
                            modifier = Modifier.size(size * 0.48f)
                        )
                    }
                }
            }
        }
    }
}
