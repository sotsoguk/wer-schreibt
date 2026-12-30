package uk.sotsog.werschreibt.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import uk.sotsog.werschreibt.domain.GameLocation
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Kostenlose, API-Key-freie OpenStreetMap-Geosuche (Photon von Komoot mit Nominatim-Fallback).
 */
object GeoSearchService {

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun search(query: String, limit: Int = 5): Result<List<GameLocation>> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext Result.success(emptyList())

        val photonResult = runCatching { searchPhoton(trimmed, limit) }
        if (photonResult.isSuccess && !photonResult.getOrNull().isNullOrEmpty()) {
            return@withContext photonResult
        }

        runCatching { searchNominatim(trimmed, limit) }
    }

    private fun searchPhoton(query: String, limit: Int): List<GameLocation> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = URL("https://photon.komoot.io/api/?q=$encoded&limit=$limit&lang=de")
        val body = fetchText(url)
        val root = json.parseToJsonElement(body).jsonObject
        val features = root["features"]?.jsonArray ?: return emptyList()

        return features.mapNotNull { element ->
            val obj = element.jsonObject
            val coords = obj["geometry"]?.jsonObject?.get("coordinates")?.jsonArray ?: return@mapNotNull null
            val lon = coords.getOrNull(0)?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
            val lat = coords.getOrNull(1)?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
            val props = obj["properties"]?.jsonObject ?: JsonObject(emptyMap())
            val label = buildPhotonLabel(props)
            if (label.isBlank()) null else GameLocation(name = label, latitude = lat, longitude = lon)
        }.distinctBy { "${it.name}|${"%.4f".format(it.latitude)}|${"%.4f".format(it.longitude)}" }
    }

    private fun buildPhotonLabel(props: JsonObject): String {
        val name = props["name"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
        val street = props["street"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
        val houseNumber = props["housenumber"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
        val city = props["city"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
            ?: props["town"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
            ?: props["village"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
            ?: props["municipality"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
        val state = props["state"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
        val country = props["country"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }

        val streetLine = listOfNotNull(street, houseNumber).joinToString(" ").takeIf { it.isNotBlank() }
        val parts = linkedSetOf<String>()
        if (name != null) parts.add(name)
        if (streetLine != null && streetLine != name) parts.add(streetLine)
        if (city != null && city != name) parts.add(city)
        if (parts.size < 2 && state != null) parts.add(state)
        if (parts.size < 2 && country != null) parts.add(country)
        return parts.joinToString(", ")
    }

    private fun searchNominatim(query: String, limit: Int): List<GameLocation> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = URL("https://nominatim.openstreetmap.org/search?format=json&limit=$limit&accept-language=de&q=$encoded")
        val body = fetchText(url)
        val array: JsonArray = json.parseToJsonElement(body).jsonArray

        return array.mapNotNull { element ->
            val obj = element.jsonObject
            val lat = obj["lat"]?.jsonPrimitive?.content?.toDoubleOrNull() ?: return@mapNotNull null
            val lon = obj["lon"]?.jsonPrimitive?.content?.toDoubleOrNull() ?: return@mapNotNull null
            val rawName = obj["display_name"]?.jsonPrimitive?.content?.trim().orEmpty()
            if (rawName.isBlank()) return@mapNotNull null
            // Kürze sehr lange Nominatim-Adressen auf die ersten 3 Bestandteile
            val shortName = rawName.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(3).joinToString(", ")
            GameLocation(name = shortName, latitude = lat, longitude = lon)
        }
    }

    private fun fetchText(url: URL): String {
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("User-Agent", "WerSchreibtApp/1.5 (Android Schafkopf Scorekeeper)")
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
