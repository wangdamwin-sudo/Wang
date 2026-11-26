import Foundation

enum AppLanguage: String, CaseIterable {
    case english = "en"
    case hindi = "hi"
}

enum GenerationMode: String {
    case textToVideo = "text_to_video"
    case imageToVideo = "image_to_video"
}

enum MusicMode: String, CaseIterable {
    case aiMusic = "ai_music"
    case nativeAudio = "native"
    case none = "none"
}

enum MusicStyle: String, CaseIterable, Identifiable {
    case cinematic, lofi, indian_classical, upbeat, ambient, custom
    var id: String { rawValue }

    func label(isHindi: Bool) -> String {
        switch self {
        case .cinematic: return isHindi ? "सिनेमैटिक" : "Cinematic"
        case .lofi: return isHindi ? "लो-फाई चिल" : "Lo-Fi Chill"
        case .indian_classical: return isHindi ? "भारतीय बांसुरी" : "Indian Flute"
        case .upbeat: return isHindi ? "अपबीट पॉप" : "Upbeat Pop"
        case .ambient: return isHindi ? "एम्बिएंट" : "Ambient"
        case .custom: return isHindi ? "कस्टम" : "Custom"
        }
    }
}

struct GenerateJobResponse: Decodable {
    let jobId: String
    let status: String
    let progress: Int
    let stageMessage: String
}

struct JobStatusResponse: Decodable {
    let jobId: String
    let status: String
    let stage: String?
    let progress: Int
    let stageMessage: String?
    let videoUrl: String?
    let aspectRatio: String?
    let duration: Int?
    let fileSizeBytes: Int64?
    let error: String?
}

struct HealthResponse: Decodable {
    let status: String
    let app: String?
    let videoModel: String?
    let musicModel: String?
}

struct GeneratedVideoItem: Codable, Identifiable, Equatable {
    let id: String
    let prompt: String
    let mode: String
    let aspectRatio: String
    let durationSec: Int
    let musicLabel: String
    let localFileName: String
    let remoteUrl: String
    let fileSizeBytes: Int64
    let createdAt: TimeInterval
}
