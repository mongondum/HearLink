# Build / คู่มือสร้าง APK

## Requirements / ข้อกำหนด
- Android Studio Ladybug (2024.2.1) or newer compatible with AGP 8.7.
- JDK 17, Android SDK Platform 35, Build Tools 35.0.0, Android SDK Platform Tools.
- Gradle 8.9. AGP 8.7.3, Kotlin 2.0.21, Compose compiler plugin 2.0.21,
  Compose BOM 2024.12.01 are pinned versions, not a claim of latest releases.
- Internet required only for development dependency downloads, NOT app runtime.
- Use Android Studio SDK Manager to install SDK packages and accept license terms.

## Android Studio
1. Extract ZIP. Open the **android/** directory (not outer repository).
2. Install the SDK packages above using Tools > SDK Manager.
3. Set Gradle JDK to 17 in Settings > Build, Execution, Deployment > Build Tools > Gradle.
4. This archive has no Gradle wrapper binary. Install Gradle 8.9 from
   https://gradle.org/releases/ and verify its published SHA-256 checksum:
   https://gradle.org/release-checksums/ . Unzip and put its bin directory on PATH.
5. From the android directory run:
   ```sh
   gradle --version
   gradle wrapper --gradle-version 8.9 --distribution-type bin
   ```
   A genuine wrapper is now generated locally. On Windows run gradle.bat instead.
   Verify the wrapper JAR and add the distribution SHA-256 in
   gradle/wrapper/gradle-wrapper.properties before committing it.
6. Sync Project with Gradle Files. Android Studio can generate local.properties
   containing the SDK location; do not commit that file.
7. Build and check:
   ```sh
   ./gradlew testDebugUnitTest lintDebug assembleDebug
   ```
   Windows: `gradlew.bat testDebugUnitTest lintDebug assembleDebug`.
8. Debug APK: android/app/build/outputs/apk/debug/app-debug.apk.
   This is a local development APK, not production-signed or safety-validated.

## Command line alternative
With Gradle 8.9 on PATH and ANDROID_HOME configured for SDK location:
```sh
cd android
gradle --no-daemon testDebugUnitTest lintDebug assembleDebug
adb devices
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
Enable Developer Options and USB debugging on the test phone. Disconnect USB cable
after installation to use USB mic, or configure Android wireless debugging.
Do not disable security settings globally. Approve only the intended development computer.
The app can run without USB debugging afterward.

## วิธีใช้ Android Studio แบบย่อ
แตก ZIP → เปิดโฟลเดอร์ android → ติดตั้ง SDK 35 / JDK 17 → ติดตั้ง Gradle 8.9
→ สร้าง wrapper ตามคำสั่งข้างต้น → Sync → สั่ง testDebugUnitTest, lintDebug, assembleDebug
→ นำ debug APK ไปติดตั้งเครื่องทดสอบผ่าน adb หรือ Android Studio
โปรดรันการทดสอบทั้งหมดก่อนนำไปใช้งาน และอ่าน SAFETY.md กับ TEST.md

## GitHub (not published)
Create a new EMPTY repository named hearlink-mini on your GitHub account.
Choose public only when you are ready to publish; never include personal audio,
device identifiers from users, signing keys or local.properties.
From the extracted top-level directory:
```sh
git init -b main
git add .
git commit -m "Initial experimental HearLink Mini audio bridge"
git remote add origin https://github.com/YOUR_ACCOUNT/hearlink-mini.git
git push -u origin main
```
Replace YOUR_ACCOUNT with your actual GitHub username. Git may request authentication.
GitHub Actions is configured to run build, unit tests and lint and upload a debug artifact
on a successful job. CI has not run yet; no APK is provided in this ZIP.
Do not create a public release for general use before passing safety and bench reviews.

## References
- AGP releases: https://developer.android.com/build/releases/past-releases/agp-8-7-0-release-notes
- Compose compiler setup: https://developer.android.com/develop/ui/compose/setup-compose-dependencies-and-compiler
- Audio routing: https://developer.android.com/reference/android/media/AudioRouting
- AudioRecord: https://developer.android.com/reference/android/media/AudioRecord
- AudioTrack: https://developer.android.com/reference/android/media/AudioTrack
