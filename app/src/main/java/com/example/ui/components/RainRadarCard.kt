package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.remote.NetworkModule
import com.example.model.CityLocation
import com.example.ui.RainRadarUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.tan

@Composable
fun RainRadarCard(
    city: CityLocation,
    radarState: RainRadarUiState,
    onTogglePlay: () -> Unit,
    onSelectFrame: (Int) -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onRetry: () -> Unit
) {
    val context = LocalContext.current
    val imageLoader = remember(context) {
        ImageLoader.Builder(context)
            .okHttpClient(NetworkModule.okHttpClient)
            .crossfade(false)
            .build()
    }

    val frames = radarState.radarData?.frames.orEmpty()
    val currentFrame = frames.getOrNull(radarState.selectedFrameIndex)
    val host = radarState.radarData?.host

    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("rain_radar_card")
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Radar,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.radar_section_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (currentFrame != null) {
                    val timeLabel = remember(currentFrame.timestampSec) {
                        SimpleDateFormat("HH:mm", Locale.JAPAN)
                            .format(Date(currentFrame.timestampSec * 1000L))
                    }
                    Surface(
                        color = if (currentFrame.isForecast) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = if (currentFrame.isForecast) "$timeLabel 予想" else "$timeLabel 実況",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (currentFrame.isForecast) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Slippy Map + RainViewer Overlay Box
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFFDCE7F3))
                    .clipToBounds()
            ) {
                val boxW = constraints.maxWidth.toFloat()
                val boxH = constraints.maxHeight.toFloat()
                val zoom = radarState.zoomLevel.coerceIn(4, 7)
                val n = 2.0.pow(zoom.toDouble())
                val xFloat = ((city.longitude + 180.0) / 360.0) * n
                val latRad = Math.toRadians(city.latitude.coerceIn(-85.0, 85.0))
                val yFloat = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n

                val centerTileX = floor(xFloat).toInt()
                val centerTileY = floor(yFloat).toInt()
                val fracX = (xFloat - centerTileX).toFloat()
                val fracY = (yFloat - centerTileY).toFloat()

                val tilePx = (maxOf(boxW, boxH) * 0.56f).coerceAtLeast(180f)
                val tileDp = with(LocalDensity.current) { tilePx.toDp() }
                val originX = (boxW / 2f) - ((1f + fracX) * tilePx)
                val originY = (boxH / 2f) - ((1f + fracY) * tilePx)
                val nInt = n.toInt()

                Box(modifier = Modifier.fillMaxSize()) {
                    for (dy in -1..1) {
                        for (dx in -1..1) {
                            val tileX = (((centerTileX + dx) % nInt) + nInt) % nInt
                            val tileY = centerTileY + dy
                            if (tileY in 0 until nInt) {
                                val posX = (originX + (dx + 1) * tilePx).roundToInt()
                                val posY = (originY + (dy + 1) * tilePx).roundToInt()

                                val baseTileUrl =
                                    "https://a.basemaps.cartocdn.com/rastertiles/voyager/$zoom/$tileX/$tileY.png"
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(baseTileUrl)
                                        .build(),
                                    imageLoader = imageLoader,
                                    contentDescription = null,
                                    contentScale = ContentScale.FillBounds,
                                    modifier = Modifier
                                        .offset { IntOffset(posX, posY) }
                                        .size(tileDp)
                                )

                                if (host != null && currentFrame != null) {
                                    val radarUrl =
                                        "$host${currentFrame.path}/256/$zoom/$tileX/$tileY/2/1_1.png"
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(radarUrl)
                                            .build(),
                                        imageLoader = imageLoader,
                                        contentDescription = null,
                                        contentScale = ContentScale.FillBounds,
                                        modifier = Modifier
                                            .offset { IntOffset(posX, posY) }
                                            .size(tileDp)
                                            .alpha(0.76f)
                                    )
                                }
                            }
                        }
                    }

                    // Centered city pin marker
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .padding(3.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )

                    // Zoom controls overlay
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            shadowElevation = 2.dp
                        ) {
                            IconButton(
                                onClick = onZoomIn,
                                enabled = radarState.zoomLevel < 7,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = stringResource(R.string.cd_radar_zoom_in),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            shadowElevation = 2.dp
                        ) {
                            IconButton(
                                onClick = onZoomOut,
                                enabled = radarState.zoomLevel > 4,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = stringResource(R.string.cd_radar_zoom_out),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Legend pill
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Black.copy(alpha = 0.55f),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "弱",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .width(56.dp)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                Color(0xFF60A5FA),
                                                Color(0xFF22C55E),
                                                Color(0xFFFACC15),
                                                Color(0xFFEF4444)
                                            )
                                        )
                                    )
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "強",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }

                    if (radarState.isLoading && frames.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(32.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (radarState.errorMessage != null && frames.isEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = radarState.errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onRetry) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("再読込")
                    }
                }
            } else if (frames.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledIconButton(
                        onClick = onTogglePlay,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("radar_play_button")
                    ) {
                        Icon(
                            imageVector = if (radarState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.cd_radar_play_pause)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Slider(
                        value = radarState.selectedFrameIndex.toFloat(),
                        onValueChange = { onSelectFrame(it.roundToInt()) },
                        valueRange = 0f..(frames.lastIndex.coerceAtLeast(1)).toFloat(),
                        steps = (frames.size - 2).coerceAtLeast(0),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("radar_slider")
                    )
                }
            }
        }
    }
}
