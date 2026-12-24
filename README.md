# MatUnCNN

Turn low-resolution images into sharper, higher-resolution images — directly on your Android device.

MatUnCNN is an Android image upscaler powered by ncnn. It uses AI-based upscaling models such as Real-ESRGAN to enhance images locally, without requiring an internet connection for processing.

Choose an image, select an upscaling model, and let MatUnCNN do the work. You can preview the result, compare it with the original, and save or share the enhanced image.

**Download:** https://github.com/Celesth/matuncnn/releases  
**Source Code:** https://github.com/Celesth/matuncnn

---

## Screenshots

<!-- Replace these placeholders with actual screenshots. -->

| Home | Upscaling |
|:---:|:---:|
| ![Home screen](https://raw.githubusercontent.com/Celesth/storage/main/images/matuncnn/homescreen.png) | ![Upscaling progress](https://raw.githubusercontent.com/Celesth/storage/main/images/matuncnn/homescreen.png) |

| Before & After | Settings |
|:---:|:---:|
| ![Image comparison](screenshots/comparison.png) | ![Settings screen](https://raw.githubusercontent.com/Celesth/storage/main/images/matuncnn/setting.png) |

---

## What can it do?

- **AI Image Upscaling** — Enhance images using multiple AI models, including Real-ESRGAN.
- **On-device Processing** — Images are processed locally on your phone. No cloud processing or image uploads are required.
- **GPU Acceleration** — Uses Vulkan-compatible GPUs for faster processing, with CPU fallback when GPU acceleration isn't available.
- **Batch Upscaling** — Process multiple images in one session.
- **Background Processing** — Continue upscaling while using other apps.
- **Live Progress** — Track processing progress, elapsed time, and estimated time remaining.
- **Before & After Comparison** — Use the comparison slider or hold the comparison button to see the original image.
- **High-quality Output** — Preserve image transparency and supported EXIF metadata, including camera information, timestamps, and GPS data.
- **Image Compression** — Reduce output file size by converting results to JPEG or WebP with adjustable quality and dimensions.
- **Model Management** — Download only the models you need, add more later, or remove unused models to reclaim storage.
- **Output Preview** — View, zoom, compare, save, and share your enhanced images.

## Getting Started

### 1. Install MatUnCNN

Download and install the latest APK from the [Releases page](https://github.com/Celesth/matuncnn/releases).

### 2. Download your preferred models

On your first launch, MatUnCNN will let you choose which model packs to download.

You don't need to download everything. You can install additional models whenever you want.

### 3. Select an image

Tap the image selection card and choose a picture from your device.

### 4. Choose an upscaling model

Select the model you want to use. Different models can produce different results depending on the image.

### 5. Start upscaling

Tap **Start Upscaling** and follow the progress directly in the app.

### 6. Preview and save

Compare the enhanced image against the original, zoom in to inspect the details, and save or share the result.

---

## Models & Storage

MatUnCNN supports downloadable model packs, so you only install what you actually need.

- Download additional model packs at any time.
- View storage usage for individual packs and the total installation.
- Remove unused model packs to free up space.
- Re-download removed models whenever needed.

The shared runtime files are kept when removing individual model packs, so you don't have to reinstall everything.

## Image Quality & Metadata

MatUnCNN aims to preserve more than just the image itself.

**Metadata preservation:** Supported EXIF information, including camera details, timestamps, GPS information, and image orientation, is carried over to processed images where possible.

**Transparency preservation:** PNG and WebP outputs retain transparency when supported. JPEG and BMP do not support transparency.

**Output compression:** Choose JPEG or lossy WebP, adjust quality, and set a maximum output dimension to manage file size.

The output preview includes a preservation report showing what was retained.

## Customization

MatUnCNN includes settings to adjust how images are processed and saved:

- Tile size
- Processing thread count
- Output format
- Output filename and naming scheme
- Image compression quality and dimensions
- Notification behavior
- Custom processing arguments

A debug log is also available for troubleshooting, with options to copy or save logs.

---

## Requirements

- Android 8.0 (API 26) or newer.
- Vulkan-compatible GPU recommended for hardware acceleration.
- CPU processing is available as a fallback.

Actual processing speed depends on your device, available memory, image resolution, and selected model.

## Frequently Asked Questions

**Does MatUnCNN require an internet connection?**

No. Image processing happens locally on your device. An internet connection is only needed to download the application or additional model packs.

**Do I need to download every model?**

No. You can select the model packs you want during setup and download more later.

**Can I upscale multiple images?**

Yes. MatUnCNN supports batch processing.

**Can I use MatUnCNN while doing something else?**

Yes. Processing can continue in the background through an Android foreground service.

**Why is upscaling slow on my device?**

Upscaling can be computationally demanding. Performance depends on your GPU, CPU, available RAM, image size, and model. Vulkan acceleration is recommended where supported.

**Will my original image be modified?**

No. The processed result is saved separately, leaving the original image untouched.

---

## Credits

MatUnCNN is forked from [Tumuyan/RealSR-NCNN-Android](https://github.com/tumuyan/RealSR-NCNN-Android).

Built with:

- ncnn — Neural network inference.
- ImageMagick — Image processing.
- Jetpack Compose and Material 3 — Android interface.
- Haze — Background blur effects.
- Coil — Image loading.
- AndroidX ExifInterface — Image metadata handling.
- DataStore — Preferences storage.

## License

MatUnCNN is licensed under the MIT License. See [LICENSE](https://github.com/Celesth/MatUnCNN/blob/main/LICENSE.md) for details.
