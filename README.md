# MatUnCNN

Android native image upscaler powered by ncnn. Uses AI models to upscale images with high quality on-device, with Vulkan GPU acceleration.

**Forked from** [Tumuyan/RealSR-NCNN-Android](https://github.com/tumuyan/RealSR-NCNN-Android)

## Features

- **AI Image Upscaling** — select from multiple ncnn models (Real-ESRGAN, etc.)
- **Vulkan GPU Acceleration** — automatic Vulkan detection; falls back gracefully
- **Background Processing** — foreground service keeps upscaling running while the app is in the background
- **Batch Processing** — upscale multiple images in one run
- **Progress Tracking** — real-time percentage, elapsed time and ETA from ncnn stdout
- **Before/After Compare** — drag the split slider or press and hold **Hold to Compare** to peek at the original
- **Metadata & Transparency Preservation** — carries EXIF/GPS/camera/date/orientation data across processing and keeps source transparency in PNG/WebP results
- **Output Preview** — view, zoom, compare, save and share the result, with a preservation report
- **Result Caching** — in-memory LRU cache avoids redundant processing
- **Noexec Bypass** — runs binaries on noexec-mounted filesystems via `/proc/self/fd`
- **Dynamic Model Downloads** — pick model packs on first launch, only selected packs are downloaded, and add more anytime without re-downloading installed models (assets from GitLab Releases)
- **Model Management** — see real on-disk storage use per pack and total, and uninstall packs with confirmation to free space while keeping the shared runtime and other models
- **Debug Log** — 500-entry ring buffer with copy-to-clipboard and file save
- **Image Compression** — re-encode results to JPEG or lossy WebP with adjustable quality and maximum dimension, automatically or on demand
- **BitChord-Inspired Material 3 UI** — Apple Music-style SF Pro Display typography, large titles, inset grouped cards, squircle pill tabs, segmented controls, a transparent liquid-glass blurred floating bottom navigation and clean monochrome surfaces in light and dark themes with edge-to-edge system bars
- **Customizable** — tile size, thread count, save format/name, notification mode, compression settings, custom command arguments

## Requirements

- Android 8.0+ (API 26+)
- Vulkan-compatible GPU recommended (CPU fallback available)

## Installation

Download the latest APK from the [Releases](https://gitlab.com/celesth/matuncnn/-/releases) page and install it.

On first launch you choose which model packs to download; the required runtime files are installed automatically. You can add model packs or remove installed ones later from **Settings → Models** or the model picker. Removing a pack deletes its model files to free storage and keeps the shared runtime and your other models; packs can be downloaded again at any time.

## Building

```shell
./gradlew assembleRelease -Dorg.gradle.java.home=/path/to/jdk-17
```

Requires JDK 17 and Android SDK (command-line tools).

## Usage

1. Launch the app — choose the model packs you want to download
2. Tap the image card to select an image
3. Choose a model from the dropdown; use **Manage models** to add more packs later
4. Tap **Start Upscaling** to upscale
5. View the result in the output card, drag the split slider or hold **Hold to Compare** to check the original against the upscale, then save or share

Source EXIF metadata (camera, dates, GPS, orientation, and more) is copied to JPEG/PNG/WebP results. Transparency is kept when the result format supports alpha (PNG and WebP); JPEG and BMP cannot store it. The preview reports what was preserved and whether the selected format supports it.

Tweak settings in the **Settings** tab: tile size, thread count, save format, naming scheme, custom arguments, and notification mode.

## Tech Stack

- **ncnn** — neural network inference framework
- **ImageMagick** — image pre/post processing
- **Jetpack Compose / Material 3** — UI
- **Haze** — real-time backdrop blur for the liquid-glass navigation bar
- **SF Pro Display** — iOS system typography
- **Coil** — image loading
- **DataStore** — preferences persistence
- **AndroidX ExifInterface** — metadata preservation

## License

MIT
