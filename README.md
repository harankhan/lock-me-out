# Lock Me Out — Focus Lock

A calm, escape-resistant focus-lock app. Web-first **React + Vite + TypeScript** build,
wrapped with **Capacitor** so the same code ships as an Android APK.

Palette: near-black `#06080A` base, slate accent `#57646C`.

## Features
- **Home** dashboard — quick "Lock me in", streak / blocked / breaks stats, shortcuts.
- **Lock** setup — duration presets + custom, Strict / Block-list modes, distraction list, Pomodoro breaks, PIN gating.
- **Timer** — clean Pomodoro-style countdown.
- **Stats** — day streak, sessions, total focus, history (saved in `localStorage`).
- **Locked screen** — full-screen takeover (pure black in Strict mode), countdown ring, rotating quotes, breaks, emergency exit, tab-close warning + back-button trap + fullscreen.

## Run locally (web)
```bash
npm install
npm run dev        # http://localhost:5173
npm run build      # production build -> dist/
```

## Get the Android APK (GitHub Actions — recommended)
Pushing this repo to GitHub triggers the **Build APK** workflow, which compiles a
debug APK on GitHub's runner and uploads it as an artifact:
1. Download `lockmeout-apk` from the repo's **Actions → latest run → Artifacts**.
2. Transfer `app-debug.apk` to your phone.
3. Open it and install (enable *Install unknown apps* for your file manager).
4. That's it — the app runs standalone.

## Build the APK locally (alternative)
Requires Android Studio / Android SDK (API 34) + JDK 17+:
```bash
npm run build
npx cap sync android
cd android && ./gradlew assembleDebug
# APK: android/app/build/outputs/apk/debug/app-debug.apk
```

## Structure
```
src/
  App.tsx              # shell: top nav + drawer menu + lock flow
  components/          # Ring, Icons, Menu (TopBar + Drawer)
  screens/             # Home, Lock, Timer, Stats, Settings, LockScreen
  lib.ts               # storage, streaks, quotes, formatting
  index.css            # dark slate theme
android/               # Capacitor-native Android project (built by CI)
```

Tech: React 18 + Vite + TypeScript + Capacitor 6. No backend required.
