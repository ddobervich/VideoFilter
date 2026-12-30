# VideoFilter
This repository contains an image and webcam filter framework for my APCS class.  Students write filters
(classes in the `Filters` package that implement `PixelFilter`) that change an image pixel by pixel, and see
the result live on a still image or a webcam feed.

## Requirements
- **Java 17 or newer** (JDK 17, 21 or 25), on Windows, Mac or Linux.  The framework uses Processing 4's
  `core.jar`, which needs Java 17.
- Everything else is in the `lib` folder.

## Setup (IntelliJ)
1. Open the project folder in IntelliJ.
2. In **File > Project Structure > Project**, set the SDK to a JDK 17 or newer (and the language level to 17 or newer).
3. In **File > Project Structure > Modules > Dependencies**, add the `lib` folder (**+ > JARs or Directories**).
4. Mark `src` as the sources root, and make sure the working directory of the run configuration is the
   project folder (the one that contains `src` and `images`), so the filter list and the images can be found.
5. Run `RunMe`.

## Using it
`RunMe` opens an image (or use `DisplayWindow.getInputInteractively(...)` to choose an image or the webcam).
In the window:

| Key | Action |
|-----|--------|
| `f` | choose a filter |
| `s` | switch between the original and the filtered image |
| `p` | pause / unpause (for a still image: re-filter every frame) |
| `b` | choose a different image source (image file or webcam) |

All other keys are passed to the filter's `keyPressed` method if it implements `Interactive`.

Video files (such as .mp4) are not supported right now.  The video code is still in `DisplayWindow`,
commented out and marked `VIDEO (unsupported for now)`, so it can be restored later.

## Webcam notes
- **Mac:** the webcam uses Apple's AVFoundation (through `webcam-capture-driver-native`) and works on both
  Apple Silicon and Intel Macs.  The first time the webcam is used, macOS asks whether the app that launched
  the program (e.g. IntelliJ or Terminal) may use the camera.  If that was denied, turn it on in
  **System Settings > Privacy & Security > Camera**, then restart that app.
- **Windows / Linux:** the webcam uses webcam-capture's built-in driver.
- On newer JDKs, Java may print warnings like "A restricted method in java.lang.System has been called".
  They are harmless.  To hide them, add `--enable-native-access=ALL-UNNAMED` to the run configuration's VM options.
