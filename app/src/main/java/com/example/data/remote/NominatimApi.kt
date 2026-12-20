package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class NominatimPlaceDto(
    val lat: String,
    val lon: String,
    @Json(name = "display_name") val displayName: String,
    val name: String? = null,
)

@JsonClass(generateAdapter = true)
data class NominatimReverseDto(
    @Json(name = "display_name") val displayName: String? = null,
    val address: NominatimAddressDto? = null,
)

@JsonClass(generateAdapter = true)
data class NominatimAddressDto(
    val village: String? = null,
    val town: String? = null,
    val city: String? = null,
    val suburb: String? = null,
    val county: String? = null,
    @Json(name = "state_district") val stateDistrict: String? = null,
    val state: String? = null,
) {
    fun shortLabel(): String? {
        val primary = village ?: town ?: city ?: suburb ?: county
        val secondary = stateDistrict ?: state
        return when {
            !primary.isNullOrBlank() && !secondary.isNullOrBlank() -> "$primary, $secondary"
            !primary.isNullOrBlank() -> primary
            !secondary.isNullOrBlank() -> secondary
            else -> null
        }
    }
}

interface NominatimApi {
    @GET("search")
    suspend fun searchPlace(
        @Query("q") query: String,
        @Query("format") format: String = "json",
        @Query("limit") limit: Int = 1,
        @Query("accept-language") acceptLanguage: String = "en",
    ): List<NominatimPlaceDto>

    @GET("reverse")
    suspend fun reverseGeocode(
        @Query("lat") latitude: Double,
        @Query("lon") longitude: Double,
        @Query("format") format: String = "json",
        @Query("zoom") zoom: Int = 14,
        @Query("accept-language") acceptLanguage: String = "en",
    ): NominatimReverseDto
}
