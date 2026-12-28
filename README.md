# SuperWhisper (Android)

Minimalist offline voice typing companion built with Jetpack Compose and **sherpa-onnx** (Whisper `base.en` int8).

The repository intentionally excludes large prebuilt native libraries and ONNX model weights to keep the codebase lightweight. Download them locally before building the app.

## Setup

### 1. Download `sherpa-onnx` AAR (`v2.0.4`)

```bash
mkdir -p app/libs
curl -sSL -o app/libs/sherpa-onnx-2.0.4.aar \
  https://github.com/k2-fsa/sherpa-onnx/releases/download/v2.0.4/sherpa-onnx-2.0.4.aar
```

> `sherpa-onnx-2.0.4.aar` already bundles the official `com.k2fsa.sherpa.onnx.*` Kotlin API classes.

### 2. Download Whisper `base.en` int8 model files

```bash
curl -sSL -o /tmp/sherpa-onnx-whisper-base.en.tar.bz2 \
  https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-whisper-base.en.tar.bz2

mkdir -p app/src/main/assets
tar -xjf /tmp/sherpa-onnx-whisper-base.en.tar.bz2 -C app/src/main/assets \
  sherpa-onnx-whisper-base.en/base.en-encoder.int8.onnx \
  sherpa-onnx-whisper-base.en/base.en-decoder.int8.onnx \
  sherpa-onnx-whisper-base.en/base.en-tokens.txt
rm -f /tmp/sherpa-onnx-whisper-base.en.tar.bz2
```

### 3. Build & Test

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

> Note: `assembleDebug` requires `debug.keystore` in the repository root (or your Android Studio/CI signing configuration).

## Offline Engine Notes

- `SherpaOnnxTranscriptionEngine` loads `OfflineRecognizer` once on `Dispatchers.IO`.
- `PcmAudioRecorder` records 16 kHz mono PCM16 audio with pause/resume/cancel support and converts samples to normalized `FloatArray` values on stop.
- Zero cloud transcription calls or `INTERNET` permissions are used.
