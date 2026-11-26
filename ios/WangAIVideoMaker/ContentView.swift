import AVKit
import PhotosUI
import SwiftUI

struct ContentView: View {
    @StateObject private var viewModel = WangViewModel()
    @State private var selectedTab = 0
    @State private var showProfileSheet = false
    @State private var showBackendSheet = false

    private var isHi: Bool { viewModel.language == .hindi }

    var body: some View {
        TabView(selection: $selectedTab) {
            NavigationStack {
                CreateVideoView(viewModel: viewModel)
                    .navigationTitle("Wang AI Video Maker")
                    .navigationBarTitleDisplayMode(.inline)
                    .toolbar { toolbarContent }
            }
            .tabItem {
                Label(isHi ? "बनाएं" : "Create", systemImage: "sparkles")
            }
            .tag(0)

            NavigationStack {
                MyVideosView(viewModel: viewModel, onGoToCreate: { selectedTab = 0 })
                    .navigationTitle(isHi ? "मेरे वीडियो" : "My Videos")
                    .navigationBarTitleDisplayMode(.inline)
                    .toolbar { toolbarContent }
            }
            .tabItem {
                Label(isHi ? "मेरे वीडियो (\(viewModel.myVideos.count))" : "My Videos (\(viewModel.myVideos.count))", systemImage: "film.stack")
            }
            .tag(1)
        }
        .tint(Color(red: 0, green: 0.9, blue: 1))
        .sheet(item: $viewModel.previewVideo) { video in
            VideoPreviewSheet(video: video, viewModel: viewModel)
        }
        .sheet(isPresented: $showProfileSheet) {
            ProfileSheet(viewModel: viewModel)
        }
        .sheet(isPresented: $showBackendSheet) {
            BackendSettingsSheet(viewModel: viewModel)
        }
        .alert("Status", isPresented: Binding(
            get: { viewModel.toastMessage != nil },
            set: { if !$0 { viewModel.toastMessage = nil } }
        )) {
            Button("OK", role: .cancel) { viewModel.toastMessage = nil }
        } message: {
            Text(viewModel.toastMessage ?? "")
        }
    }

    @ToolbarContentBuilder
    private var toolbarContent: some ToolbarContent {
        ToolbarItem(placement: .topBarLeading) {
            Button { showProfileSheet = true } label: {
                ProfileAvatarView(imageData: viewModel.profileImageData, size: 32)
            }
        }
        ToolbarItemGroup(placement: .topBarTrailing) {
            Button { viewModel.toggleLanguage() } label: {
                Text(isHi ? "EN" : "हिं")
                    .font(.caption.bold())
            }
            Button {
                showBackendSheet = true
                Task { await viewModel.testConnection() }
            } label: {
                Image(systemName: "gearshape")
            }
        }
    }
}

struct CreateVideoView: View {
    @ObservedObject var viewModel: WangViewModel
    @State private var pickedPhotoItem: PhotosPickerItem?

    private var isHi: Bool { viewModel.language == .hindi }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                if let error = viewModel.errorMessage {
                    HStack {
                        Image(systemName: "exclamationmark.triangle.fill").foregroundColor(.red)
                        Text(error).font(.footnote)
                        Spacer()
                        Button { viewModel.errorMessage = nil } label: {
                            Image(systemName: "xmark")
                        }
                    }
                    .padding(12)
                    .background(Color.red.opacity(0.15))
                    .cornerRadius(12)
                }

                Picker("Mode", selection: $viewModel.mode) {
                    Text(isHi ? "टेक्स्ट से वीडियो" : "Text to Video").tag(GenerationMode.textToVideo)
                    Text(isHi ? "फोटो से वीडियो" : "Image to Video").tag(GenerationMode.imageToVideo)
                }
                .pickerStyle(.segmented)

                if viewModel.mode == .imageToVideo {
                    PhotosPicker(selection: $pickedPhotoItem, matching: .images) {
                        Group {
                            if let data = viewModel.selectedImageData, let uiImg = UIImage(data: data) {
                                Image(uiImage: uiImg)
                                    .resizable()
                                    .scaledToFill()
                                    .frame(height: 180)
                                    .clipped()
                            } else {
                                VStack(spacing: 8) {
                                    Image(systemName: "photo.badge.plus").font(.largeTitle)
                                    Text(isHi ? "एनिमेट करने के लिए फोटो चुनें" : "Tap to choose a starting image")
                                }
                                .frame(maxWidth: .infinity, minHeight: 130)
                            }
                        }
                        .background(Color(white: 0.12))
                        .cornerRadius(16)
                    }
                    .onChange(of: pickedPhotoItem) { newItem in
                        Task {
                            if let data = try? await newItem?.loadTransferable(type: Data.self) {
                                viewModel.selectedImageData = data
                            }
                        }
                    }
                }

                Text(isHi ? "वीडियो प्रॉम्प्ट (हिन्दी या English)" : "Video Prompt (English or हिन्दी)")
                    .font(.subheadline.bold())

                TextEditor(text: $viewModel.prompt)
                    .frame(minHeight: 100)
                    .padding(8)
                    .background(Color(white: 0.12))
                    .cornerRadius(14)

                Text(isHi ? "वीडियो फॉर्मेट" : "Video Format").font(.subheadline.bold())
                Picker("Format", selection: $viewModel.aspectRatio) {
                    Text("9:16 Reels").tag("9:16")
                    Text("16:9 HD").tag("16:9")
                    Text("1:1 Square").tag("1:1")
                }
                .pickerStyle(.segmented)

                Text(isHi ? "वीडियो की लंबाई" : "Video Duration").font(.subheadline.bold())
                Picker("Duration", selection: $viewModel.durationSec) {
                    ForEach([4, 6, 8, 10, 15], id: \.self) { sec in
                        Text("\(sec)s").tag(sec)
                    }
                }
                .pickerStyle(.segmented)

                Text(isHi ? "AI बैकग्राउंड म्यूजिक" : "AI Background Music").font(.subheadline.bold())
                Picker("Music", selection: $viewModel.musicMode) {
                    Text(isHi ? "AI म्यूजिक" : "AI Music").tag(MusicMode.aiMusic)
                    Text(isHi ? "सीन ऑडियो" : "Scene Audio").tag(MusicMode.nativeAudio)
                    Text(isHi ? "म्यूट" : "Silent").tag(MusicMode.none)
                }
                .pickerStyle(.segmented)

                if viewModel.musicMode == .aiMusic {
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack {
                            ForEach(MusicStyle.allCases) { style in
                                Button {
                                    viewModel.musicStyle = style
                                } label: {
                                    Text(style.label(isHindi: isHi))
                                        .font(.caption.bold())
                                        .padding(.horizontal, 12)
                                        .padding(.vertical, 8)
                                        .background(viewModel.musicStyle == style ? Color.purple : Color(white: 0.15))
                                        .foregroundColor(.white)
                                        .cornerRadius(10)
                                }
                            }
                        }
                    }
                }

                if viewModel.isGenerating {
                    VStack(alignment: .leading, spacing: 10) {
                        HStack {
                            Text(viewModel.stageMessage).font(.footnote)
                            Spacer()
                            Text("\(viewModel.progress)%").bold()
                        }
                        ProgressView(value: Double(viewModel.progress), total: 100)
                        Button(isHi ? "रद्द करें" : "Cancel", role: .destructive) {
                            viewModel.cancelGeneration()
                        }
                    }
                    .padding()
                    .background(Color(white: 0.14))
                    .cornerRadius(16)
                } else {
                    Button {
                        viewModel.generateVideo()
                    } label: {
                        Text(isHi ? "AI वीडियो बनाएं" : "Generate AI Video")
                            .font(.headline)
                            .frame(maxWidth: .infinity, minHeight: 52)
                            .background(LinearGradient(colors: [.purple, .cyan], startPoint: .leading, endPoint: .trailing))
                            .foregroundColor(.black)
                            .cornerRadius(16)
                    }
                }
            }
            .padding()
        }
        .background(Color(red: 0.04, green: 0.05, blue: 0.07))
    }
}

struct MyVideosView: View {
    @ObservedObject var viewModel: WangViewModel
    let onGoToCreate: () -> Void

    private var isHi: Bool { viewModel.language == .hindi }

    var body: some View {
        Group {
            if viewModel.myVideos.isEmpty {
                VStack(spacing: 12) {
                    Image(systemName: "film").font(.system(size: 48)).foregroundColor(.secondary)
                    Text(isHi ? "अभी कोई AI वीडियो नहीं है" : "No AI videos yet").font(.headline)
                    Button(isHi ? "पहला वीडियो बनाएं" : "Create Your First Video", action: onGoToCreate)
                        .buttonStyle(.borderedProminent)
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
            } else {
                List {
                    ForEach(viewModel.myVideos) { video in
                        VStack(alignment: .leading, spacing: 8) {
                            Text(video.prompt).font(.headline).lineLimit(2)
                            Text("\(video.aspectRatio) • \(video.durationSec)s • \(video.musicLabel)")
                                .font(.caption)
                                .foregroundColor(.cyan)
                            HStack {
                                Button(isHi ? "देखें" : "Preview") { viewModel.previewVideo = video }
                                    .buttonStyle(.borderedProminent)
                                Button("MP4") { viewModel.exportToPhotos(video) }
                                    .buttonStyle(.bordered)
                                Spacer()
                                Button(role: .destructive) { viewModel.deleteVideo(video) } label: {
                                    Image(systemName: "trash")
                                }
                            }
                        }
                        .padding(.vertical, 4)
                    }
                }
            }
        }
    }
}

struct VideoPreviewSheet: View {
    let video: GeneratedVideoItem
    @ObservedObject var viewModel: WangViewModel
    @State private var player: AVPlayer?

    var body: some View {
        NavigationStack {
            VStack(spacing: 16) {
                if let player {
                    VideoPlayer(player: player)
                        .cornerRadius(16)
                }
                Text(video.prompt).font(.footnote).lineLimit(3)
                HStack {
                    Button(viewModel.language == .hindi ? "MP4 सेव करें" : "Export MP4") {
                        viewModel.exportToPhotos(video)
                    }
                    .buttonStyle(.borderedProminent)

                    ShareLink(item: viewModel.localUrl(for: video)) {
                        Label(viewModel.language == .hindi ? "शेयर करें" : "Share", systemImage: "square.and.arrow.up")
                    }
                    .buttonStyle(.bordered)
                }
            }
            .padding()
            .navigationTitle("Video Preview")
            .onAppear {
                let p = AVPlayer(url: viewModel.localUrl(for: video))
                p.play()
                player = p
            }
            .onDisappear { player?.pause() }
        }
    }
}

struct ProfileAvatarView: View {
    let imageData: Data?
    let size: CGFloat

    var body: some View {
        Group {
            if let imageData, let uiImg = UIImage(data: imageData) {
                Image(uiImage: uiImg).resizable().scaledToFill()
            } else {
                Image(systemName: "person.crop.circle.fill").resizable().foregroundColor(.cyan)
            }
        }
        .frame(width: size, height: size)
        .clipShape(Circle())
        .overlay(Circle().stroke(LinearGradient(colors: [.purple, .cyan], startPoint: .topLeading, endPoint: .bottomTrailing), lineWidth: 2))
    }
}

struct ProfileSheet: View {
    @ObservedObject var viewModel: WangViewModel
    @Environment(\.dismiss) private var dismiss
    @State private var pickedAvatar: PhotosPickerItem?
    @State private var nameInput: String = ""

    var body: some View {
        NavigationStack {
            VStack(spacing: 16) {
                ProfileAvatarView(imageData: viewModel.profileImageData, size: 96)

                PhotosPicker(selection: $pickedAvatar, matching: .images) {
                    Text(viewModel.language == .hindi ? "फोटो चुनें" : "Choose Profile Photo")
                }
                .buttonStyle(.borderedProminent)
                .onChange(of: pickedAvatar) { item in
                    Task {
                        if let data = try? await item?.loadTransferable(type: Data.self) {
                            viewModel.updateProfilePhoto(data)
                        }
                    }
                }

                if viewModel.profileImageData != nil {
                    Button(viewModel.language == .hindi ? "हटाएं" : "Reset", role: .destructive) {
                        viewModel.removeProfilePhoto()
                    }
                }

                TextField("Creator Name", text: $nameInput)
                    .textFieldStyle(.roundedBorder)
                    .padding(.horizontal)

                Spacer()
            }
            .padding()
            .navigationTitle(viewModel.language == .hindi ? "क्रिएटर प्रोफाइल" : "Creator Profile")
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Save") {
                        viewModel.updateProfileName(nameInput)
                        dismiss()
                    }
                }
            }
            .onAppear { nameInput = viewModel.profileName }
        }
    }
}

struct BackendSettingsSheet: View {
    @ObservedObject var viewModel: WangViewModel
    @Environment(\.dismiss) private var dismiss
    @State private var urlInput: String = ""

    var body: some View {
        NavigationStack {
            Form {
                Section("Secure Backend URL") {
                    TextField("https://your-backend.example.com/", text: $urlInput)
                        .keyboardType(.URL)
                        .autocapitalization(.none)
                }
                if !viewModel.healthStatusText.isEmpty {
                    Section("Connection Status") {
                        Text(viewModel.healthStatusText).font(.footnote)
                    }
                }
            }
            .navigationTitle("Backend Server")
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Save & Test") {
                        viewModel.saveBackendUrl(urlInput)
                    }
                }
                ToolbarItem(placement: .cancellationAction) {
                    Button("Close") { dismiss() }
                }
            }
            .onAppear { urlInput = viewModel.backendUrl }
        }
    }
}
