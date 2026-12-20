package com.example.domain

data class PlacePreset(
    val name: String,
    val displayName: String,
    val lat: Double,
    val lon: Double,
)

data class CorridorPreset(
    val id: String,
    val label: String,
    val origin: PlacePreset,
    val destination: PlacePreset,
    val suggestedEtaMinutes: Int,
)

object KnownCorridors {
    val ELURU = PlacePreset("Eluru", "Eluru, Andhra Pradesh", 16.7107, 81.0952)
    val NUZVID = PlacePreset("Nuzvid", "Nuzvid, Andhra Pradesh", 16.7880, 80.8465)
    val HANUMAN_JUNCTION = PlacePreset("Hanuman Junction", "Hanuman Junction, Andhra Pradesh", 16.6331, 80.9617)
    val VIJAYAWADA = PlacePreset("Vijayawada", "Vijayawada, Andhra Pradesh", 16.5062, 80.6480)
    val GUDIVADA = PlacePreset("Gudivada", "Gudivada, Andhra Pradesh", 16.4352, 80.9924)
    val TADEPALLIGUDEM = PlacePreset("Tadepalligudem", "Tadepalligudem, Andhra Pradesh", 16.8147, 81.5266)

    val allPlaces: List<PlacePreset> = listOf(
        ELURU, NUZVID, HANUMAN_JUNCTION, VIJAYAWADA, GUDIVADA, TADEPALLIGUDEM
    )

    val presets: List<CorridorPreset> = listOf(
        CorridorPreset(
            id = "eluru_nuzvid",
            label = "Eluru → Nuzvid",
            origin = ELURU,
            destination = NUZVID,
            suggestedEtaMinutes = 55,
        ),
        CorridorPreset(
            id = "hanuman_eluru",
            label = "Hanuman Jn → Eluru",
            origin = HANUMAN_JUNCTION,
            destination = ELURU,
            suggestedEtaMinutes = 35,
        ),
        CorridorPreset(
            id = "nuzvid_vijayawada",
            label = "Nuzvid → Vijayawada",
            origin = NUZVID,
            destination = VIJAYAWADA,
            suggestedEtaMinutes = 70,
        ),
    )

    fun findByName(query: String): PlacePreset? {
        val cleaned = query.trim().lowercase()
        if (cleaned.isEmpty()) return null
        return allPlaces.firstOrNull {
            it.name.lowercase() == cleaned ||
                it.displayName.lowercase().startsWith(cleaned) ||
                cleaned.contains(it.name.lowercase())
        }
    }
}
