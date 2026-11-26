package com.example.ui

import android.app.Application
import android.net.Uri
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.local.AppDatabase
import com.example.data.local.AppPreferences
import com.example.data.local.GeneratedVideoEntity
import com.example.data.repository.VideoRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class AppLanguage(val code: String) {
    ENGLISH("en"),
    HINDI("hi")
}

enum class GenerationMode { TEXT_TO_VIDEO, IMAGE_TO_VIDEO }

enum class MusicMode(val apiValue: String) {
    AI_MUSIC("ai_music"),
    NATIVE_AUDIO("native"),
    NONE("none")
}

enum class MusicStyle(val apiValue: String, val labelEn: String, val labelHi: String) {
    CINEMATIC("cinematic", "Cinematic", "सिनेमैटिक"),
    LOFI("lofi", "Lo-Fi Chill", "लो-फाई चिल"),
    INDIAN_CLASSICAL("indian_classical", "Indian Flute", "भारतीय बांसुरी"),
    UPBEAT("upbeat", "Upbeat Pop", "अपबीट पॉप"),
    AMBIENT("ambient", "Ambient", "एम्बिएंट"),
    CUSTOM("custom", "Custom", "कस्टम")
}

enum class VideoFilter(val apiValue: String, val labelEn: String, val labelHi: String) {
    NONE("none", "None", "कोई नहीं"),
    BLACK_AND_WHITE("black_and_white", "Black & White", "ब्लैक एंड व्हाइट"),
    VINTAGE("vintage", "Vintage", "विंटेज"),
    CYBERPUNK("cyberpunk", "Cyberpunk", "साइबरपंक"),
    WARM_FILM("warm_film", "Warm Film", "वार्म फिल्म")
}

sealed interface BackendHealthState {
    data object Idle : BackendHealthState
    data object Checking : BackendHealthState
    data class Connected(val videoModel: String, val musicModel: String) : BackendHealthState
    data class Error(val message: String) : BackendHealthState
}

data class CreateUiState(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val profileName: String = "Wang Creator",
    val profilePhotoPath: String? = null,
    val profilePhotoUpdatedAt: Long = 0L,
    val backendUrl: String = BuildConfig.API_BASE_URL,
    val backendHealth: BackendHealthState = BackendHealthState.Idle,
    val mode: GenerationMode = GenerationMode.TEXT_TO_VIDEO,
    val prompt: String = "",
    val selectedImageUri: Uri? = null,
    val aspectRatio: String = "9:16",
    val durationSec: Int = 6,
    val musicMode: MusicMode = MusicMode.AI_MUSIC,
    val musicStyle: MusicStyle = MusicStyle.CINEMATIC,
    val customMusicPrompt: String = "",
    val selectedFilter: VideoFilter = VideoFilter.NONE,
    val isGenerating: Boolean = false,
    val activeJobId: String? = null,
    val progress: Int = 0,
    val stageMessage: String = "",
    val errorMessage: String? = null,
    val previewVideo: GeneratedVideoEntity? = null,
    val toastMessage: String? = null
)

class WangViewModel(application: Application) : AndroidViewModel(application) {
    private val preferences = AppPreferences(application)
    private val repository = VideoRepository(
        context = application,
        dao = AppDatabase.getInstance(application).videoDao()
    )

    private val _uiState = MutableStateFlow(CreateUiState())
    val uiState: StateFlow<CreateUiState> = _uiState.asStateFlow()

    val myVideos: StateFlow<List<GeneratedVideoEntity>> = repository.observeMyVideos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var pollingJob: Job? = null

    init {
        viewModelScope.launch {
            val savedUrl = preferences.backendUrl.first()
            val savedLang = preferences.languageCode.first()
            val savedName = preferences.profileName.first()
            val savedPhotoPath = preferences.profilePhotoPath.first()
            val savedPhotoUpdatedAt = preferences.profilePhotoUpdatedAt.first()
            val validPhotoPath = savedPhotoPath?.takeIf { File(it).exists() }
            _uiState.update {
                it.copy(
                    backendUrl = savedUrl,
                    language = if (savedLang == "hi") AppLanguage.HINDI else AppLanguage.ENGLISH,
                    profileName = savedName,
                    profilePhotoPath = validPhotoPath,
                    profilePhotoUpdatedAt = savedPhotoUpdatedAt
                )
            }
        }
    }

    fun updateProfilePhoto(uri: Uri) {
        viewModelScope.launch {
            try {
                val app = getApplication<Application>()
                val targetFile = File(app.filesDir, "profile_avatar.jpg")
                withContext(Dispatchers.IO) {
                    app.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(targetFile).use { output ->
                            input.copyTo(output)
                        }
                    } ?: throw IllegalStateException("Could not read selected photo.")
                }
                val timestamp = System.currentTimeMillis()
                preferences.setProfilePhoto(targetFile.absolutePath, timestamp)
                _uiState.update {
                    it.copy(
                        profilePhotoPath = targetFile.absolutePath,
                        profilePhotoUpdatedAt = timestamp,
                        toastMessage = if (it.language == AppLanguage.HINDI)
                            "प्रोफाइल फोटो अपडेट हो गई!"
                        else
                            "Profile photo updated!"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(errorMessage = e.message ?: "Failed to update profile photo.")
                }
            }
        }
    }

    fun removeProfilePhoto() {
        viewModelScope.launch {
            val app = getApplication<Application>()
            withContext(Dispatchers.IO) {
                File(app.filesDir, "profile_avatar.jpg").delete()
            }
            val timestamp = System.currentTimeMillis()
            preferences.setProfilePhoto(null, timestamp)
            _uiState.update {
                it.copy(
                    profilePhotoPath = null,
                    profilePhotoUpdatedAt = timestamp,
                    toastMessage = if (it.language == AppLanguage.HINDI)
                        "डिफ़ॉल्ट अवतार सेट किया गया"
                    else
                        "Reverted to default studio avatar"
                )
            }
        }
    }

    fun updateProfileName(name: String) {
        val clean = name.trim().ifBlank { "Wang Creator" }
        _uiState.update { it.copy(profileName = clean) }
        viewModelScope.launch {
            preferences.setProfileName(clean)
        }
    }

    fun toggleLanguage() {
        val next = if (_uiState.value.language == AppLanguage.ENGLISH) AppLanguage.HINDI else AppLanguage.ENGLISH
        _uiState.update { it.copy(language = next) }
        viewModelScope.launch {
            preferences.setLanguageCode(next.code)
        }
    }

    fun updateBackendUrl(newUrl: String) {
        val normalized = AppPreferences.normalizeUrl(newUrl)
        _uiState.update { it.copy(backendUrl = normalized, backendHealth = BackendHealthState.Idle) }
        viewModelScope.launch {
            preferences.setBackendUrl(normalized)
            testBackendConnection()
        }
    }

    fun testBackendConnection() {
        val url = _uiState.value.backendUrl
        viewModelScope.launch {
            _uiState.update { it.copy(backendHealth = BackendHealthState.Checking) }
            try {
                val health = repository.checkBackendHealth(url)
                _uiState.update {
                    it.copy(
                        backendHealth = BackendHealthState.Connected(
                            videoModel = health.videoModel ?: "bytedance/seedance-2.0",
                            musicModel = health.musicModel ?: "google/lyria-2"
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        backendHealth = BackendHealthState.Error(
                            e.message ?: "Unable to connect to backend."
                        )
                    )
                }
            }
        }
    }

    fun setMode(mode: GenerationMode) = _uiState.update { it.copy(mode = mode, errorMessage = null) }
    fun setPrompt(prompt: String) = _uiState.update { it.copy(prompt = prompt, errorMessage = null) }
    fun setImageUri(uri: Uri?) = _uiState.update { it.copy(selectedImageUri = uri, errorMessage = null) }
    fun setAspectRatio(ratio: String) = _uiState.update { it.copy(aspectRatio = ratio) }
    fun setDuration(sec: Int) = _uiState.update { it.copy(durationSec = sec) }
    fun setMusicMode(mode: MusicMode) = _uiState.update { it.copy(musicMode = mode) }
    fun setMusicStyle(style: MusicStyle) = _uiState.update { it.copy(musicStyle = style) }
    fun setCustomMusicPrompt(p: String) = _uiState.update { it.copy(customMusicPrompt = p) }
    fun setFilter(filter: VideoFilter) = _uiState.update { it.copy(selectedFilter = filter) }
    fun openPreview(video: GeneratedVideoEntity?) = _uiState.update { it.copy(previewVideo = video) }
    fun clearError() = _uiState.update { it.copy(errorMessage = null) }
    fun clearToast() = _uiState.update { it.copy(toastMessage = null) }

    fun generateVideo() {
        val s = _uiState.value
        val isHindi = s.language == AppLanguage.HINDI

        if (s.mode == GenerationMode.TEXT_TO_VIDEO && s.prompt.isBlank()) {
            _uiState.update {
                it.copy(
                    errorMessage = if (isHindi) "कृपया वीडियो बनाने के लिए प्रॉम्प्ट लिखें।"
                    else "Please enter a text prompt to generate a video."
                )
            }
            return
        }
        if (s.mode == GenerationMode.IMAGE_TO_VIDEO && s.selectedImageUri == null) {
            _uiState.update {
                it.copy(
                    errorMessage = if (isHindi) "कृपया इमेज-टू-वीडियो के लिए एक फोटो चुनें।"
                    else "Please select a photo for Image-to-Video."
                )
            }
            return
        }

        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isGenerating = true,
                    progress = 5,
                    stageMessage = if (isHindi) "AI सर्वर से जुड़ रहा है..." else "Connecting to AI server...",
                    errorMessage = null
                )
            }

            try {
                val effectivePrompt = s.prompt.ifBlank { "Animate this image with natural cinematic motion" }
                val jobId = repository.startVideoGeneration(
                    baseUrl = s.backendUrl,
                    prompt = effectivePrompt,
                    aspectRatio = s.aspectRatio,
                    durationSec = s.durationSec,
                    musicMode = s.musicMode.apiValue,
                    musicStyle = s.musicStyle.apiValue,
                    musicPrompt = s.customMusicPrompt,
                    filter = s.selectedFilter.apiValue,
                    imageUri = if (s.mode == GenerationMode.IMAGE_TO_VIDEO) s.selectedImageUri else null
                )
                _uiState.update { it.copy(activeJobId = jobId) }

                val completed = repository.pollUntilFinished(s.backendUrl, jobId) { status ->
                    _uiState.update {
                        it.copy(
                            progress = status.progress,
                            stageMessage = status.stageMessage ?: "Processing..."
                        )
                    }
                }

                _uiState.update {
                    it.copy(
                        progress = 98,
                        stageMessage = if (isHindi) "MP4 सेव हो रहा है..." else "Downloading MP4 to device..."
                    )
                }

                val musicLabel = when (s.musicMode) {
                    MusicMode.AI_MUSIC -> "AI Music (${s.musicStyle.labelEn})"
                    MusicMode.NATIVE_AUDIO -> "Native Audio"
                    MusicMode.NONE -> "Silent"
                }

                val saved = repository.downloadAndSaveVideo(
                    jobId = jobId,
                    remoteUrl = completed.videoUrl!!,
                    prompt = effectivePrompt,
                    mode = if (s.mode == GenerationMode.IMAGE_TO_VIDEO) "image_to_video" else "text_to_video",
                    aspectRatio = completed.aspectRatio ?: s.aspectRatio,
                    durationSec = completed.duration ?: s.durationSec,
                    musicLabel = musicLabel,
                    filterLabel = s.selectedFilter.labelEn
                )

                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        activeJobId = null,
                        progress = 100,
                        stageMessage = "",
                        previewVideo = saved
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        activeJobId = null,
                        progress = 0,
                        stageMessage = "",
                        errorMessage = e.message ?: "Video generation failed."
                    )
                }
            }
        }
    }

    fun cancelGeneration() {
        val jobId = _uiState.value.activeJobId
        val url = _uiState.value.backendUrl
        pollingJob?.cancel()
        viewModelScope.launch {
            if (jobId != null) repository.cancelGeneration(url, jobId)
            _uiState.update {
                it.copy(
                    isGenerating = false,
                    activeJobId = null,
                    progress = 0,
                    stageMessage = "",
                    toastMessage = if (it.language == AppLanguage.HINDI) "जनरेशन रद्द किया गया।" else "Generation cancelled."
                )
            }
        }
    }

    fun needsSafExport(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q

    fun exportMp4ToGallery(video: GeneratedVideoEntity) {
        viewModelScope.launch {
            try {
                val filename = repository.exportToGallery(video)
                _uiState.update {
                    it.copy(
                        toastMessage = if (it.language == AppLanguage.HINDI)
                            "गैलरी में सेव हो गया: Movies/WangAIVideoMaker/$filename"
                        else
                            "Exported MP4 to Movies/WangAIVideoMaker/$filename"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.message ?: "Export failed") }
            }
        }
    }

    fun exportMp4ToSafUri(video: GeneratedVideoEntity, uri: Uri) {
        viewModelScope.launch {
            try {
                repository.exportToSafUri(video, uri)
                _uiState.update {
                    it.copy(
                        toastMessage = if (it.language == AppLanguage.HINDI)
                            "MP4 फाइल सेव हो गई।"
                        else
                            "MP4 file saved successfully."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.message ?: "Export failed") }
            }
        }
    }

    fun deleteVideo(video: GeneratedVideoEntity) {
        viewModelScope.launch {
            repository.deleteVideo(video)
            _uiState.update {
                val msg = if (it.language == AppLanguage.HINDI) "वीडियो हटाया गया" else "Video deleted"
                val nextPreview = if (it.previewVideo?.id == video.id) null else it.previewVideo
                it.copy(previewVideo = nextPreview, toastMessage = msg)
            }
        }
    }
}
