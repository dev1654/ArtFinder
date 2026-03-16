package com.example.artfinder.data

import retrofit2.http.GET
import retrofit2.http.Query

interface ArtApiService {
    // Search Functionality
    @GET("api/v1/artworks/search")
    suspend fun searchArtworks(
        @Query("q") query: String,
        @Query("fields") fields: String = "id,title,artist_display,image_id,place_of_origin,artwork_type_title,latitude,longitude",
        @Query("limit") limit: Int = 20
    ): ArtResponse

    // Default List
    @GET("api/v1/artworks")
    suspend fun getArtworks(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20,
        @Query("fields") fields: String = "id,title,artist_display,image_id,place_of_origin,artwork_type_title,latitude,longitude"
    ): ArtResponse
}