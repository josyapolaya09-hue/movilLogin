package com.example.movillogin.util

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

object CloudTime {
    private val client = OkHttpClient()
    val limaTimeZone: TimeZone = TimeZone.getTimeZone("America/Lima")

    suspend fun getNetworkTime(): Date = withContext(Dispatchers.IO) {
        // Intento 1: WorldTimeAPI (Lima)
        try {
            val request = Request.Builder()
                .url("https://worldtimeapi.org/api/timezone/America/Lima")
                .build()
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val json = JSONObject(response.body?.string() ?: "")
                    val unixtime = json.getLong("unixtime")
                    return@withContext Date(unixtime * 1000)
                }
            }
        } catch (e: Exception) {
            Log.e("CloudTime", "Error WorldTimeAPI: ${e.message}")
        }

        // Intento 2: TimeAPI (Alternativa)
        try {
            val request = Request.Builder()
                .url("https://timeapi.io/api/Time/current/zone?timeZone=America/Lima")
                .build()
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val json = JSONObject(response.body?.string() ?: "")
                    val dateTime = json.getString("dateTime")
                    // Formato: 2023-10-27T10:00:00.000000
                    val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
                    sdf.timeZone = limaTimeZone
                    return@withContext sdf.parse(dateTime) ?: Date()
                }
            }
        } catch (e: Exception) {
            Log.e("CloudTime", "Error TimeAPI: ${e.message}")
        }

        // Intento 3: Google Headers
        try {
            val request = Request.Builder()
                .url("https://www.google.com")
                .method("HEAD", null)
                .build()
            client.newCall(request).execute().use { response ->
                val dateStr = response.header("Date")
                if (dateStr != null) {
                    val sdf = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss z", Locale.US)
                    sdf.timeZone = TimeZone.getTimeZone("GMT")
                    return@withContext sdf.parse(dateStr) ?: Date()
                }
            }
        } catch (e: Exception) {
            Log.e("CloudTime", "Error Google Header: ${e.message}")
        }

        return@withContext Date()
    }

    suspend fun getTimeZoneFromCoords(lat: Double, lng: Double, timestamp: Long): String = withContext(Dispatchers.IO) {
        try {
            val apiKey = "AIzaSyAmxdGv06_l6v4rCIGtBmDNfNALpFp5sg4"
            val url = "https://maps.googleapis.com/maps/api/timezone/json?location=$lat,$lng&timestamp=${timestamp / 1000}&key=$apiKey"
            
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val json = JSONObject(response.body?.string() ?: "")
                    if (json.getString("status") == "OK") {
                        return@withContext json.getString("timeZoneId")
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return@withContext "America/Lima"
    }

    fun formatLima(date: Date, pattern: String): String {
        val sdf = SimpleDateFormat(pattern, Locale.getDefault())
        sdf.timeZone = limaTimeZone
        return sdf.format(date)
    }
}
