package com.example.data.social

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface SocialImportApiService {
    @GET("https://www.tiktok.com/oembed")
    suspend fun getTikTokOEmbed(
        @Query("url") url: String
    ): Response<ResponseBody>

    @GET("https://graph.facebook.com/v20.0/instagram_oembed")
    suspend fun getInstagramOEmbed(
        @Query("url") url: String,
        @Query("access_token") accessToken: String
    ): Response<ResponseBody>

    @GET("https://graph.facebook.com/v20.0/oembed_video")
    suspend fun getFacebookVideoOEmbed(
        @Query("url") url: String,
        @Query("access_token") accessToken: String
    ): Response<ResponseBody>

    @GET("https://graph.facebook.com/v20.0/oembed_post")
    suspend fun getFacebookPostOEmbed(
        @Query("url") url: String,
        @Query("access_token") accessToken: String
    ): Response<ResponseBody>
}
