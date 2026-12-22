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
import com.frigate.tv.data.model.Event
import com.frigate.tv.ui.theme.FrigateTVTheme
import kotlinx.datetime.Clock
import kotlinx.datetime.format.DateTimeFormatter
import kotlinx.datetime.TimeZone

@Composable
fun EventCard(
    event: Event,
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
            .aspectRatio(4f / 3f),
        onClick = onClick,
        colors = cardColors,
        elevation = cardElevation,
        shape = RoundedCornerShape(12.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            // Event thumbnail
            EventThumbnail(event = event, modifier = Modifier.fillMaxSize())

            // Overlay with event info
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.End,
                horizontalAlignment = Alignment.Start
            ) {
                // Event label and confidence
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = event.label,
                        fontSize = 16.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${(event.score * 100).toInt()}%",
                        fontSize = 12.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                        color = colors.primary
                    )
                }

                // Camera and time
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = event.cameraName ?: event.camera,
                        fontSize = 12.sp,
                        color = colors.onSurfaceVariant
                    )
                    Text(
                        text = formatEventTime(event.startTime),
                        fontSize = 12.sp,
                        color = colors.onSurfaceVariant
                    )
                }

                // Indicators
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (event.hasClip) {
                        IndicatorChip(
                            icon = androidx.compose.material.icons.Icons.Default.Videocam,
                            text = "Clip",
                            color = colors.tertiary
                        )
                    }
                    if (event.hasSnapshot) {
                        IndicatorChip(
                            icon = androidx.compose.material.icons.Icons.Default.Photo,
                            text = "Snapshot",
                            color = colors.secondary
                        )
                    }
                    if (event.isActive) {
                        IndicatorChip(
                            icon = androidx.compose.material.icons.Icons.Default.FiberManualRecord,
                            text = "Live",
                            color = colors.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EventThumbnail(
    event: Event,
    modifier: Modifier = Modifier
) {
    // Placeholder for event thumbnail
    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.DarkGray)
    ) {
        androidx.compose.material3.Icon(
            imageVector = androidx.compose.material.icons.Icons.Default.Image,
            contentDescription = null,
            tint = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
            modifier = Modifier
                .size(48.dp)
                .align(Alignment.Center)
        )
    }
}

@Composable
fun IndicatorChip(
    icon: ImageVector,
    text: String,
    color: Color
) {
    Box(
        modifier = Modifier
            .padding(end = 8.dp, bottom = 4.dp)
            .background(color.copy(alpha = 0.9f), RoundedCornerShape(6.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = androidx.compose.material3.MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(12.dp)
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = text,
                fontSize = 10.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onPrimary
            )
        }
    }
}

fun formatEventTime(timestamp: Double): String {
    val instant = kotlinx.datetime.Instant.fromEpochMilliseconds((timestamp * 1000).toLong())
    val zoned = instant.atZone(TimeZone.currentSystemDefault())
    return zoned.format(DateTimeFormatter.ofPattern("MMM d, h:mm a"))
}