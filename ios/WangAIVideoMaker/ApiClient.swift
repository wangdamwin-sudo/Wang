import Foundation

enum ApiError: LocalizedError {
    case invalidUrl
    case serverError(String)
    case emptyVideoUrl

    var errorDescription: String? {
        switch self {
        case .invalidUrl: return "Invalid backend URL."
        case .serverError(let msg): return msg
        case .emptyVideoUrl: return "Server completed without returning a video URL."
        }
    }
}

struct ServerErrorPayload: Decodable {
    let error: String?
}

final class WangApiClient {
    private let session: URLSession = {
        let config = URLSessionConfiguration.default
        config.timeoutIntervalForRequest = 60
        config.timeoutIntervalForResource = 300
        return URLSession(configuration: config)
    }()

    func checkHealth(baseUrl: String) async throws -> HealthResponse {
        guard let url = URL(string: normalizeBaseUrl(baseUrl) + "api/health") else {
            throw ApiError.invalidUrl
        }
        let (data, response) = try await session.data(from: url)
        try validateHttp(data: data, response: response)
        return try JSONDecoder().decode(HealthResponse.self, from: data)
    }

    func startGeneration(
        baseUrl: String,
        prompt: String,
        aspectRatio: String,
        durationSec: Int,
        musicMode: String,
        musicStyle: String,
        musicPrompt: String,
        imageData: Data?
    ) async throws -> GenerateJobResponse {
        guard let url = URL(string: normalizeBaseUrl(baseUrl) + "api/videos/generate") else {
            throw ApiError.invalidUrl
        }

        let boundary = "Boundary-\(UUID().uuidString)"
        var request = URLRequest(url: url)
        request.httpMethod = "POST"
        request.setValue("multipart/form-data; boundary=\(boundary)", forHTTPHeaderField: "Content-Type")

        var body = Data()
        let fields: [(String, String)] = [
            ("prompt", prompt),
            ("aspectRatio", aspectRatio),
            ("duration", "\(durationSec)"),
            ("musicMode", musicMode),
            ("musicStyle", musicStyle),
            ("musicPrompt", musicPrompt)
        ]

        for (name, value) in fields {
            body.append("--\(boundary)\r\n".data(using: .utf8)!)
            body.append("Content-Disposition: form-data; name=\"\(name)\"\r\n\r\n".data(using: .utf8)!)
            body.append("\(value)\r\n".data(using: .utf8)!)
        }

        if let imageData {
            body.append("--\(boundary)\r\n".data(using: .utf8)!)
            body.append("Content-Disposition: form-data; name=\"image\"; filename=\"reference.jpg\"\r\n".data(using: .utf8)!)
            body.append("Content-Type: image/jpeg\r\n\r\n".data(using: .utf8)!)
            body.append(imageData)
            body.append("\r\n".data(using: .utf8)!)
        }

        body.append("--\(boundary)--\r\n".data(using: .utf8)!)
        request.httpBody = body

        let (data, response) = try await session.data(for: request)
        try validateHttp(data: data, response: response)
        return try JSONDecoder().decode(GenerateJobResponse.self, from: data)
    }

    func getStatus(baseUrl: String, jobId: String) async throws -> JobStatusResponse {
        guard let url = URL(string: normalizeBaseUrl(baseUrl) + "api/videos/status/\(jobId)") else {
            throw ApiError.invalidUrl
        }
        let (data, response) = try await session.data(from: url)
        try validateHttp(data: data, response: response)
        return try JSONDecoder().decode(JobStatusResponse.self, from: data)
    }

    func cancelJob(baseUrl: String, jobId: String) async {
        guard let url = URL(string: normalizeBaseUrl(baseUrl) + "api/videos/cancel/\(jobId)") else { return }
        var request = URLRequest(url: url)
        request.httpMethod = "POST"
        _ = try? await session.data(for: request)
    }

    func downloadFile(from remoteUrl: String, to destinationUrl: URL) async throws -> Int64 {
        guard let url = URL(string: remoteUrl) else { throw ApiError.invalidUrl }
        let (tempUrl, response) = try await session.download(from: url)
        if let http = response as? HTTPURLResponse, !(200...299).contains(http.statusCode) {
            throw ApiError.serverError("Failed to download MP4 (\(http.statusCode)).")
        }
        let fm = FileManager.default
        if fm.fileExists(atPath: destinationUrl.path) {
            try fm.removeItem(at: destinationUrl)
        }
        try fm.moveItem(at: tempUrl, to: destinationUrl)
        let attrs = try fm.attributesOfItem(atPath: destinationUrl.path)
        return (attrs[.size] as? NSNumber)?.int64Value ?? 0
    }

    func normalizeBaseUrl(_ raw: String) -> String {
        let trimmed = raw.trimmingCharacters(in: .whitespacesAndNewlines)
        if trimmed.isEmpty { return "http://127.0.0.1:3000/" }
        let withScheme = (trimmed.hasPrefix("http://") || trimmed.hasPrefix("https://")) ? trimmed : "http://\(trimmed)"
        return withScheme.hasSuffix("/") ? withScheme : "\(withScheme)/"
    }

    private func validateHttp(data: Data, response: URLResponse) throws {
        guard let http = response as? HTTPURLResponse else { return }
        guard (200...299).contains(http.statusCode) else {
            let parsed = try? JSONDecoder().decode(ServerErrorPayload.self, from: data)
            throw ApiError.serverError(parsed?.error ?? "Server error (\(http.statusCode))")
        }
    }
}
