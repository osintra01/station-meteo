package com.meteo.station

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private fun JSONArray.maxD(): Double {
    var m = -1e9
    for (i in 0 until length()) m = maxOf(m, optDouble(i, 0.0))
    return m
}

private fun JSONArray.minD(): Double {
    var m = 1e9
    for (i in 0 until length()) m = minOf(m, optDouble(i, 0.0))
    return m
}

object Weather {

    private val CODES = mapOf(
        0 to "Ciel dégagé ☀️", 1 to "Plutôt dégagé 🌤️", 2 to "Partiellement nuageux ⛅",
        3 to "Couvert ☁️", 45 to "Brouillard 🌫️", 48 to "Brouillard givrant 🌫️",
        51 to "Bruine légère 🌦️", 53 to "Bruine 🌦️", 55 to "Bruine forte 🌧️",
        61 to "Pluie légère 🌦️", 63 to "Pluie 🌧️", 65 to "Pluie forte 🌧️",
        66 to "Pluie verglaçante 🧊", 67 to "Pluie verglaçante forte 🧊",
        71 to "Neige légère 🌨️", 73 to "Neige ❄️", 75 to "Neige forte ❄️",
        77 to "Grains de neige ❄️", 80 to "Averses légères 🌦️", 81 to "Averses 🌧️",
        82 to "Averses violentes ⛈️", 85 to "Averses de neige 🌨️",
        86 to "Fortes averses de neige 🌨️", 95 to "Orage ⛈️",
        96 to "Orage avec grêle ⛈️", 99 to "Orage violent avec grêle ⛈️"
    )

    private fun fetch(url: String): JSONObject {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 20000
        c.readTimeout = 20000
        try {
            return JSONObject(c.inputStream.bufferedReader().readText())
        } finally {
            c.disconnect()
        }
    }

    private fun r(x: Double): String = Math.round(x).toString()

    private fun habits(ressenti: Double, proba: Double, mm: Double, rafales: Double, uv: Double, code: Int): List<String> {
        val l = mutableListOf<String>()
        when {
            ressenti < 0 -> l.add("🧥 Gros manteau, bonnet, gants, écharpe, pull chaud")
            ressenti < 8 -> l.add("🧥 Manteau chaud, pull, écharpe")
            ressenti < 14 -> l.add("🧥 Veste + pull, pantalon long")
            ressenti < 19 -> l.add("👕 Sweat ou pull léger, pantalon")
            ressenti < 25 -> l.add("👕 T-shirt, petite veste légère au cas où")
            ressenti < 30 -> l.add("🩳 Tenue légère : T-shirt, short ou robe")
            else -> l.add("🩳 Très léger et clair, bois beaucoup d'eau 💧")
        }
        if (proba >= 50 || mm >= 0.2) l.add("☂️ Parapluie ou imperméable, chaussures étanches")
        if (rafales >= 40) l.add("💨 Coupe-vent conseillé (rafales fortes)")
        if (uv >= 6) l.add("🕶️ Lunettes, casquette et crème solaire (UV élevés)")
        if (code >= 95) l.add("⚠️ Orage : évite de rester dehors")
        return l
    }

    fun buildMessage(ville: String, lat: Double, lon: Double): Pair<String, String> {
        val d = fetch(
            "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,apparent_temperature,relative_humidity_2m," +
                "precipitation,weather_code,wind_speed_10m,wind_gusts_10m" +
                "&hourly=apparent_temperature,precipitation_probability,precipitation," +
                "wind_gusts_10m,uv_index,weather_code" +
                "&forecast_hours=2&timezone=auto"
        )
        val c = d.getJSONObject("current")
        val h = d.getJSONObject("hourly")

        val ressenti = minOf(c.getDouble("apparent_temperature"), h.getJSONArray("apparent_temperature").minD())
        val proba = h.getJSONArray("precipitation_probability").maxD()
        val mm = maxOf(c.getDouble("precipitation"), h.getJSONArray("precipitation").maxD())
        val rafales = maxOf(c.getDouble("wind_gusts_10m"), h.getJSONArray("wind_gusts_10m").maxD())
        val uv = h.getJSONArray("uv_index").maxD()
        val code = maxOf(c.getInt("weather_code"), h.getJSONArray("weather_code").maxD().toInt())

        val heure = c.getString("time").takeLast(5)
        val desc = CODES[c.getInt("weather_code")] ?: "Météo inconnue"

        val titre = "📍 $ville $heure · ${r(c.getDouble("temperature_2m"))}°C · $desc"
        val corps = buildString {
            append("🌡️ Température : ${r(c.getDouble("temperature_2m"))}°C (ressenti ${r(c.getDouble("apparent_temperature"))}°C)\n")
            append("💧 Humidité : ${r(c.getDouble("relative_humidity_2m"))}%\n")
            append("🌧️ Pluie dans l'heure : ${r(proba)}% (${mm} mm)\n")
            append("💨 Vent : ${r(c.getDouble("wind_speed_10m"))} km/h (rafales ${r(rafales)} km/h)\n")
            append("🔆 Indice UV : ${r(uv)}\n\n")
            append("👔 À prévoir :\n")
            append(habits(ressenti, proba, mm, rafales, uv, code).joinToString("\n"))
        }
        return Pair(titre, corps)
    }
}
