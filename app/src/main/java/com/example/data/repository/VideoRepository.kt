package com.example.data.repository

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.data.local.GeneratedVideoEntity
import com.example.data.local.VideoDao
import com.example.data.remote.HealthResponse
import com.example.data.remote.JobStatusResponse
import com.example.data.remote.NetworkModule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import retrofit2.HttpException
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

class VideoRepository(
    private val context: Context,
    private val dao: VideoDao
) {
    private val videosDir = File(context.filesDir, "videos").apply { mkdirs() }

    fun observeMyVideos(): Flow<List<GeneratedVideoEntity>> = dao.observeAll()

    suspend fun checkBackendHealth(baseUrl: String): HealthResponse = withContext(Dispatchers.IO) {
        try {
            NetworkModule.createApiService(baseUrl).checkHealth()
        } catch (e: HttpException) {
            throw IllegalStateException(parseHttpError(e))
        } catch (e: IOException) {
            throw IllegalStateException(
                "Cannot reach backend at $baseUrl. Ensure the server is running and reachable."
            )
        }
    }

    suspend fun startVideoGeneration(
        baseUrl: String,
        prompt: String,
        aspectRatio: String,
        durationSec: Int,
        musicMode: String,
        musicStyle: String,
        musicPrompt: String,
        filter: String = "none",
        imageUri: Uri?
    ): String = withContext(Dispatchers.IO) {
        val api = NetworkModule.createApiService(baseUrl)
        val textType = "text/plain".toMediaType()
        var imagePart: MultipartBody.Part? = null

        if (imageUri != null) {
            val mimeType = context.contentResolver.getType(imageUri) ?: "image/jpeg"
            val bytes = context.contentResolver.openInputStream(imageUri)?.use { it.readBytes() }
                ?: throw IllegalStateException("Could not read selected image.")
            val body = bytes.toRequestBody(mimeType.toMediaTypeOrNull())
            imagePart = MultipartBody.Part.createFormData("image", "reference.jpg", body)
        }

        try {
            val response = api.startGeneration(
                prompt = prompt.toRequestBody(textType),
                aspectRatio = aspectRatio.toRequestBody(textType),
                duration = durationSec.toString().toRequestBody(textType),
                musicMode = musicMode.toRequestBody(textType),
                musicStyle = musicStyle.toRequestBody(textType),
                musicPrompt = musicPrompt.toRequestBody(textType),
                filter = filter.toRequestBody(textType),
                image = imagePart
            )
            response.jobId
        } catch (e: HttpException) {
            throw IllegalStateException(parseHttpError(e))
        } catch (e: IOException) {
            throw IllegalStateException(
                "Cannot connect to AI backend ($baseUrl). Start the Node backend or update the Backend URL in Settings."
            )
        }
    }

    suspend fun pollUntilFinished(
        baseUrl: String,
        jobId: String,
        onProgress: (JobStatusResponse) -> Unit
    ): JobStatusResponse = withContext(Dispatchers.IO) {
        val api = NetworkModule.createApiService(baseUrl)
        var completedResult: JobStatusResponse? = null
        while (completedResult == null) {
            val status = try {
                api.getStatus(jobId)
            } catch (e: HttpException) {
                throw IllegalStateException(parseHttpError(e))
            } catch (e: IOException) {
                throw IllegalStateException("Lost connection to backend while polling job status.")
            }
            onProgress(status)

            when (status.status) {
                "completed" -> {
                    if (status.videoUrl.isNullOrBlank()) {
                        throw IllegalStateException("Server completed job without returning a video URL.")
                    }
                    completedResult = status
                }
                "failed" -> throw IllegalStateException(status.error ?: "Video generation failed.")
                "cancelled" -> throw IllegalStateException("Generation cancelled.")
                else -> delay(2000)
            }
        }
        completedResult
    }

    suspend fun cancelGeneration(baseUrl: String, jobId: String) = withContext(Dispatchers.IO) {
        runCatching { NetworkModule.createApiService(baseUrl).cancelJob(jobId) }
    }

    suspend fun downloadAndSaveVideo(
        jobId: String,
        remoteUrl: String,
        prompt: String,
        mode: String,
        aspectRatio: String,
        durationSec: Int,
        musicLabel: String,
        filterLabel: String = "None"
    ): GeneratedVideoEntity = withContext(Dispatchers.IO) {
        val outFile = File(videosDir, "$jobId.mp4")
        val request = Request.Builder().url(remoteUrl).build()
        NetworkModule.okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Failed to download generated MP4 (${response.code}).")
            }
            val body = response.body ?: throw IllegalStateException("Empty video response.")
            FileOutputStream(outFile).use { fos ->
                body.byteStream().copyTo(fos)
            }
        }

        val entity = GeneratedVideoEntity(
            id = jobId,
            prompt = prompt,
            mode = mode,
            aspectRatio = aspectRatio,
            durationSec = durationSec,
            musicLabel = musicLabel,
            filterLabel = filterLabel,
            localFilePath = outFile.absolutePath,
            remoteUrl = remoteUrl,
            fileSizeBytes = outFile.length(),
            createdAt = System.currentTimeMillis()
        )
        dao.insert(entity)
        entity
    }

    suspend fun exportToGallery(video: GeneratedVideoEntity): String = withContext(Dispatchers.IO) {
        val sourceFile = File(video.localFilePath)
        if (!sourceFile.exists()) {
            throw IllegalStateException("Local MP4 file not found.")
        }

        val displayName = "WangAI_${video.id.take(8)}.mp4"
        val resolver = context.contentResolver

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(
                    MediaStore.Video.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_MOVIES}/WangAIVideoMaker"
                )
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Unable to create MediaStore entry.")

            resolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out) }
            } ?: throw IllegalStateException("Failed to write MP4 to Gallery.")

            values.clear()
            values.put(MediaStore.Video.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            displayName
        } else {
            throw IllegalStateException("Use Save As picker on Android 9 or lower.")
        }
    }

    suspend fun exportToSafUri(video: GeneratedVideoEntity, targetUri: Uri) = withContext(Dispatchers.IO) {
        val sourceFile = File(video.localFilePath)
        if (!sourceFile.exists()) {
            throw IllegalStateException("Local MP4 file not found.")
        }
        context.contentResolver.openOutputStream(targetUri)?.use { out ->
            sourceFile.inputStream().use { input -> input.copyTo(out) }
        } ?: throw IllegalStateException("Could not write to selected destination.")
    }

    suspend fun deleteVideo(video: GeneratedVideoEntity) = withContext(Dispatchers.IO) {
        File(video.localFilePath).delete()
        dao.deleteById(video.id)
    }

    private fun parseHttpError(e: HttpException): String {
        val raw = e.response()?.errorBody()?.string()
        return try {
            JSONObject(raw ?: "").optString("error", "Server error (${e.code()})")
        } catch (_: Exception) {
            "Server error (${e.code()})"
        }
    }
}
