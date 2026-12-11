# ScrollGuard for Android

Native Android app that monitors the real **YouTube** app in the background—even when ScrollGuard is closed—and enforces daily limits on Shorts (100/day) and long-form videos (10/day), with real Namaz notifications and ML Kit Jai Namaz camera verification (+25 Shorts per prayer).

## How to Build & Install on Your Android Phone

1. Install **Android Studio** (free, Windows/Mac/Linux) from `developer.android.com/studio`.
2. Unzip `ScrollGuard-Android.zip` and open the `ScrollGuard-Android` folder in Android Studio.
3. Let Gradle sync and download CameraX + ML Kit dependencies.
4. Connect your Android phone via USB (with **USB Debugging** enabled in Developer Options) and click **Run**, OR click **Build > Build Bundle(s) / APK(s) > Build APK(s)** and copy the generated `app-debug.apk` to your phone to install.

## First-Time Phone Setup (Required for Background Blocking)

Open **ScrollGuard** once and tap the three setup buttons:
1. **Enable Accessibility Service** -> Turn on **ScrollGuard** so it can detect when you open the real YouTube app, count Shorts/Videos, and kick you out when limits end.
2. **Allow Display Over Other Apps** -> Shows the live floating counter on top of YouTube.
3. **Disable Battery Optimization** -> Keeps ScrollGuard alive even if you swipe it away from recent apps.
