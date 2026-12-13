package vn.ab.dashnative.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import vn.ab.dashnative.data.RoutePoint
import java.io.File

/**
 * Real route map via OSMdroid (OpenStreetMap tiles, no API key needed) -- the web
 * app uses Leaflet + TomTom raster tiles, which need a browser + that API key;
 * this is the closest free native equivalent.
 */
@Composable
fun TripRouteMap(points: List<RoutePoint>, modifier: Modifier = Modifier) {
    if (points.size < 2) return
    val context = LocalContext.current

    val mapView = remember {
        Configuration.getInstance().apply {
            userAgentValue = context.packageName
            osmdroidBasePath = File(context.cacheDir, "osmdroid")
            osmdroidTileCache = File(osmdroidBasePath, "tiles")
        }
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
        }
    }

    AndroidView(
        modifier = modifier.fillMaxWidth().height(220.dp),
        factory = { mapView },
        update = { view ->
            view.overlays.clear()
            val geoPoints = points.map { GeoPoint(it.lat, it.lng) }
            view.overlays.add(
                Polyline().apply {
                    setPoints(geoPoints)
                    outlinePaint.color = android.graphics.Color.CYAN
                    outlinePaint.strokeWidth = 8f
                },
            )
            view.overlays.add(
                Marker(view).apply {
                    position = geoPoints.first()
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    title = "Start"
                },
            )
            view.overlays.add(
                Marker(view).apply {
                    position = geoPoints.last()
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    title = "Finish"
                },
            )
            view.zoomToBoundingBox(BoundingBox.fromGeoPoints(geoPoints), false, 60)
            view.invalidate()
        },
    )

    DisposableEffect(Unit) {
        mapView.onResume()
        onDispose {
            mapView.onPause()
            mapView.onDetach()
        }
    }
}
