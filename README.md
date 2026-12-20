# MatUnCNN

Android native image upscaler powered by ncnn. Uses AI models to upscale images with high quality on-device, with Vulkan GPU acceleration.

**Forked from** [Tumuyan/RealSR-NCNN-Android](https://github.com/tumuyan/RealSR-NCNN-Android)

## Features

- **AI Image Upscaling** — select from multiple ncnn models (Real-ESRGAN, etc.)
- **Vulkan GPU Acceleration** — automatic Vulkan detection; falls back gracefully
- **Background Processing** — foreground service keeps upscaling running while the app is in the background
- **Batch Processing** — upscale multiple images in one run
- **Progress Tracking** — real-time percentage, elapsed time and ETA from ncnn stdout
- **Before/After Compare** — slider to compare the original and upscaled image inline
- **Output Preview** — view and compare inline; save or share the result
- **Result Caching** — in-memory LRU cache avoids redundant processing
- **Noexec Bypass** — runs binaries on noexec-mounted filesystems via `/proc/self/fd`
- **Dynamic Model Downloads** — pick model packs on first launch, only selected packs are downloaded, and add more anytime without re-downloading installed models (assets from GitLab Releases)
- **Debug Log** — 500-entry ring buffer with copy-to-clipboard and file save
- **Image Compression** — re-encode results to JPEG or lossy WebP with adjustable quality and maximum dimension, automatically or on demand
- **Material 3 UI** — light/dark theme, bottom navigation, card-based settings, bottom-sheet model picker, scrollable category tabs
- **Customizable** — tile size, thread count, save format/name, notification mode, compression settings, custom command arguments

## Requirements

- Android 8.0+ (API 26+)
- Vulkan-compatible GPU recommended (CPU fallback available)

## Installation

Download the latest APK from the [Releases](https://gitlab.com/celesth/matuncnn/-/releases) page and install it.

On first launch you choose which model packs to download; the required runtime files are installed automatically. You can add or manage model packs later from **Settings → Models** or the model picker.

## Building

```shell
./gradlew assembleRelease -Dorg.gradle.java.home=/path/to/jdk-17
```

Requires JDK 17 and Android SDK (command-line tools).

## Usage

1. Launch the app — choose the model packs you want to download
2. Tap the image card to select an image
3. Choose a model from the dropdown; use **Manage models** to add more packs later
4. Tap **Run** to upscale
5. View the result in the output card; save or share from there

Tweak settings in the **Settings** tab: tile size, thread count, save format, naming scheme, custom arguments, and notification mode.

## Tech Stack

- **ncnn** — neural network inference framework
- **ImageMagick** — image pre/post processing
- **Jetpack Compose / Material 3** — UI
- **Coil** — image loading
- **DataStore** — preferences persistence

## License

MIT
