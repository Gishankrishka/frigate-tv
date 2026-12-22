package com.frigate.tv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.CardColors
import androidx.tv.material3.CardElevation
import androidx.tv.material3.TvCard
import com.frigate.tv.data.model.Camera
import com.frigate.tv.ui.theme.FrigateTVTheme

@Composable
fun CameraCard(
    camera: Camera,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = FrigateTVTheme.colorScheme
    val cardColors = CardColors(
        containerColor = colors.surfaceContainer,
        focusedContainerColor = colors.primaryContainer,
        disabledContainerColor = colors.surfaceContainerLowest
    )
    val cardElevation = CardElevation(
        focusedElevation = 16.dp,
        defaultElevation = 4.dp
    )

    TvCard(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f),
        onClick = onClick,
        colors = cardColors,
        elevation = cardElevation,
        shape = RoundedCornerShape(12.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            // Camera thumbnail / snapshot
            CameraThumbnail(camera = camera, modifier = Modifier.fillMaxSize())

            // Overlay with camera info
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.End,
                horizontalAlignment = Alignment.Start
            ) {
                // Camera name
                Text(
                    text = camera.name,
                    fontSize = 18.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )

                // Status row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Live indicator
                    if (camera.isLiveCapable) {
                        LiveIndicator()
                    }

                    // Resolution info
                    camera.width?.let { w ->
                        camera.height?.let { h ->
                            Text(
                                text = "${w}x${h}",
                                fontSize = 12.sp,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CameraThumbnail(
    camera: Camera,
    modifier: Modifier = Modifier
) {
    // Placeholder for camera thumbnail
    // In a real implementation, this would load the latest snapshot from Frigate
    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black)
    ) {
        // Placeholder icon
        androidx.compose.material3.Icon(
            imageVector = androidx.compose.material.icons.Icons.Default.Videocam,
            contentDescription = null,
            tint = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
            modifier = Modifier
                .size(64.dp)
                .align(Alignment.Center)
        )
    }
}

@Composable
fun LiveIndicator() {
    val colors = FrigateTVTheme.colorScheme
    Box(
        modifier = Modifier
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .background(colors.primary, androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Pulsing dot
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(colors.onPrimary)
                    .clip(androidx.compose.foundation.shape.CircleShape)
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "LIVE",
                fontSize = 10.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                color = colors.onPrimary
            )
        }
    }
}