package com.example.data.spotify

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url

interface SpotifyAccountsApi {
    @FormUrlEncoded
    @POST("api/token")
    suspend fun exchangeCodeForToken(
        @Field("grant_type") grantType: String = "authorization_code",
        @Field("code") code: String,
        @Field("redirect_uri") redirectUri: String,
        @Field("client_id") clientId: String,
        @Field("code_verifier") codeVerifier: String
    ): Response<ResponseBody>

    @FormUrlEncoded
    @POST("api/token")
    suspend fun refreshAccessToken(
        @Field("grant_type") grantType: String = "refresh_token",
        @Field("refresh_token") refreshToken: String,
        @Field("client_id") clientId: String
    ): Response<ResponseBody>
}

interface SpotifyWebApi {
    @GET("me")
    suspend fun getCurrentProfile(
        @Header("Authorization") bearer: String
    ): Response<ResponseBody>

    @GET("me/tracks")
    suspend fun getSavedTracks(
        @Header("Authorization") bearer: String,
        @Query("limit") limit: Int = 30
    ): Response<ResponseBody>

    @GET("me/playlists")
    suspend fun getUserPlaylists(
        @Header("Authorization") bearer: String,
        @Query("limit") limit: Int = 20
    ): Response<ResponseBody>

    @GET("playlists/{playlist_id}/tracks")
    suspend fun getPlaylistTracks(
        @Header("Authorization") bearer: String,
        @Path("playlist_id") playlistId: String,
        @Query("limit") limit: Int = 30
    ): Response<ResponseBody>

    @GET("search")
    suspend fun searchTracks(
        @Header("Authorization") bearer: String,
        @Query("q") query: String,
        @Query("type") type: String = "track",
        @Query("limit") limit: Int = 25
    ): Response<ResponseBody>
}

interface SpotifyPublicApi {
    @GET("oembed")
    suspend fun getOEmbed(
        @Query("url") spotifyUrl: String
    ): Response<ResponseBody>

    @GET
    suspend fun fetchHtml(
        @Url url: String
    ): Response<ResponseBody>
}
