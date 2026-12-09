package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.disk.DiskCache
import coil.request.ImageRequest
import com.example.R
import com.example.data.remote.NetworkModule
import com.example.model.CityLocation
import com.example.ui.RainRadarUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sinh
import kotlin.math.tan

private const val MIN_ZOOM = 4
private const val MAX_ZOOM = 11
private const val RAINVIEWER_MAX_ZOOM = 7

@Composable
fun RainRadarCard(
    city: CityLocation,
    radarState: RainRadarUiState,
    onTogglePlay: () -> Unit,
    onSelectFrame: (Int) -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onSetZoom: (Int) -> Unit,
    onRetry: () -> Unit
) {
    val context = LocalContext.current
    val imageLoader = remember(context) {
        ImageLoader.Builder(context)
            .okHttpClient(NetworkModule.okHttpClient)
            .diskCache {
                DiskCache.Builder()
                    .directory(context.cacheDir.resolve("radar_tile_cache"))
                    .maxSizeBytes(50L * 1024 * 1024)
                    .build()
            }
            .crossfade(false)
            .build()
    }

    val frames = radarState.radarData?.frames.orEmpty()
    val currentFrame = frames.getOrNull(radarState.selectedFrameIndex)
    val host = radarState.radarData?.host

    // Track map viewport center independently so user can pan, while resetting on city change
    var viewLat by remember { mutableDoubleStateOf(city.latitude) }
    var viewLon by remember { mutableDoubleStateOf(city.longitude) }
    val gsiFailedTiles = remember { mutableStateMapOf<String, Boolean>() }

    LaunchedEffect(city.id, city.latitude, city.longitude) {
        viewLat = city.latitude
        viewLon = city.longitude
    }

    val isPanned = abs(viewLat - city.latitude) > 0.002 || abs(viewLon - city.longitude) > 0.002
    val useJapanGsiBase = remember(viewLat, viewLon, radarState.zoomLevel) {
        radarState.zoomLevel >= 5 &&
            viewLat in 23.5..46.0 &&
            viewLon in 122.0..149.0
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.9f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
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
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Radar,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.radar_section_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${city.name}周辺の現在〜直近の降水エコー · スライダーで時間を移動",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (currentFrame != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    val timeLabel = remember(currentFrame.timestampSec) {
                        SimpleDateFormat("HH:mm", Locale.JAPAN)
                            .format(Date(currentFrame.timestampSec * 1000L))
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = if (currentFrame.isForecast) "$timeLabel · 予想" else "$timeLabel · 実況",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Quick scale presets + synchronized location readout
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val presets = listOf(
                    5 to "広域",
                    7 to "地方",
                    8 to "周辺",
                    10 to "詳細"
                )
                presets.forEach { (presetZoom, label) ->
                    val active = when (presetZoom) {
                        5 -> radarState.zoomLevel <= 5
                        7 -> radarState.zoomLevel in 6..7
                        8 -> radarState.zoomLevel in 8..9
                        else -> radarState.zoomLevel >= 10
                    }
                    Surface(
                        onClick = { onSetZoom(presetZoom) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("radar_preset_$presetZoom")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // High-Resolution Slippy Map + RainViewer Overlay Box
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(276.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFFDCE7F3))
                    .clipToBounds()
            ) {
                val boxW = constraints.maxWidth.toFloat()
                val boxH = constraints.maxHeight.toFloat()
                val zoom = radarState.zoomLevel.coerceIn(MIN_ZOOM, MAX_ZOOM)
                val density = LocalDensity.current
                val tilePx = remember(density, boxW) {
                    with(density) { 124.dp.toPx() }.coerceIn(240f, 400f)
                }
                val tileDp = with(density) { tilePx.toDp() }

                val latestZoom by rememberUpdatedState(zoom)
                val latestTilePx by rememberUpdatedState(tilePx)

                val n = 2.0.pow(zoom.toDouble())
                val nInt = n.toInt()
                val (viewTx, viewTy) = latLonToTile(viewLat, viewLon, zoom)
                val centerTileX = floor(viewTx).toInt()
                val centerTileY = floor(viewTy).toInt()
                val fracX = (viewTx - centerTileX).toFloat()
                val fracY = (viewTy - centerTileY).toFloat()
                val baseOriginX = (boxW / 2f) - (fracX * tilePx)
                val baseOriginY = (boxH / 2f) - (fracY * tilePx)

                val halfCols = ceil((boxW / 2f) / tilePx).toInt() + 1
                val halfRows = ceil((boxH / 2f) / tilePx).toInt() + 1

                // RainViewer native radar max zoom is 7; smoothly overzoom above z=7
                val radarZoom = zoom.coerceAtMost(RAINVIEWER_MAX_ZOOM)
                val radarScale = 2.0.pow((zoom - radarZoom).toDouble()).toFloat()
                val radarTilePx = tilePx * radarScale
                val radarTileDp = with(density) { radarTilePx.toDp() }
                val radarN = 2.0.pow(radarZoom.toDouble()).toInt()
                val (radarViewTx, radarViewTy) = latLonToTile(viewLat, viewLon, radarZoom)
                val radarCenterTileX = floor(radarViewTx).toInt()
                val radarCenterTileY = floor(radarViewTy).toInt()
                val rFracX = (radarViewTx - radarCenterTileX).toFloat()
                val rFracY = (radarViewTy - radarCenterTileY).toFloat()
                val radarOriginX = (boxW / 2f) - (rFracX * radarTilePx)
                val radarOriginY = (boxH / 2f) - (rFracY * radarTilePx)
                val rHalfCols = ceil((boxW / 2f) / radarTilePx).toInt() + 1
                val rHalfRows = ceil((boxH / 2f) / radarTilePx).toInt() + 1

                // Selected city pin coordinates on screen
                val (cityTx, cityTy) = latLonToTile(city.latitude, city.longitude, zoom)
                val pinScreenX = (boxW / 2f) + ((cityTx - viewTx) * tilePx).toFloat()
                val pinScreenY = (boxH / 2f) + ((cityTy - viewTy) * tilePx).toFloat()

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(city.id) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val z = latestZoom
                                val pxPerTile = latestTilePx
                                val (curTx, curTy) = latLonToTile(viewLat, viewLon, z)
                                val nextTx = curTx - (dragAmount.x / pxPerTile)
                                val nextTy = curTy - (dragAmount.y / pxPerTile)
                                val (newLat, newLon) = tileToLatLon(nextTx, nextTy, z)
                                viewLat = newLat
                                viewLon = newLon
                            }
                        }
                ) {
                    // 1. Base map tiles (GSI Japanese Pale for Japan, CARTO HD @2x for global/fallback)
                    for (dy in -halfRows..halfRows) {
                        for (dx in -halfCols..halfCols) {
                            val tileX = (((centerTileX + dx) % nInt) + nInt) % nInt
                            val tileY = centerTileY + dy
                            if (tileY in 0 until nInt) {
                                val posX = (baseOriginX + dx * tilePx).roundToInt()
                                val posY = (baseOriginY + dy * tilePx).roundToInt()
                                val visible = posX + tilePx >= 0f && posX <= boxW &&
                                    posY + tilePx >= 0f && posY <= boxH
                                if (visible) {
                                    val tileKey = "$zoom/$tileX/$tileY"
                                    val useGsi = useJapanGsiBase && gsiFailedTiles[tileKey] != true
                                    val baseTileUrl = if (useGsi) {
                                        "https://cyberjapandata.gsi.go.jp/xyz/pale/$zoom/$tileX/$tileY.png"
                                    } else {
                                        "https://tile.openstreetmap.org/$zoom/$tileX/$tileY.png"
                                    }
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(baseTileUrl)
                                            .size(512)
                                            .build(),
                                        imageLoader = imageLoader,
                                        contentDescription = null,
                                        contentScale = ContentScale.FillBounds,
                                        onError = {
                                            if (useGsi) {
                                                gsiFailedTiles[tileKey] = true
                                            }
                                        },
                                        modifier = Modifier
                                            .offset { IntOffset(posX, posY) }
                                            .size(tileDp)
                                    )
                                }
                            }
                        }
                    }

                    // 2. RainViewer 512px HD radar overlay (aligned across all zoom levels)
                    if (host != null && currentFrame != null) {
                        for (dy in -rHalfRows..rHalfRows) {
                            for (dx in -rHalfCols..rHalfCols) {
                                val rTileX = (((radarCenterTileX + dx) % radarN) + radarN) % radarN
                                val rTileY = radarCenterTileY + dy
                                if (rTileY in 0 until radarN) {
                                    val posX = (radarOriginX + dx * radarTilePx).roundToInt()
                                    val posY = (radarOriginY + dy * radarTilePx).roundToInt()
                                    val visible = posX + radarTilePx >= 0f && posX <= boxW &&
                                        posY + radarTilePx >= 0f && posY <= boxH
                                    if (visible) {
                                        val radarUrl =
                                            "$host${currentFrame.path}/512/$radarZoom/$rTileX/$rTileY/2/1_1.png"
                                        AsyncImage(
                                            model = ImageRequest.Builder(context)
                                                .data(radarUrl)
                                                .size(512)
                                                .build(),
                                            imageLoader = imageLoader,
                                            contentDescription = null,
                                            contentScale = ContentScale.FillBounds,
                                            modifier = Modifier
                                                .offset { IntOffset(posX, posY) }
                                                .size(radarTileDp)
                                                .alpha(0.74f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. Anchored geographic city pin + perfectly centered floating city label
                    val markerHalfWidthPx = with(density) { 70.dp.toPx() }
                    val markerPinCenterYPx = with(density) { 18.dp.toPx() }
                    if (pinScreenX in -80f..(boxW + 80f) && pinScreenY in -80f..(boxH + 80f)) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(140.dp)
                                .offset {
                                    IntOffset(
                                        (pinScreenX - markerHalfWidthPx).roundToInt(),
                                        (pinScreenY - markerPinCenterYPx).roundToInt()
                                    )
                                }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                                )
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .padding(3.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                shadowElevation = 3.dp
                            ) {
                                Text(
                                    text = city.name,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    // 4. Top-left synced location badge (confirms GPS / city coordinates link)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (city.isCurrentLocation) {
                                    Icons.Rounded.MyLocation
                                } else {
                                    Icons.Rounded.LocationOn
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            val locPrefix = if (city.isCurrentLocation) "現在地連動" else "選択地点"
                            val detailSuffix = city.region?.takeIf { it.isNotBlank() && it != city.name }?.let { "・$it" }.orEmpty()
                            Text(
                                text = "$locPrefix: ${city.name}$detailSuffix",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // 5. Zoom controls + optional re-center button when dragged away
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            shadowElevation = 2.dp
                        ) {
                            IconButton(
                                onClick = onZoomIn,
                                enabled = zoom < MAX_ZOOM,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = stringResource(R.string.cd_radar_zoom_in),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            shadowElevation = 2.dp
                        ) {
                            IconButton(
                                onClick = onZoomOut,
                                enabled = zoom > MIN_ZOOM,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = stringResource(R.string.cd_radar_zoom_out),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        if (isPanned) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primary,
                                shadowElevation = 2.dp
                            ) {
                                IconButton(
                                    onClick = {
                                        viewLat = city.latitude
                                        viewLon = city.longitude
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MyLocation,
                                        contentDescription = stringResource(R.string.cd_radar_recenter),
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 6. Legend pill (bottom-left)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Black.copy(alpha = 0.58f),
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

                    // 7. Attribution badge (bottom-right, required for GSI / CARTO / RainViewer)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.45f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    ) {
                        val sourceLabel = if (useJapanGsiBase) "地理院タイル / RainViewer" else "OSM / RainViewer"
                        Text(
                            text = "$sourceLabel · z$zoom",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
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

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "地図をドラッグして周辺の雨雲も確認できます",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(6.dp))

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
                    FilledTonalButton(
                        onClick = onTogglePlay,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("radar_play_button")
                    ) {
                        Icon(
                            imageVector = if (radarState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.cd_radar_play_pause),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (radarState.isPlaying) "停止" else "再生",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Slider(
                            value = radarState.selectedFrameIndex.toFloat(),
                            onValueChange = { onSelectFrame(it.roundToInt()) },
                            valueRange = 0f..(frames.lastIndex.coerceAtLeast(1)).toFloat(),
                            steps = (frames.size - 2).coerceAtLeast(0),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("radar_slider")
                        )
                        val fmt = remember { SimpleDateFormat("HH:mm", Locale.JAPAN) }
                        val firstLabel = remember(frames.first()) { fmt.format(Date(frames.first().timestampSec * 1000L)) }
                        val midLabel = remember(frames[frames.size / 2]) { fmt.format(Date(frames[frames.size / 2].timestampSec * 1000L)) }
                        val lastLabel = remember(frames.last()) { fmt.format(Date(frames.last().timestampSec * 1000L)) }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(firstLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(midLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(lastLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "強さ:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        RadarLegendSwatch(Color(0xFF88D8F7), "弱")
                        RadarLegendSwatch(Color(0xFF2196F3), "中")
                        RadarLegendSwatch(Color(0xFFFFEB3B), "強")
                        RadarLegendSwatch(Color(0xFFF44336), "激しい雨")
                    }
                    Text(
                        text = if (useJapanGsiBase) "地理院 / RainViewer" else "OSM / RainViewer",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun RadarLegendSwatch(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 12.dp, height = 7.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun latLonToTile(lat: Double, lon: Double, zoom: Int): Pair<Double, Double> {
    val n = 2.0.pow(zoom.toDouble())
    val x = ((lon + 180.0) / 360.0) * n
    val latRad = Math.toRadians(lat.coerceIn(-85.0, 85.0))
    val y = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n
    return x to y
}

private fun tileToLatLon(x: Double, y: Double, zoom: Int): Pair<Double, Double> {
    val n = 2.0.pow(zoom.toDouble())
    val lon = (((x / n) * 360.0 - 180.0) + 540.0) % 360.0 - 180.0
    val clampedY = y.coerceIn(0.0, n)
    val latRad = atan(sinh(PI * (1.0 - 2.0 * clampedY / n)))
    val lat = Math.toDegrees(latRad).coerceIn(-85.0, 85.0)
    return lat to lon
}
