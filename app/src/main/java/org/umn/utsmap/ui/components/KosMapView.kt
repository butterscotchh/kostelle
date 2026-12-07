package org.umn.utsmap.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.view.MotionEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.umn.utsmap.data.model.Kos
import org.umn.utsmap.location.LocationHelper
import org.umn.utsmap.location.UserCoordinates
import org.umn.utsmap.ui.theme.EarthyBrown
import org.umn.utsmap.ui.theme.MutedGreenDark
import org.umn.utsmap.ui.theme.OutlineBorder
import java.io.File
import kotlin.math.max

@SuppressLint("ClickableViewAccessibility")
@Composable
fun KosMapView(
    kosList: List<Kos>,
    userCoordinates: UserCoordinates? = null,
    selectedKosId: Int? = null,
    isSingleKosMode: Boolean = false,
    onKosMarkerClick: ((Kos) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestMarkerClick by rememberUpdatedState(onKosMarkerClick)

    val mapView = remember(context) {
        initOsmDroidConfig(context)
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            isTilesScaledToDpi = true
            minZoomLevel = 4.0
            maxZoomLevel = 19.5
            setOnTouchListener { view, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN,
                    MotionEvent.ACTION_MOVE -> view.parent?.requestDisallowInterceptTouchEvent(true)
                    MotionEvent.ACTION_UP,
                    MotionEvent.ACTION_CANCEL -> view.parent?.requestDisallowInterceptTouchEvent(false)
                }
                false
            }
        }
    }

    val kosPinDrawable = remember(context) {
        createPinDrawable(
            context = context,
            fillColor = EarthyBrown.toArgb(),
            strokeColor = android.graphics.Color.WHITE
        )
    }
    val selectedPinDrawable = remember(context) {
        createPinDrawable(
            context = context,
            fillColor = MutedGreenDark.toArgb(),
            strokeColor = android.graphics.Color.WHITE,
            scale = 1.18f
        )
    }
    val userPinDrawable = remember(context) {
        createUserDotDrawable(context)
    }

    DisposableEffect(lifecycleOwner, mapView) {
        mapView.onResume()
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onDetach()
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .testTag("osm_map_view"),
            factory = { mapView },
            update = { mv ->
                mv.overlays.clear()

                kosList.forEach { kos ->
                    val isSelected = selectedKosId == kos.id || (isSingleKosMode && kosList.size == 1)
                    val marker = Marker(mv).apply {
                        position = GeoPoint(kos.latitude, kos.longitude)
                        title = kos.name
                        snippet = "${kos.price} · ${LocationHelper.formatCoordinates(kos.latitude, kos.longitude)}"
                        icon = if (isSelected) selectedPinDrawable else kosPinDrawable
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        setOnMarkerClickListener { m, _ ->
                            m.showInfoWindow()
                            latestMarkerClick?.invoke(kos)
                            true
                        }
                    }
                    mv.overlays.add(marker)
                    if (isSelected && selectedKosId != null && mv.isAttachedToWindow) {
                        marker.showInfoWindow()
                    }
                }

                userCoordinates?.let { coords ->
                    val userMarker = Marker(mv).apply {
                        position = GeoPoint(coords.latitude, coords.longitude)
                        title = "Lokasi GPS Anda"
                        snippet = LocationHelper.formatCoordinates(coords.latitude, coords.longitude)
                        icon = userPinDrawable
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    }
                    mv.overlays.add(userMarker)
                }

                val focusKey = buildFocusKey(kosList, selectedKosId, isSingleKosMode)
                if (mv.tag != focusKey) {
                    mv.tag = focusKey
                    focusMapCamera(
                        mapView = mv,
                        kosList = kosList,
                        selectedKosId = selectedKosId,
                        isSingleKosMode = isSingleKosMode
                    )
                }

                mv.invalidate()
            }
        )

        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp),
            shape = RoundedCornerShape(8.dp),
            color = Color.White.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, OutlineBorder)
        ) {
            Text(
                text = if (isSingleKosMode && kosList.size == 1) {
                    val k = kosList.first()
                    LocationHelper.formatCoordinates(k.latitude, k.longitude)
                } else {
                    "${kosList.size} titik kos · OpenStreetMap"
                },
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = EarthyBrown
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.White.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, OutlineBorder),
                shadowElevation = 2.dp
            ) {
                Column {
                    IconButton(
                        onClick = { mapView.controller.zoomIn() },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Perbesar peta",
                            tint = EarthyBrown,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = { mapView.controller.zoomOut() },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "Perkecil peta",
                            tint = EarthyBrown,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (userCoordinates != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, OutlineBorder),
                        shadowElevation = 2.dp
                    ) {
                        IconButton(
                            onClick = {
                                mapView.controller.apply {
                                    setZoom(16.0)
                                    animateTo(GeoPoint(userCoordinates.latitude, userCoordinates.longitude))
                                }
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MyLocation,
                                contentDescription = "Fokus ke lokasi GPS Anda",
                                tint = MutedGreenDark,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, OutlineBorder),
                    shadowElevation = 2.dp
                ) {
                    IconButton(
                        onClick = {
                            focusMapCamera(
                                mapView = mapView,
                                kosList = kosList,
                                selectedKosId = selectedKosId,
                                isSingleKosMode = isSingleKosMode
                            )
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CenterFocusStrong,
                            contentDescription = "Fokus ke pin kos",
                            tint = EarthyBrown,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun initOsmDroidConfig(context: Context) {
    val appContext = context.applicationContext
    val config = Configuration.getInstance()
    val cacheRoot = File(appContext.cacheDir, "osmdroid").apply { mkdirs() }
    val tileCache = File(cacheRoot, "tiles").apply { mkdirs() }
    config.userAgentValue = "${appContext.packageName}/1.0"
    config.osmdroidBasePath = cacheRoot
    config.osmdroidTileCache = tileCache
}

private fun buildFocusKey(
    kosList: List<Kos>,
    selectedKosId: Int?,
    isSingleKosMode: Boolean
): String {
    val coordsHash = kosList.joinToString("|") { "${it.id}:${it.latitude},${it.longitude}" }
    return "$isSingleKosMode:$selectedKosId:$coordsHash"
}

private fun focusMapCamera(
    mapView: MapView,
    kosList: List<Kos>,
    selectedKosId: Int?,
    isSingleKosMode: Boolean
) {
    if (kosList.isEmpty()) return
    val targetKos = selectedKosId?.let { id -> kosList.find { it.id == id } }

    if (isSingleKosMode || kosList.size == 1 || targetKos != null) {
        val k = targetKos ?: kosList.first()
        val point = GeoPoint(k.latitude, k.longitude)
        mapView.controller.setZoom(16.5)
        mapView.controller.setCenter(point)
        return
    }

    val points = kosList.map { GeoPoint(it.latitude, it.longitude) }
    val minLat = points.minOf { it.latitude }
    val maxLat = points.maxOf { it.latitude }
    val minLon = points.minOf { it.longitude }
    val maxLon = points.maxOf { it.longitude }

    if (maxLat - minLat < 0.0005 && maxLon - minLon < 0.0005) {
        mapView.controller.setZoom(16.0)
        mapView.controller.setCenter(points.first())
        return
    }

    val latPad = max((maxLat - minLat) * 0.25, 0.002)
    val lonPad = max((maxLon - minLon) * 0.25, 0.002)
    val box = BoundingBox(
        maxLat + latPad,
        maxLon + lonPad,
        minLat - latPad,
        minLon - lonPad
    )

    mapView.post {
        if (mapView.width > 0 && mapView.height > 0) {
            mapView.zoomToBoundingBox(box, false, 32)
        } else {
            val center = GeoPoint((minLat + maxLat) / 2.0, (minLon + maxLon) / 2.0)
            mapView.controller.setZoom(14.5)
            mapView.controller.setCenter(center)
        }
    }
}

private fun createPinDrawable(
    context: Context,
    fillColor: Int,
    strokeColor: Int,
    scale: Float = 1f
): Drawable {
    val density = context.resources.displayMetrics.density
    val widthPx = (30 * density * scale).toInt().coerceAtLeast(24)
    val heightPx = (38 * density * scale).toInt().coerceAtLeast(30)
    val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val cx = widthPx / 2f
    val radius = widthPx * 0.40f
    val cy = radius + 2f * density

    val pinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor
        style = Paint.Style.FILL
    }
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = strokeColor
        style = Paint.Style.STROKE
        strokeWidth = 2.2f * density
    }
    val innerDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }

    val tailPath = Path().apply {
        moveTo(cx - radius * 0.72f, cy + radius * 0.45f)
        lineTo(cx, heightPx - 2f * density)
        lineTo(cx + radius * 0.72f, cy + radius * 0.45f)
        close()
    }

    canvas.drawPath(tailPath, pinPaint)
    canvas.drawCircle(cx, cy, radius, pinPaint)
    canvas.drawCircle(cx, cy, radius, strokePaint)
    canvas.drawCircle(cx, cy, radius * 0.36f, innerDotPaint)

    return BitmapDrawable(context.resources, bitmap)
}

private fun createUserDotDrawable(context: Context): Drawable {
    val density = context.resources.displayMetrics.density
    val sizePx = (24 * density).toInt().coerceAtLeast(20)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val c = sizePx / 2f
    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(65, 25, 118, 210)
    }
    val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
    }
    val bluePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(25, 118, 210)
    }

    canvas.drawCircle(c, c, c, haloPaint)
    canvas.drawCircle(c, c, c * 0.62f, whitePaint)
    canvas.drawCircle(c, c, c * 0.44f, bluePaint)

    return BitmapDrawable(context.resources, bitmap)
}
