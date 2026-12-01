# DocCraft (Android — GitHub Actions Ready)

A 100% free, standalone offline Android PDF Reader, Scanner & Editor app with automatic cloud APK builds via GitHub Actions.

## Build Your APK on GitHub (No Android Studio Needed)
1. Create a new repository on [GitHub](https://github.com/new) (e.g. `doccraft-android`).
2. Unzip `DocCraft_Android_GitHubReady.zip` and upload all files inside `DocCraft/` (including the hidden `.github/workflows/build-apk.yml` folder) to your repository's `main` branch.
3. Open the **Actions** tab in your GitHub repository -> click the **Build DocCraft Android APK** workflow run -> once it finishes (~2–3 minutes), download **DocCraft-Release-APK** from the **Artifacts** section (or download `DocCraft-v2.0-arm64.apk` directly from **Releases**).
4. Install `app-release.apk` on your Android device (built with R8 shrinking, resource shrinking, `arm64-v8a` ABI filtering, and 100% standalone offline ML Kit).
