# SuperWhisper (Android)

Minimalist offline voice typing companion built with Jetpack Compose and **sherpa-onnx** (Whisper `base.en` int8).

The APK stays lightweight (`arm64-v8a` only, **no bundled ONNX model**) and downloads the Whisper `base.en` int8 model once on first launch into `filesDir/model`.

## Setup (Local Build)

### 1. Download `sherpa-onnx` AAR (`v2.0.4`)

```bash
mkdir -p app/libs
curl -sSL -o app/libs/sherpa-onnx-2.0.4.aar \
  https://github.com/k2-fsa/sherpa-onnx/releases/download/v2.0.4/sherpa-onnx-2.0.4.aar
```

> `sherpa-onnx-2.0.4.aar` already bundles the official `com.k2fsa.sherpa.onnx.*` Kotlin API classes.

### 2. Build & Test

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

> Note: Signed builds require `debug.keystore` (debug) or `my-upload-key.jks` (release). GitHub Actions compiles the debug APK automatically on pushes to `main` and pull requests.

## Offline Architecture

- **First-launch model download:** `ModelDownloader` fetches `base.en-encoder.int8.onnx`, `base.en-decoder.int8.onnx`, and `base.en-tokens.txt` (`153.2 MB` total) from Hugging Face using standard JDK `HttpURLConnection`, supports resuming via `.part` files, checks free space & metered networks, and verifies SHA-256 checksums before renaming to `filesDir/model`.
- **100% offline dictation:** `SherpaOnnxTranscriptionEngine` loads `OfflineRecognizer(assetManager = null, ...)` from absolute file paths once on `Dispatchers.IO`. Audio capture (`PcmAudioRecorder`, 16 kHz mono PCM16) and transcription never touch the network.

## License & Third-Party Notices

This project is licensed under the [GNU General Public License v3.0 or later (GPL-3.0-or-later)](LICENSE).

- [tinyasr](https://github.com/dkaraush/tinyasr) & [TelegramMessenger/TinyASR](https://huggingface.co/TelegramMessenger/TinyASR) — GPL-3.0-or-later
- [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx) — Apache License 2.0
- OpenAI Whisper `base.en` weights (via `csukuangfj/sherpa-onnx-whisper-base.en`) — MIT License
- **Newsreader** & **Plus Jakarta Sans** fonts — SIL Open Font License 1.1
