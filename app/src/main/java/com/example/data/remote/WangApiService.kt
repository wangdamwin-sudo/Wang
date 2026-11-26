package com.example.data.remote

import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path

interface WangApiService {
    @GET("api/health")
    suspend fun checkHealth(): HealthResponse

    @Multipart
    @POST("api/videos/generate")
    suspend fun startGeneration(
        @Part("prompt") prompt: RequestBody,
        @Part("aspectRatio") aspectRatio: RequestBody,
        @Part("duration") duration: RequestBody,
        @Part("musicMode") musicMode: RequestBody,
        @Part("musicStyle") musicStyle: RequestBody,
        @Part("musicPrompt") musicPrompt: RequestBody,
        @Part("filter") filter: RequestBody,
        @Part image: MultipartBody.Part? = null
    ): GenerateJobResponse

    @GET("api/videos/status/{jobId}")
    suspend fun getStatus(@Path("jobId") jobId: String): JobStatusResponse

    @POST("api/videos/cancel/{jobId}")
    suspend fun cancelJob(@Path("jobId") jobId: String): CancelResponse
}
