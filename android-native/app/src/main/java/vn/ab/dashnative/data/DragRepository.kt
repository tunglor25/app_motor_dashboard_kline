package vn.ab.dashnative.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private const val MAX_RUNS = 20
private const val FILE_NAME = "drag_runs.json"

// Luu lich su cac lan do gia toc, tuong tu TripRepository. Kyc luc ca nhan =
// run co to60Ms nho nhat trong lich su (chi tinh cac run da dat toi 60km/h).
class DragRepository(private val context: Context) {
    private val gson = Gson()
    private val file: File get() = File(context.filesDir, FILE_NAME)

    suspend fun save(run: DragRun) = withContext(Dispatchers.IO) {
        val all = readAll() + run
        val capped = if (all.size > MAX_RUNS) all.sortedBy { it.timestamp }.takeLast(MAX_RUNS) else all
        writeAll(capped)
    }

    suspend fun getBest(): DragRun? = withContext(Dispatchers.IO) {
        readAll().filter { it.to60Ms != null }.minByOrNull { it.to60Ms!! }
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        if (file.exists()) file.delete()
    }

    private fun readAll(): List<DragRun> {
        if (!file.exists()) return emptyList()
        return try {
            val type = object : TypeToken<List<DragRun>>() {}.type
            gson.fromJson<List<DragRun>>(file.readText(), type) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun writeAll(runs: List<DragRun>) {
        file.writeText(gson.toJson(runs))
    }
}
