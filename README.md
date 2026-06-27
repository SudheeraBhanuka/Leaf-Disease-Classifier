# 🌿 Leaf Disease Classifier — Android App

An Android application built with **Kotlin + Jetpack Compose** that uses a **TensorFlow Lite** model to classify leaf diseases entirely on-device (no internet required).

---

## 📱 Features
- Live camera preview using **CameraX**
- On-device inference using **TFLite Interpreter**
- Shows **all class probabilities** sorted highest → lowest
- Animated probability bars
- Clean greenish modern UI
- No Firebase, no cloud APIs

---

## 🚀 Getting Started

### Prerequisites
- Android Studio **Hedgehog (2023.1.1)** or newer
- Android SDK **35** (API 35)
- JDK **17** or newer
- A physical Android device (API 26+) or emulator with camera support

---

## ⚙️ Setup Steps

### Step 1 — Generate the Gradle Wrapper JAR
The `gradle-wrapper.jar` could not be bundled. Run this once after unzipping:

**Option A (recommended):** Open Android Studio → it will detect the project and offer to set up Gradle automatically.

**Option B (command line):**
```bash
# Install Gradle 8.7 locally, then run:
gradle wrapper --gradle-version=8.7
```

### Step 2 — Open in Android Studio
1. Unzip the project
2. Open Android Studio → **File → Open** → select the `LeafDiseaseClassifier` folder
3. Wait for Gradle sync to complete (first sync downloads dependencies — needs internet)

### Step 3 — Run the App
1. Connect an Android device via USB with **Developer Options + USB Debugging** enabled
2. Click the **Run ▶** button in Android Studio
3. Grant camera permission when prompted

---

## 📁 Project Structure

```
LeafDiseaseClassifier/
├── app/
│   └── src/main/
│       ├── assets/
│       │   ├── model.tflite          ← TFLite model (already included)
│       │   └── labels.txt            ← One class label per line
│       ├── java/com/leaf/classifier/
│       │   ├── MainActivity.kt       ← Entry point + navigation
│       │   ├── ml/
│       │   │   └── Classifier.kt     ← TFLite inference engine
│       │   ├── utils/
│       │   │   └── ImageUtils.kt     ← Bitmap helpers
│       │   └── ui/
│       │       ├── AppState.kt       ← Shared state
│       │       ├── Screen.kt         ← Navigation routes
│       │       ├── theme/
│       │       │   └── Theme.kt      ← Green color scheme
│       │       └── screens/
│       │           ├── HomeScreen.kt
│       │           ├── CameraScreen.kt
│       │           ├── ResultScreen.kt
│       │           └── PermissionScreen.kt
│       └── res/
│           ├── values/strings.xml
│           ├── values/themes.xml
│           └── xml/file_paths.xml
├── gradle/
│   ├── libs.versions.toml            ← Dependency version catalog
│   └── wrapper/
│       └── gradle-wrapper.properties
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

---

## 🔄 Replacing the TFLite Model

1. Copy your new `.tflite` file to:
   ```
   app/src/main/assets/model.tflite
   ```
2. Update the labels file at:
   ```
   app/src/main/assets/labels.txt
   ```
   — one label per line, in the **same order** as your model's output classes.

3. If your model uses a **different input size** (not 224×224), open `Classifier.kt` and change:
   ```kotlin
   private const val INPUT_SIZE = 224  // Change to your model's input size
   ```

4. If your model uses **[-1, 1] normalization** instead of [0, 1]:
   Open `Classifier.kt` → `preprocessBitmap()` and change:
   ```kotlin
   // Current (divides by 255):
   val r = ((pixel shr 16) and 0xFF) / PIXEL_MAX
   
   // For [-1, 1] normalization:
   val r = ((pixel shr 16) and 0xFF) / 127.5f - 1f
   ```

---

## 📦 Dependencies

| Library | Version | Purpose |
|---|---|---|
| Jetpack Compose BOM | 2024.09.00 | UI framework |
| CameraX | 1.3.4 | Camera preview & capture |
| TensorFlow Lite | 2.14.0 | On-device inference |
| TFLite Support | 0.4.4 | Image preprocessing helpers |
| Accompanist Permissions | 0.34.0 | Runtime permission handling |
| Navigation Compose | 2.7.7 | Screen navigation |
| Coil Compose | 2.7.0 | Image display |

---

## 🏗️ Architecture

```
MainActivity
    └── NavHost
            ├── HomeScreen       → User entry point
            ├── PermissionScreen → Requests camera access
            ├── CameraScreen     → CameraX live preview + capture
            └── ResultScreen     → Shows inference results
                
AppState (shared mutable state)
    ├── capturedBitmap: Bitmap?
    └── results: List<ClassificationResult>

Classifier (TFLite wrapper)
    ├── loadModelFile()    → memory-maps model.tflite from assets
    ├── loadLabels()       → reads labels.txt from assets
    ├── classify(bitmap)   → runs inference, returns sorted results
    └── preprocessBitmap() → resize + normalize pixel values
```

---

## 🌿 App Screenshots (Flow)

```
[Home Screen]                [Camera Screen]           [Result Screen]
┌─────────────────┐         ┌─────────────────┐       ┌─────────────────┐
│                 │         │   [Live Feed]   │       │ Classification  │
│    🌿 Leaf      │         │                 │       │   Results       │
│    Disease      │   →     │                 │  →    │                 │
│   Classifier    │         │   [  📷  ]      │       │ 1. Healthy  85%│
│                 │         │                 │       │ 2. Blast     8%│
│ [Capture Image] │         │                 │       │ ...             │
└─────────────────┘         └─────────────────┘       └─────────────────┘
```

---

## 🐛 Troubleshooting

| Issue | Fix |
|---|---|
| App crashes on launch | Ensure `model.tflite` is in `assets/` folder |
| "Camera failed" error | Run on a physical device, not emulator |
| Wrong class names shown | Update `labels.txt` to match your model's output order |
| Low accuracy | Check that `INPUT_SIZE` and normalization match your model's training config |
| Gradle sync fails | Ensure you have internet access and JDK 17+ installed |

---

## 📄 License
MIT — free to use and modify.
