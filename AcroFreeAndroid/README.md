# DocCraft PDF Studio (Android — Fixed & GitHub Actions Ready)

A 100% free, standalone offline Android PDF Reader, Scanner & Editor app with automatic cloud APK builds via GitHub Actions.

## Fixes & Improvements Included
- **Fixed GitHub Actions CI/Release workflow**: Cleans up the `latest-apk` git tag (`--cleanup-tag`) before recreating releases so repeat runs never fail, and builds both `assembleRelease` and `assembleDebug` APKs.
- **Fixed Gemini API integration (`PdfEngine.kt`)**: Replaced invalid `gemini-3.8-flash` endpoint with `gemini-2.5-flash` and moved API key transmission to the `x-goog-api-key` HTTP header.
- **Improved PDF Annotation Engine (`PdfEngine.kt`)**: Fixed `AnnotationTool.CIRCLE` to render true cubic Bezier ellipses instead of rectangles when saving to PDF.

## Build Your APK on GitHub (No Android Studio Needed)
1. Create a new repository on GitHub (e.g. `doccraft-android`).
2. Unzip `DocCraft_Fixed_Android.zip` and upload all files inside `AcroFreeAndroid/` (including the hidden `.github/workflows/build-apk.yml` folder) to your repository's `main` branch.
3. Open the **Actions** tab -> click **Build DocCraft Android APK** -> download **DocCraft-Release-APK** from Artifacts or `DocCraft.apk` from Releases.
