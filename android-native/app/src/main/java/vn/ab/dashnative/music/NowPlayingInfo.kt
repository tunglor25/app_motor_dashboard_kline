package vn.ab.dashnative.music

data class NowPlayingInfo(
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val albumArt: String? = null, // "data:image/jpeg;base64,..." or null -- same format as the Android Capacitor plugin
    val packageName: String = "",
    val isPlaying: Boolean = false,
)
