# Sign Language App

An Android app that recognizes English alphabet hand signs (A–Z) in real time using a TensorFlow Lite model. All processing runs on the device, so no internet connection is needed.

## Features

- **Live camera mode:** Uses the front camera with a green region-of-interest overlay to position your hand, then predicts the letter.
- **Image upload mode:** Pick a photo from the gallery to get the predicted letter, its confidence, and the top 5 predictions.
- **Prediction history:** Saves every result (label, confidence, timestamp, mode) to a Room database.
- **Learning progress:** Counts a sign as learned when confidence is 0.7 or higher.
- **Sign reference:** A learning screen with examples of each sign.

## Tech stack

| Layer | Technology |
|---|---|
| Language | Kotlin |
| Machine learning | TensorFlow Lite 2.14.0 (on-device) |
| Camera | CameraX (Camera2, Lifecycle, View) |
| Database | Room 2.6.0 |
| Async | Kotlin Coroutines 1.7.3 |
| UI | Material Design, ViewBinding, Lottie 6.1.0, Glide 4.16.0 |
| Architecture | Repository pattern (UI, data, repository layers) |

## Project structure

```
app/src/main/java/com/example/signlanguageapp/
  ml/                 SignLanguageClassifier: TFLite inference
  data/local/         Room database
  data/model/         Data models
  data/repository/    SignLanguageRepository
  ui/activity/        HomeActivity, MainActivity (camera), HistoryActivity, LearningActivity
  ui/view/            OverlayView: draws the camera region of interest
  ui/viewmodel/       MainViewModel
app/src/main/assets/  sign_language_model.tflite
```

## How it works

1. **Preprocess:** Resize the image to 224×224, normalize it, and convert it to a ByteBuffer.
2. **Inference:** Run the TFLite interpreter with the memory-mapped model.
3. **Post-process:** Pick the highest-confidence label and show the top 5 predictions.
4. **Store:** Save the result to Room.

## Getting started

1. Open the `SignLanguageApp` project in Android Studio.
2. Let Gradle sync.
3. Run the app on an Android device with a camera. Grant camera permission when asked.

## Author

Arnt Htoo Ko: Bachelor of Information Science (CS and IT double major), Massey University
