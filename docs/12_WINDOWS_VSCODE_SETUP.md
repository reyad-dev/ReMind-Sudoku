# Windows + VS Code implementation
VS Code is enough to edit and run commands, not a replacement for Android SDK. Install Git, a stable Android Studio (recommended to manage SDK/emulator) or official command-line SDK, and JDK compatible with selected AGP. Do not assume Java 17 always works with future AGP; verify release notes. Use a physical Android device with USB debugging or AVD with hardware virtualization. Avoid installing arbitrary VS Code extensions; Kotlin language support optional, agent of your choice. First Gradle dependency download requires internet; installed game does not.

## PowerShell preflight (run and inspect)
```powershell
Get-Command git, java, adb -ErrorAction SilentlyContinue
java -version
git --version
$env:JAVA_HOME
$env:ANDROID_HOME
$env:ANDROID_SDK_ROOT
Test-Path "$env:LOCALAPPDATA\Android\Sdk"
adb devices -l
```
If SDK installed in default path, set user environment `ANDROID_HOME` to actual SDK directory; add platform-tools and emulator to PATH; use SDK Manager to install chosen compile SDK/platform tools, build tools as required, emulator image. Set `JAVA_HOME` to compatible JDK; reopen VS Code. Android Studio can create a minimal Empty Activity Compose project in a temporary directory; agent may use its verified generated wrapper/config, not fabricate binary wrapper. Alternatively generate via installed Gradle and official pinned distribution. Keep documentation root intact. `local.properties` machine path ignored by git. Accept SDK licenses through official SDK Manager yourself if required. Do not run unknown scripts or disable security protections.

## Once real Gradle project exists
```powershell
.\gradlew.bat --version
.\gradlew.bat projects
.\gradlew.bat testDebugUnitTest test lintDebug assembleDebug
adb devices -l
.\gradlew.bat installDebug
# alternative, if exactly one authorized device:
adb install -r .\app\build\outputs\apk\debug\app-debug.apk
.\gradlew.bat connectedDebugAndroidTest
# Release only after signing is configured and owner approval:
.\gradlew.bat bundleRelease
```
Task names depend on actual modules/variants; inspect `tasks --all` and run actual pure JVM `test` tasks too. Expected default debug path `app/build/outputs/apk/debug/app-debug.apk`, AAB `app/build/outputs/bundle/release/app-release.aab`; verify existence before claiming. Use `adb logcat` filtered to app for errors, do not post device IDs or user data. Process restore test: `adb shell am force-stop com.reyad.remind` (replace actual package), relaunch from device. Test airplane mode manually. Never use `pm clear` except disposable test app with explicit reset intent.

## Troubleshooting
`java not recognized`: fix PATH/JAVA_HOME. `SDK location not found`: set actual SDK path via local.properties/ANDROID_HOME. `unauthorized`: unlock phone and approve USB debugging; don't bypass. Gradle version mismatch: inspect official matrix, pin compatible versions. Emulator slow: check hardware virtualization/Hyper-V docs or use physical device. No APK if build fails: report full relevant error, do not generate empty APK. Use Git branches per milestone; no force push.
