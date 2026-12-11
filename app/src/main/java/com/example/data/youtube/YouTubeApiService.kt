package com.example.data.youtube

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface YouTubePublicApi {
    @GET("oembed")
    suspend fun getOEmbed(
        @Query("url") url: String,
        @Query("format") format: String = "json"
    ): Response<ResponseBody>

    @GET("feeds/videos.xml")
    suspend fun getChannelFeed(
        @Query("channel_id") channelId: String
    ): Response<ResponseBody>

    @GET("feeds/videos.xml")
    suspend fun getPlaylistFeed(
        @Query("playlist_id") playlistId: String
    ): Response<ResponseBody>
}

interface YouTubeDataApi {
    @GET("search")
    suspend fun searchVideos(
        @Query("part") part: String = "snippet",
        @Query("type") type: String = "video",
        @Query("maxResults") maxResults: Int = 15,
        @Query("q") query: String,
        @Query("key") apiKey: String
    ): Response<ResponseBody>
}
