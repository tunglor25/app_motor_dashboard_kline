package vn.ab.dashnative.data

enum class LogCategory(val label: String) {
    BLE("BLE"),
    KLINE("K-LINE"),
    PACKET("RAW HEX"),
    WARN("CẢNH BÁO"),
    AUDIO("ÂM THANH"),
}

data class AppLogEntry(
    val id: Long,
    val timestamp: String,
    val category: LogCategory,
    val title: String,
    val detail: String = "",
    val isError: Boolean = false,
)
