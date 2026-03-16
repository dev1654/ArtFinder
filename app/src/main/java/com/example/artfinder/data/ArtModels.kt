package com.example.artfinder.data

import com.google.gson.annotations.SerializedName

data class ArtResponse(
    val data: List<Artwork>,
    val config: Config
)

data class Config(
    @SerializedName("iiif_url") val iiifUrl: String
)

data class Artwork(
    val id: Int,
    val title: String,
    @SerializedName("artist_display") val artistDisplay: String?,
    @SerializedName("place_of_origin") val origin: String?,
    @SerializedName("image_id") val imageId: String?,
    @SerializedName("artwork_type_title") val type: String?,

    val latitude: Double?,
    val longitude: Double?
) {
    fun getImageUrl(baseUrl: String?): String {
        return if (imageId != null && baseUrl != null) {
            "$baseUrl/$imageId/full/843,/0/default.jpg"
        } else {
            ""
        }
    }
}