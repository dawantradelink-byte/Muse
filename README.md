# Muse Studio

Personal Android multi-account workspace for muse.ai.

## Features

- Native Kotlin + Jetpack Compose interface.
- Add, rename and remove up to 20 account spaces.
- Select up to four profiles for a 2 × 2 Grid.
- Open one profile in a focused full-screen browser.
- Uses AndroidX WebKit Multi-Profile; session launch is blocked when the installed WebView does not support it.
- Manual sign-in only. Muse Studio never asks for or stores account passwords.
- WebView Safe Browsing enabled, HTTPS-only navigation, file/content access disabled and mixed content blocked.
- Per-profile WebView storage and cookie manager.
- Profile cleanup requested when an account space is removed. WebView may delete profile data asynchronously.

## Build and QA

GitHub Actions runs:
1. Android lint
2. JVM unit tests for account limits and Grid selection
3. Debug APK build

Download the latest APK from the **Muse Android QA** workflow run's Artifacts section.

## Important limits

- A successful build does not prove that Muse or Meta permits sign-in inside an embedded WebView.
- Multi-Profile support depends on the Android System WebView installed on the device.
- WebView profile deletion is asynchronous and is not a guaranteed forensic secure erase.
- This is an independent personal utility, not an official Meta product.
