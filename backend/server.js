import "dotenv/config";
import express from "express";
import cors from "cors";
import helmet from "helmet";
import rateLimit from "express-rate-limit";
import multer from "multer";
import Replicate from "replicate";
import ffmpeg from "fluent-ffmpeg";
import ffmpegPath from "ffmpeg-static";
import { v4 as uuidv4 } from "uuid";
import fs from "node:fs";
import fsp from "node:fs/promises";
import path from "node:path";
import { pipeline } from "node:stream/promises";
import { Readable } from "node:stream";

if (!process.env.REPLICATE_API_TOKEN) {
  console.error("ERROR: REPLICATE_API_TOKEN is missing in .env");
  process.exit(1);
}

ffmpeg.setFfmpegPath(ffmpegPath);

const app = express();
const PORT = Number(process.env.PORT || 3000);
const VIDEO_MODEL = process.env.VIDEO_MODEL || "bytedance/seedance-2.0";
const MUSIC_MODEL = process.env.MUSIC_MODEL || "google/lyria-2";
const VIDEO_RESOLUTION = process.env.VIDEO_RESOLUTION || "720p";

const OUTPUT_DIR = path.resolve("outputs");
const TEMP_DIR = path.resolve("tmp");
await fsp.mkdir(OUTPUT_DIR, { recursive: true });
await fsp.mkdir(TEMP_DIR, { recursive: true });

const replicate = new Replicate({
  auth: process.env.REPLICATE_API_TOKEN,
});

app.use(helmet({ crossOriginResourcePolicy: { policy: "cross-origin" } }));
app.use(cors());
app.use(express.json({ limit: "2mb" }));

const generateLimiter = rateLimit({
  windowMs: 15 * 60 * 1000,
  max: 30,
  standardHeaders: true,
  legacyHeaders: false,
  message: { error: "Too many video generation requests. Please wait a few minutes." },
});

const upload = multer({
  storage: multer.memoryStorage(),
  limits: { fileSize: 10 * 1024 * 1024 },
  fileFilter: (_req, file, cb) => {
    const allowed = ["image/jpeg", "image/png", "image/webp"];
    if (allowed.includes(file.mimetype)) cb(null, true);
    else cb(new Error("Only JPG, PNG, and WEBP images are supported."));
  },
});

const jobs = new Map();

const MUSIC_PRESETS = {
  cinematic:
    "Cinematic orchestral soundtrack, sweeping emotional strings, warm brass, subtle percussion, film score, instrumental only",
  lofi:
    "Chill lo-fi hip hop beat, warm Rhodes electric piano, soft vinyl texture, gentle mellow drums, relaxing background music, instrumental only",
  indian_classical:
    "Modern Indian fusion instrumental, serene bansuri flute, soft tabla rhythm, warm acoustic sitar and ambient pads, soulful cinematic mood, instrumental only",
  upbeat:
    "Upbeat modern electronic pop background music, crisp synth chords, energetic groove, clean bassline, positive vibe, instrumental only",
  ambient:
    "Dreamy atmospheric ambient soundscape, ethereal synth pads, gentle piano notes, calm meditative mood, instrumental only",
};

const VALID_ASPECT_RATIOS = new Set(["9:16", "16:9", "1:1"]);

const VALID_FILTERS = new Set([
  "none",
  "black_and_white",
  "vintage",
  "cyberpunk",
  "warm_film",
]);

const FILTER_PROMPT_HINTS = {
  black_and_white: "high-contrast monochrome black and white cinematography, film noir lighting",
  vintage: "warm retro 1970s vintage film aesthetic, subtle film grain, muted nostalgic tones",
  cyberpunk: "neon cyberpunk aesthetic, vibrant magenta and electric cyan highlights, moody contrast",
  warm_film: "warm golden hour Kodak Portra film color grading, rich amber highlights",
};

const FFMPEG_VIDEO_FILTERS = {
  black_and_white: "hue=s=0,eq=contrast=1.15:brightness=0.02",
  vintage:
    "colorchannelmixer=.393:.769:.189:0:.349:.686:.168:0:.272:.534:.131,eq=contrast=1.06:brightness=0.02",
  cyberpunk:
    "eq=contrast=1.22:saturation=1.45,colorbalance=bs=0.25:ms=-0.1:rs=0.15:bh=0.2:rh=0.1",
  warm_film: "eq=contrast=1.08:saturation=1.12,colorbalance=rs=0.14:gs=0.04:bs=-0.12",
};

function containsDevanagari(text) {
  return /[\u0900-\u097F]/.test(text);
}

async function enhanceHindiPromptIfConfigured(prompt) {
  if (!containsDevanagari(prompt) || !process.env.GEMINI_API_KEY) {
    return prompt;
  }
  try {
    const res = await fetch(
      `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${process.env.GEMINI_API_KEY}`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          contents: [
            {
              parts: [
                {
                  text: `Translate and expand this Hindi video prompt into a vivid English visual prompt for an AI video generator (keep it under 120 words, cinematic lighting and camera details; keep any spoken dialogue inside double quotes in Hindi if requested). Return ONLY the prompt text:\n\n${prompt}`,
                },
              ],
            },
          ],
        }),
      }
    );
    if (!res.ok) return prompt;
    const data = await res.json();
    const translated = data?.candidates?.[0]?.content?.parts?.[0]?.text?.trim();
    return translated || prompt;
  } catch {
    return prompt;
  }
}

async function downloadToFile(url, destPath) {
  const response = await fetch(url);
  if (!response.ok) {
    throw new Error(`Failed to download media (${response.status})`);
  }
  const fileStream = fs.createWriteStream(destPath);
  await pipeline(Readable.fromWeb(response.body), fileStream);
}

function extractOutputUrl(output) {
  if (!output) return null;
  if (typeof output === "string") return output;
  if (Array.isArray(output) && output.length > 0) return extractOutputUrl(output[0]);
  if (typeof output === "object" && typeof output.url === "function") return output.url();
  if (typeof output === "object" && typeof output.url === "string") return output.url;
  return String(output);
}

async function pollReplicatePrediction(predictionId, job, { startPct, endPct, label }) {
  const startedAt = Date.now();
  while (true) {
    if (job.cancelled) {
      try {
        await replicate.predictions.cancel(predictionId);
      } catch {}
      throw new Error("Generation cancelled by user.");
    }

    const latest = await replicate.predictions.get(predictionId);
    job.activePredictionId = predictionId;

    if (latest.status === "succeeded") {
      job.progress = endPct;
      return latest.output;
    }
    if (latest.status === "failed") {
      throw new Error(latest.error || `${label} failed on AI provider.`);
    }
    if (latest.status === "canceled") {
      throw new Error("Generation was cancelled.");
    }

    const elapsedSec = (Date.now() - startedAt) / 1000;
    if (latest.status === "starting") {
      job.progress = Math.min(startPct + 4, endPct - 10);
      job.stageMessage = `${label}: Warming up GPU worker...`;
    } else {
      const ratio = 1 - Math.exp(-elapsedSec / 45);
      job.progress = Math.round(startPct + ratio * (endPct - startPct - 2));
      job.stageMessage = `${label}: Rendering frames (${Math.round(elapsedSec)}s)...`;
    }

    await new Promise((r) => setTimeout(r, 2000));
  }
}

function muxVideoWithMusic({ videoPath, audioPath, outputPath, durationSec, filter = "none" }) {
  return new Promise((resolve, reject) => {
    const fadeOutStart = Math.max(0.5, durationSec - 1.0);
    const vf = FFMPEG_VIDEO_FILTERS[filter];
    const videoOptions = vf
      ? ["-vf", vf, "-c:v", "libx264", "-preset", "fast", "-crf", "20", "-pix_fmt", "yuv420p"]
      : ["-c:v", "copy"];

    ffmpeg()
      .input(videoPath)
      .input(audioPath)
      .outputOptions([
        ...videoOptions,
        "-c:a aac",
        "-b:a 192k",
        "-map 0:v:0",
        "-map 1:a:0",
        `-t ${durationSec}`,
        `-af afade=t=in:st=0:d=0.5,afade=t=out:st=${fadeOutStart}:d=1.0,volume=0.85`,
        "-movflags +faststart",
      ])
      .on("end", () => resolve())
      .on("error", (err) => reject(err))
      .save(outputPath);
  });
}

function finalizeVideo({ inputPath, outputPath, filter = "none" }) {
  return new Promise((resolve, reject) => {
    const vf = FFMPEG_VIDEO_FILTERS[filter];
    const options = vf
      ? [
          "-vf",
          vf,
          "-c:v",
          "libx264",
          "-preset",
          "fast",
          "-crf",
          "20",
          "-pix_fmt",
          "yuv420p",
          "-c:a",
          "copy",
          "-movflags",
          "+faststart",
        ]
      : ["-c", "copy", "-movflags", "+faststart"];

    ffmpeg(inputPath)
      .outputOptions(options)
      .on("end", () => resolve())
      .on("error", (err) => reject(err))
      .save(outputPath);
  });
}

async function runGenerationJob(jobId, params, imageFile) {
  const job = jobs.get(jobId);
  const tempFiles = [];

  try {
    const { prompt, aspectRatio, duration, musicMode, musicStyle, musicPrompt, filter } = params;

    let uploadedImageUrl = null;
    if (imageFile) {
      job.status = "processing";
      job.stage = "uploading_image";
      job.stageMessage = "Uploading reference image securely...";
      job.progress = 10;

      const blob = new Blob([imageFile.buffer], { type: imageFile.mimetype });
      const uploaded = await replicate.files.create(blob, {
        filename: imageFile.originalname || "reference.jpg",
        content_type: imageFile.mimetype,
      });
      uploadedImageUrl = uploaded?.urls?.get;
      if (!uploadedImageUrl) {
        throw new Error("Failed to upload reference image to AI provider.");
      }
    }

    job.status = "processing";
    job.stage = "generating_video";
    job.stageMessage = "Starting AI video generation...";
    job.progress = 15;

    const basePrompt = await enhanceHindiPromptIfConfigured(prompt);
    const filterHint = FILTER_PROMPT_HINTS[filter];
    const finalPrompt = filterHint ? `${basePrompt}, ${filterHint}` : basePrompt;

    const videoInput = {
      prompt: finalPrompt,
      aspect_ratio: aspectRatio,
      duration,
      resolution: VIDEO_RESOLUTION,
      generate_audio: musicMode === "native",
    };
    if (uploadedImageUrl) {
      videoInput.image = uploadedImageUrl;
    }

    const videoPrediction = await replicate.predictions.create({
      model: VIDEO_MODEL,
      input: videoInput,
    });

    const musicEndPct = musicMode === "ai_music" ? 68 : 92;
    const videoOutput = await pollReplicatePrediction(videoPrediction.id, job, {
      startPct: 18,
      endPct: musicEndPct,
      label: "Generating AI Video",
    });

    const rawVideoUrl = extractOutputUrl(videoOutput);
    if (!rawVideoUrl) {
      throw new Error("Video model finished without returning a video URL.");
    }

    const rawVideoPath = path.join(TEMP_DIR, `${jobId}_raw.mp4`);
    tempFiles.push(rawVideoPath);
    job.stageMessage = "Downloading generated video...";
    await downloadToFile(rawVideoUrl, rawVideoPath);

    const finalFilename = `${jobId}.mp4`;
    const finalOutputPath = path.join(OUTPUT_DIR, finalFilename);

    if (musicMode === "ai_music") {
      if (job.cancelled) throw new Error("Generation cancelled by user.");
      job.stage = "generating_music";
      job.progress = 72;
      job.stageMessage = "Composing AI background music...";

      const basePreset = MUSIC_PRESETS[musicStyle] || MUSIC_PRESETS.cinematic;
      const finalMusicPrompt =
        musicStyle === "custom" && musicPrompt?.trim()
          ? `${musicPrompt.trim()}, instrumental background music, no vocals`
          : basePreset;

      const musicPrediction = await replicate.predictions.create({
        model: MUSIC_MODEL,
        input: {
          prompt: finalMusicPrompt,
          negative_prompt: "vocals, singing, speech, spoken word, harsh noise, distortion",
        },
      });

      const musicOutput = await pollReplicatePrediction(musicPrediction.id, job, {
        startPct: 74,
        endPct: 90,
        label: "Composing AI Music",
      });

      const rawAudioUrl = extractOutputUrl(musicOutput);
      if (!rawAudioUrl) {
        throw new Error("AI music model did not return an audio file.");
      }

      const rawAudioPath = path.join(TEMP_DIR, `${jobId}_music.wav`);
      tempFiles.push(rawAudioPath);
      await downloadToFile(rawAudioUrl, rawAudioPath);

      job.stage = "mixing_audio";
      job.progress = 94;
      job.stageMessage = "Mixing AI music with video & exporting MP4...";

      await muxVideoWithMusic({
        videoPath: rawVideoPath,
        audioPath: rawAudioPath,
        outputPath: finalOutputPath,
        durationSec: duration,
        filter,
      });
    } else {
      job.stage = "finalizing";
      job.progress = 95;
      job.stageMessage =
        filter && filter !== "none"
          ? "Applying visual filter & optimizing MP4..."
          : "Optimizing MP4 for mobile playback...";
      await finalizeVideo({
        inputPath: rawVideoPath,
        outputPath: finalOutputPath,
        filter,
      });
    }

    const stat = await fsp.stat(finalOutputPath);
    job.status = "completed";
    job.stage = "completed";
    job.progress = 100;
    job.stageMessage = "Video ready!";
    job.filename = finalFilename;
    job.fileSizeBytes = stat.size;
    job.completedAt = Date.now();
  } catch (err) {
    console.error(`[Job ${jobId}] Error:`, err);
    job.status = job.cancelled ? "cancelled" : "failed";
    job.stage = job.status;
    job.error = err?.message || "Unexpected error during AI video generation.";
    job.stageMessage = job.error;
  } finally {
    job.activePredictionId = null;
    for (const file of tempFiles) {
      fsp.unlink(file).catch(() => {});
    }
  }
}

app.get("/api/health", (_req, res) => {
  res.json({
    status: "ok",
    app: "Wang AI Video Maker API",
    videoModel: VIDEO_MODEL,
    musicModel: MUSIC_MODEL,
  });
});

app.post("/api/videos/generate", generateLimiter, upload.single("image"), (req, res) => {
  const prompt = String(req.body.prompt || "").trim();
  const aspectRatio = String(req.body.aspectRatio || "9:16").trim();
  const duration = Number(req.body.duration || 5);
  const musicMode = String(req.body.musicMode || "ai_music").trim();
  const musicStyle = String(req.body.musicStyle || "cinematic").trim();
  const musicPrompt = String(req.body.musicPrompt || "").trim();
  const filter = String(req.body.filter || "none").trim().toLowerCase();

  if (!prompt && !req.file) {
    return res.status(400).json({ error: "Please enter a text prompt or upload an image." });
  }
  if (prompt.length > 2000) {
    return res.status(400).json({ error: "Prompt is too long (max 2000 characters)." });
  }
  if (!VALID_ASPECT_RATIOS.has(aspectRatio)) {
    return res.status(400).json({ error: "Aspect ratio must be 9:16, 16:9, or 1:1." });
  }
  if (!Number.isInteger(duration) || duration < 4 || duration > 15) {
    return res.status(400).json({ error: "Duration must be an integer between 4 and 15 seconds." });
  }
  if (!VALID_FILTERS.has(filter)) {
    return res.status(400).json({
      error: "Filter must be none, black_and_white, vintage, cyberpunk, or warm_film.",
    });
  }

  const jobId = uuidv4();
  const job = {
    jobId,
    status: "queued",
    stage: "queued",
    progress: 5,
    stageMessage: "Queued for AI processing...",
    prompt: prompt || "Animate this image naturally",
    aspectRatio,
    duration,
    musicMode,
    musicStyle,
    filter,
    mode: req.file ? "image_to_video" : "text_to_video",
    filename: null,
    fileSizeBytes: null,
    error: null,
    cancelled: false,
    activePredictionId: null,
    createdAt: Date.now(),
  };

  jobs.set(jobId, job);

  runGenerationJob(
    jobId,
    {
      prompt: job.prompt,
      aspectRatio,
      duration,
      musicMode,
      musicStyle,
      musicPrompt,
      filter,
    },
    req.file || null
  );

  return res.status(202).json({
    jobId,
    status: job.status,
    progress: job.progress,
    stageMessage: job.stageMessage,
  });
});

app.get("/api/videos/status/:jobId", (req, res) => {
  const job = jobs.get(req.params.jobId);
  if (!job) {
    return res.status(404).json({ error: "Video generation job not found." });
  }

  const baseUrl = `${req.protocol}://${req.get("host")}`;
  const videoUrl =
    job.status === "completed" && job.filename
      ? `${baseUrl}/api/videos/file/${job.filename}`
      : null;

  return res.json({
    jobId: job.jobId,
    status: job.status,
    stage: job.stage,
    progress: job.progress,
    stageMessage: job.stageMessage,
    videoUrl,
    aspectRatio: job.aspectRatio,
    duration: job.duration,
    filter: job.filter,
    fileSizeBytes: job.fileSizeBytes,
    error: job.error,
  });
});

app.post("/api/videos/cancel/:jobId", async (req, res) => {
  const job = jobs.get(req.params.jobId);
  if (!job) return res.status(404).json({ error: "Job not found." });
  job.cancelled = true;
  if (job.activePredictionId) {
    try {
      await replicate.predictions.cancel(job.activePredictionId);
    } catch {}
  }
  return res.json({ jobId: job.jobId, status: "cancelling" });
});

app.get("/api/videos/file/:filename", (req, res) => {
  const safeName = path.basename(req.params.filename);
  const filePath = path.join(OUTPUT_DIR, safeName);
  if (!fs.existsSync(filePath)) {
    return res.status(404).json({ error: "Video file not found or expired." });
  }
  res.setHeader("Content-Type", "video/mp4");
  res.setHeader("Content-Disposition", `inline; filename="WangAI_${safeName}"`);
  return res.sendFile(filePath);
});

app.use((err, _req, res, _next) => {
  res.status(400).json({ error: err.message || "Bad request" });
});

setInterval(async () => {
  const cutoff = Date.now() - 24 * 60 * 60 * 1000;
  for (const [id, job] of jobs.entries()) {
    if (job.createdAt < cutoff) {
      if (job.filename) {
        await fsp.unlink(path.join(OUTPUT_DIR, job.filename)).catch(() => {});
      }
      jobs.delete(id);
    }
  }
}, 60 * 60 * 1000);

app.listen(PORT, () => {
  console.log(`Wang AI Video Maker backend listening on http://0.0.0.0:${PORT}`);
});
