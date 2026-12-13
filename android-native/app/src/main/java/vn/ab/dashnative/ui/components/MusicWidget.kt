package vn.ab.dashnative.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.ab.dashnative.music.MediaSessionReader
import vn.ab.dashnative.music.NowPlayingInfo
import vn.ab.dashnative.ui.theme.DashCyan
import vn.ab.dashnative.ui.theme.DashDim
import vn.ab.dashnative.ui.theme.ShareTechMono

private const val POLL_INTERVAL_MS = 2000L

/**
 * Native port of race.html's music FAB/popup: polls MediaSessionReader every 2s,
 * shows a floating button only while something with a title is playing/paused.
 */
@Composable
fun MusicWidget(reader: MediaSessionReader, modifier: Modifier = Modifier) {
    var info by remember { mutableStateOf(NowPlayingInfo()) }
    var showPopup by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        while (true) {
            info = withContext(Dispatchers.IO) { reader.getPlayingInfo() }
            delay(POLL_INTERVAL_MS)
        }
    }

    if (info.title.isBlank()) return

    Box(modifier = modifier) {
        MusicFab(info = info, onClick = { showPopup = true })
        if (showPopup) {
            MusicPopup(
                info = info,
                onDismiss = { showPopup = false },
                onTogglePlay = {
                    scope.launch {
                        withContext(Dispatchers.IO) {
                            if (info.isPlaying) reader.pause() else reader.play()
                        }
                        delay(300)
                        info = withContext(Dispatchers.IO) { reader.getPlayingInfo() }
                    }
                },
                onPrev = { scope.launch { withContext(Dispatchers.IO) { reader.prev() } } },
                onNext = { scope.launch { withContext(Dispatchers.IO) { reader.next() } } },
            )
        }
    }
}

@Composable
private fun MusicFab(info: NowPlayingInfo, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = "🎵", fontSize = 20.sp)
    }
}

@Composable
private fun MusicPopup(
    info: NowPlayingInfo,
    onDismiss: () -> Unit,
    onTogglePlay: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .padding(24.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0D0F14))
                .clickable(enabled = false) {}
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val art = remember(info.albumArt) { decodeDataUri(info.albumArt) }
            if (art != null) {
                Image(
                    bitmap = art,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(120.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.06f)),
                )
            }
            Text(
                text = info.title,
                color = Color.White,
                fontFamily = ShareTechMono,
                fontSize = 16.sp,
                modifier = Modifier.padding(top = 12.dp),
            )
            Text(text = info.artist, color = DashDim, fontFamily = ShareTechMono, fontSize = 12.sp)

            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                modifier = Modifier.padding(top = 16.dp),
            ) {
                Text(text = "⏮", fontSize = 24.sp, color = Color.White, modifier = Modifier.clickable(onClick = onPrev))
                Text(
                    text = if (info.isPlaying) "⏸" else "▶",
                    fontSize = 24.sp,
                    color = DashCyan,
                    modifier = Modifier.clickable(onClick = onTogglePlay),
                )
                Text(text = "⏭", fontSize = 24.sp, color = Color.White, modifier = Modifier.clickable(onClick = onNext))
            }
        }
    }
}

private fun decodeDataUri(dataUri: String?): androidx.compose.ui.graphics.ImageBitmap? {
    if (dataUri.isNullOrBlank()) return null
    return try {
        val base64 = dataUri.substringAfter(",", "")
        if (base64.isEmpty()) return null
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    } catch (e: IllegalArgumentException) {
        null
    }
}
