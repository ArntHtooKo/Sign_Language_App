An Android app that recognizes English alphabet hand signs (A–Z) in real time using a TensorFlow Lite deep learning model — fully on-device, no internet needed.

What It Does
📷 Live Camera Mode — Uses front camera with a green ROI overlay to position your hand, then predicts the letter instantly

🖼️ Upload Image Mode — Pick an image from gallery and get the predicted letter + confidence + top 5 predictions

📝 Prediction History — Every result saved to a Room database (label, confidence, timestamp, mode)

📊 Learning Progress — Tracks user stats when confidence ≥ 0.7


Tech Stack
Layer	Technology
Language	Kotlin
ML	TensorFlow Lite 2.14.0 (on-device)
Camera	CameraX (Camera2, Lifecycle, View)
Database	Room 2.6.0
Async	Kotlin Coroutines 1.7.3
UI	Material Design, ViewBinding, Lottie 6.1.0, Glide 4.16.0
Architecture	Repository pattern (UI / Data / Repository layers)

======APP Structure========
HomeActivity     → Main menu + navigation
MainActivity     → Camera, inference, logic
OverlayView      → Custom ROI drawing
HistoryActivity  → Past predictions
LearningActivity → Sign references
SignLanguageRepository → Data layer


How It Works
Preprocess — Resize to 224×224, normalize, convert to ByteBuffer

Inference — Run through TFLite Interpreter (memory-mapped model)

Post-process — Pick highest confidence, show top 5 predictions

Store — Save result to Room database

All processing happens on-device — works offline.

Author
Arnt Htoo Ko
Bachelor of Information Science — Double Major in IT & Computer Science
