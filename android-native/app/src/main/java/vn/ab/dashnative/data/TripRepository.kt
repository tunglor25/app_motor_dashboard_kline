package vn.ab.dashnative.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private const val MAX_TRIPS = 50
private const val FILE_NAME = "trip_history.json"

/** Local JSON persistence mirroring trip_tracker.js's localStorage['trip_history'] (capped at 50). */
class TripRepository(private val context: Context) {
    private val gson = Gson()
    private val file: File get() = File(context.filesDir, FILE_NAME)

    suspend fun getAllTrips(): List<TripRecord> = withContext(Dispatchers.IO) {
        readAll().sortedByDescending { it.startTime }
    }

    suspend fun getTripById(id: String): TripRecord? = withContext(Dispatchers.IO) {
        readAll().find { it.id == id }
    }

    suspend fun save(trip: TripRecord) = withContext(Dispatchers.IO) {
        val all = readAll() + trip
        val capped = if (all.size > MAX_TRIPS) all.sortedBy { it.startTime }.takeLast(MAX_TRIPS) else all
        writeAll(capped)
    }

    suspend fun deleteTrip(id: String) = withContext(Dispatchers.IO) {
        writeAll(readAll().filterNot { it.id == id })
    }

    suspend fun clearAllTrips() = withContext(Dispatchers.IO) {
        if (file.exists()) file.delete()
    }

    private fun readAll(): List<TripRecord> {
        if (!file.exists()) return emptyList()
        return try {
            val type = object : TypeToken<List<TripRecord>>() {}.type
            gson.fromJson<List<TripRecord>>(file.readText(), type) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun writeAll(trips: List<TripRecord>) {
        file.writeText(gson.toJson(trips))
    }
}
