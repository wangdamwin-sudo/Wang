package com.example.data.remote

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class HealthResponse(
    val status: String,
    val app: String? = null,
    val videoModel: String? = null,
    val musicModel: String? = null
)

@JsonClass(generateAdapter = true)
data class GenerateJobResponse(
    val jobId: String,
    val status: String,
    val progress: Int,
    val stageMessage: String
)

@JsonClass(generateAdapter = true)
data class JobStatusResponse(
    val jobId: String,
    val status: String,
    val stage: String? = null,
    val progress: Int = 0,
    val stageMessage: String? = null,
    val videoUrl: String? = null,
    val aspectRatio: String? = null,
    val duration: Int? = null,
    val fileSizeBytes: Long? = null,
    val error: String? = null
)

@JsonClass(generateAdapter = true)
data class CancelResponse(
    val jobId: String,
    val status: String
)
