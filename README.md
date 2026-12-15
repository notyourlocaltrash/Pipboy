# Pip-Boy Launcher

A Fallout-style Pip-Boy home screen / launcher for Android.

Features:
- Classic green CRT Pip-Boy look with scanlines
- Battery %, signal, and clock in the status bar
- Tabs: STAT, INV, DATA, MAP, RADIO
- Quick buttons for Messages, Phone, Gallery, Play Store, Chrome
- Built-in simple file browser
- Can be set as your default home launcher
- Optional click and radio-static sound effects

## How to get an installable APK (no Android Studio required)

### Option 1 – Easiest: Use GitHub + Actions (recommended)

1. Create a free GitHub account if you don’t have one.
2. Create a new repository.
3. Upload this entire folder (or drag-and-drop the zip).
4. GitHub will automatically offer to build it, or you can add a simple workflow.
5. Once built, download the APK from the Actions tab / Releases.

(I can give you a ready-to-paste GitHub Actions workflow file if you want.)

### Option 2 – Online APK builders

Search for “online android apk builder from source” or use services that accept a GitHub repo.  
Upload the project and let them compile it. (Be careful with unknown sites – prefer well-known ones.)

### Option 3 – Use another Android phone with Termux (advanced)

If you have another Android device you can install Termux + the Android SDK command-line tools and build there. This is more work.

### Option 4 – Ask a friend / use a free cloud Android Studio

- GitHub Codespaces
- Gitpod
- Android Studio in the cloud (some free tiers exist)

Just open this project folder and click Run / Build APK.

## After you have the APK

1. Transfer the APK to your phone.
2. Enable “Install from unknown sources” / “Install unknown apps” for your file manager or browser.
3. Open the APK and install.
4. (Optional) Press the Home button → choose “Pip-Boy Launcher” as your default home app.

## Optional sound effects

Place two short sound files in:
`app/src/main/res/raw/`

- `click.ogg` (or .wav) – button click
- `static_noise.ogg` – short radio static

The app works fine without them.

## Permissions

The app asks for storage and phone-state permissions so the file browser and signal strength work. You can deny them; the rest of the app still functions.

---

This is a complete, ready-to-build Android project.
