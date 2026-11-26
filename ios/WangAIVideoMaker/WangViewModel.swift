import Foundation
import Photos
import SwiftUI

@MainActor
final class WangViewModel: ObservableObject {
    @Published var language: AppLanguage = .english
    @Published var backendUrl: String = UserDefaults.standard.string(forKey: "backend_url") ?? "http://127.0.0.1:3000/"
    @Published var profileName: String = UserDefaults.standard.string(forKey: "profile_name") ?? "Wang Creator"
    @Published var profileImageData: Data? = nil

    @Published var mode: GenerationMode = .textToVideo
    @Published var prompt: String = ""
    @Published var selectedImageData: Data? = nil
    @Published var aspectRatio: String = "9:16"
    @Published var durationSec: Int = 6
    @Published var musicMode: MusicMode = .aiMusic
    @Published var musicStyle: MusicStyle = .cinematic
    @Published var customMusicPrompt: String = ""

    @Published var isGenerating: Bool = false
    @Published var activeJobId: String? = nil
    @Published var progress: Int = 0
    @Published var stageMessage: String = ""
    @Published var errorMessage: String? = nil
    @Published var toastMessage: String? = nil
    @Published var healthStatusText: String = ""

    @Published var myVideos: [GeneratedVideoItem] = []
    @Published var previewVideo: GeneratedVideoItem? = nil

    private let api = WangApiClient()
    private var generationTask: Task<Void, Never>?

    private var documentsDir: URL {
        FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0]
    }
    private var videosDir: URL {
        let dir = documentsDir.appendingPathComponent("videos", isDirectory: true)
        try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        return dir
    }
    private var videosIndexUrl: URL {
        documentsDir.appendingPathComponent("videos_index.json")
    }
    private var profilePhotoUrl: URL {
        documentsDir.appendingPathComponent("profile_avatar.jpg")
    }

    init() {
        if let savedLang = UserDefaults.standard.string(forKey: "app_language"),
           let lang = AppLanguage(rawValue: savedLang) {
            language = lang
        }
        profileImageData = try? Data(contentsOf: profilePhotoUrl)
        loadVideos()
    }

    func toggleLanguage() {
        language = (language == .english) ? .hindi : .english
        UserDefaults.standard.set(language.rawValue, forKey: "app_language")
    }

    func saveBackendUrl(_ raw: String) {
        let normalized = api.normalizeBaseUrl(raw)
        backendUrl = normalized
        UserDefaults.standard.set(normalized, forKey: "backend_url")
        Task { await testConnection() }
    }

    func testConnection() async {
        healthStatusText = language == .hindi ? "कनेक्शन जांच रहा है..." : "Checking /api/health..."
        do {
            let health = try await api.checkHealth(baseUrl: backendUrl)
            healthStatusText = "Connected • \(health.videoModel ?? "seedance-2.0") + \(health.musicModel ?? "lyria-2")"
        } catch {
            healthStatusText = error.localizedDescription
        }
    }

    func updateProfilePhoto(_ data: Data) {
        do {
            try data.write(to: profilePhotoUrl)
            profileImageData = data
            toastMessage = language == .hindi ? "प्रोफाइल फोटो अपडेट हो गई!" : "Profile photo updated!"
        } catch {
            errorMessage = error.localizedDescription
        }
    }

    func removeProfilePhoto() {
        try? FileManager.default.removeItem(at: profilePhotoUrl)
        profileImageData = nil
    }

    func updateProfileName(_ name: String) {
        let clean = name.trimmingCharacters(in: .whitespacesAndNewlines)
        profileName = clean.isEmpty ? "Wang Creator" : clean
        UserDefaults.standard.set(profileName, forKey: "profile_name")
    }

    func generateVideo() {
        let isHi = language == .hindi
        if mode == .textToVideo && prompt.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
            errorMessage = isHi ? "कृपया वीडियो बनाने के लिए प्रॉम्प्ट लिखें।" : "Please enter a text prompt."
            return
        }
        if mode == .imageToVideo && selectedImageData == nil {
            errorMessage = isHi ? "कृपया इमेज-टू-वीडियो के लिए फोटो चुनें।" : "Please select a reference image."
            return
        }

        generationTask?.cancel()
        generationTask = Task {
            isGenerating = true
            progress = 5
            stageMessage = isHi ? "AI सर्वर से जुड़ रहा है..." : "Connecting to AI server..."
            errorMessage = nil

            do {
                let effectivePrompt = prompt.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
                    ? "Animate this image with natural cinematic motion"
                    : prompt
                let started = try await api.startGeneration(
                    baseUrl: backendUrl,
                    prompt: effectivePrompt,
                    aspectRatio: aspectRatio,
                    durationSec: durationSec,
                    musicMode: musicMode.rawValue,
                    musicStyle: musicStyle.rawValue,
                    musicPrompt: customMusicPrompt,
                    imageData: mode == .imageToVideo ? selectedImageData : nil
                )
                activeJobId = started.jobId

                var completedStatus: JobStatusResponse?
                while completedStatus == nil {
                    try Task.checkCancellation()
                    let status = try await api.getStatus(baseUrl: backendUrl, jobId: started.jobId)
                    progress = status.progress
                    stageMessage = status.stageMessage ?? "Processing..."

                    switch status.status {
                    case "completed":
                        completedStatus = status
                    case "failed":
                        throw ApiError.serverError(status.error ?? "Generation failed.")
                    case "cancelled":
                        throw ApiError.serverError("Generation cancelled.")
                    default:
                        try await Task.sleep(nanoseconds: 2_000_000_000)
                    }
                }

                guard let remoteUrl = completedStatus?.videoUrl else {
                    throw ApiError.emptyVideoUrl
                }

                progress = 98
                stageMessage = isHi ? "MP4 सेव हो रहा है..." : "Downloading MP4 to iPhone..."
                let fileName = "\(started.jobId).mp4"
                let localUrl = videosDir.appendingPathComponent(fileName)
                let sizeBytes = try await api.downloadFile(from: remoteUrl, to: localUrl)

                let musicLabel: String = {
                    switch musicMode {
                    case .aiMusic: return "AI Music (\(musicStyle.label(isHindi: false)))"
                    case .nativeAudio: return "Native Audio"
                    case .none: return "Silent"
                    }
                }()

                let item = GeneratedVideoItem(
                    id: started.jobId,
                    prompt: effectivePrompt,
                    mode: mode.rawValue,
                    aspectRatio: completedStatus?.aspectRatio ?? aspectRatio,
                    durationSec: completedStatus?.duration ?? durationSec,
                    musicLabel: musicLabel,
                    localFileName: fileName,
                    remoteUrl: remoteUrl,
                    fileSizeBytes: sizeBytes,
                    createdAt: Date().timeIntervalSince1970
                )
                myVideos.insert(item, at: 0)
                saveVideos()

                isGenerating = false
                activeJobId = nil
                progress = 100
                stageMessage = ""
                previewVideo = item
            } catch is CancellationError {
                isGenerating = false
                activeJobId = nil
            } catch {
                isGenerating = false
                activeJobId = nil
                progress = 0
                stageMessage = ""
                errorMessage = error.localizedDescription
            }
        }
    }

    func cancelGeneration() {
        let jobId = activeJobId
        generationTask?.cancel()
        Task {
            if let jobId { await api.cancelJob(baseUrl: backendUrl, jobId: jobId) }
            isGenerating = false
            activeJobId = nil
            progress = 0
            stageMessage = ""
            toastMessage = language == .hindi ? "जनरेशन रद्द किया गया।" : "Generation cancelled."
        }
    }

    func localUrl(for video: GeneratedVideoItem) -> URL {
        videosDir.appendingPathComponent(video.localFileName)
    }

    func exportToPhotos(_ video: GeneratedVideoItem) {
        let fileUrl = localUrl(for: video)
        PHPhotoLibrary.requestAuthorization(for: .addOnly) { status in
            guard status == .authorized || status == .limited else {
                Task { @MainActor in
                    self.errorMessage = "Please allow Photos access in iPhone Settings to export MP4."
                }
                return
            }
            PHPhotoLibrary.shared().performChanges({
                PHAssetChangeRequest.creationRequestForAssetFromVideo(atFileURL: fileUrl)
            }) { success, error in
                Task { @MainActor in
                    if success {
                        self.toastMessage = self.language == .hindi
                            ? "MP4 iPhone Photos में सेव हो गया!"
                            : "Exported MP4 to iPhone Photos!"
                    } else {
                        self.errorMessage = error?.localizedDescription ?? "Failed to save video."
                    }
                }
            }
        }
    }

    func deleteVideo(_ video: GeneratedVideoItem) {
        try? FileManager.default.removeItem(at: localUrl(for: video))
        myVideos.removeAll { $0.id == video.id }
        saveVideos()
        if previewVideo?.id == video.id { previewVideo = nil }
    }

    private func loadVideos() {
        guard let data = try? Data(contentsOf: videosIndexUrl),
              let decoded = try? JSONDecoder().decode([GeneratedVideoItem].self, from: data) else { return }
        myVideos = decoded
    }

    private func saveVideos() {
        if let data = try? JSONEncoder().encode(myVideos) {
            try? data.write(to: videosIndexUrl)
        }
    }
}
