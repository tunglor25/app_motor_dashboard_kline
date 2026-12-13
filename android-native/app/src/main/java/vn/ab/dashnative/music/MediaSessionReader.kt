package vn.ab.dashnative.music

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.util.Base64
import androidx.core.app.NotificationManagerCompat
import java.io.ByteArrayOutputStream

private const val MAX_ART_SIZE = 120
private const val JPEG_QUALITY = 70

/**
 * Native port of android/app/.../plugins/MediaControlPlugin.java (Capacitor plugin).
 * No content interception -- reads whatever app currently owns the active MediaSession,
 * gated by the user granting notification-listener access to PlaybackAccessListener.
 */
class MediaSessionReader(private val context: Context) {

    fun isNotificationAccessGranted(): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

    private fun activeController(): MediaController? {
        if (!isNotificationAccessGranted()) return null
        val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return null
        val component = ComponentName(context, PlaybackAccessListener::class.java)
        return try {
            manager.getActiveSessions(component).firstOrNull()
        } catch (e: SecurityException) {
            null
        }
    }

    fun getPlayingInfo(): NowPlayingInfo {
        val controller = activeController() ?: return NowPlayingInfo()
        val metadata = controller.metadata ?: return NowPlayingInfo(packageName = controller.packageName ?: "")
        val art = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        return NowPlayingInfo(
            title = metadata.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "",
            artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: "",
            album = metadata.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: "",
            albumArt = art?.let(::bitmapToDataUri),
            packageName = controller.packageName ?: "",
            isPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING,
        )
    }

    fun play() { activeController()?.transportControls?.play() }
    fun pause() { activeController()?.transportControls?.pause() }
    fun next() { activeController()?.transportControls?.skipToNext() }
    fun prev() { activeController()?.transportControls?.skipToPrevious() }

    private fun bitmapToDataUri(bitmap: Bitmap): String {
        val scale = MAX_ART_SIZE.toFloat() / maxOf(bitmap.width, bitmap.height)
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true,
            )
        } else bitmap
        val stream = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, stream)
        return "data:image/jpeg;base64," + Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
    }
}
