# ULTRON AI — Windows EXE + Android APK build package

This package prepares two builds from the supplied `ultron_ai_bundle.zip`.

## What is included
- `windows/`: supplied Python assistant plus a PyInstaller spec and Windows build workflow.
- `android/`: a separate native Android app with speech recognition, spoken replies, and Gemini API connectivity.
- `.github/workflows/`: GitHub Actions workflows to build both artifacts.

## Important limitations
- The supplied Python program is Windows-oriented (`notepad.exe`, `calc.exe`, Chrome launch, desktop screenshots and volume keys). The Windows EXE retains these features.
- Android is a separate implementation. Android does not run the Windows desktop controls or Ollama. Its AI replies use Gemini when an API key is entered.
- The source ZIP contains the literal placeholder `PASTE_YOUR_GEMINI_API_KEY_HERE`, not a working key. Enter your own key in the Android app. For the Windows EXE, set `GEMINI_API_KEY` as a Windows environment variable before launching ULTRON.
- GitHub Actions must run the workflows to produce actual `.exe` and `.apk` files. This source package itself is not a compiled installer.

## Build using GitHub
1. Upload the contents of this package (including hidden `.github` folder) to the repository root.
2. Open **Actions** and enable workflows if GitHub asks.
3. Run **Build ULTRON Windows EXE** and **Build ULTRON Android APK**, or push a commit to trigger both.
4. Open each completed workflow run and download its artifact:
   - `ULTRON-Windows-EXE`
   - `ULTRON-Android-APK`

## Windows local build
Use Windows 10/11 with Python 3.11. Run:
```bat
cd windows
python -m pip install --upgrade pip
pip install -r requirements-build.txt
pyinstaller --clean --noconfirm ultron.spec
```
Output: `windows/dist/ULTRON.exe`.

## Android local build
Install Android Studio and JDK 17, open the `android` folder, sync Gradle, then build the app debug APK.
Output: `android/app/build/outputs/apk/debug/app-debug.apk`.
