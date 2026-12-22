# Spotify Auto Lyrics

**English** · [Español](README.es.md)

An Android app that opens Spotify's full-screen lyrics by itself every time the song changes. Leave Spotify on Now Playing and the lyrics follow the music.

<a href="media/demo.mp4"><img src="media/demo-poster.jpg" width="240" alt="Demo: the song changes and the lyrics open by themselves"></a>

[Watch the demo (17 s)](media/demo.mp4): the song changes, Auto Lyrics scrolls Now Playing to the lyrics card and opens the full-screen lyrics.

## How it works

1. Spotify announces each new song to other apps on the phone ("Device broadcast status").
2. Auto Lyrics waits a moment, finds the lyrics button on Spotify's Now Playing screen and taps it, through an Android accessibility service. If the song has no lyrics, it scrolls Now Playing back up so the song title and artist show.
3. When the same song starts again (Previous, a seek to the start, or repeat) while the full-screen lyrics are open, Auto Lyrics closes and reopens them, so they follow the song from the start.

It reads the lyrics button's label from Spotify's own texts, so it works in any language Spotify supports. It acts only on songs; ads and podcast episodes are ignored. Spotify updates can change their screens and stop the app from working until it gets an update.

Auto Lyrics has no internet permission. Nothing leaves the phone.

## What you need

- An Android phone with Android 11 or newer.
- Spotify, with **Settings → Playback → Device broadcast status** turned on.

## Install

Pick one way. Obtainium is the easiest way to get updates. Some steps look unusual for an app; [Why these steps](#why-these-steps) explains each one.

### Option A: Obtainium (with updates)

[Obtainium](https://github.com/ImranR98/Obtainium) installs apps straight from their GitHub page and tells you when a new version is out.

1. Install Obtainium from its [releases page](https://github.com/ImranR98/Obtainium/releases/latest) (pick the file that ends in `.apk`).
2. Open Obtainium, tap **Add app**, paste `https://github.com/chaufon/spotify-auto-lyrics` and tap **Add**.
3. Tap **Install**. The first time, Android asks to let Obtainium install apps: turn on **Allow from this source**, go back and tap **Install** again.
4. If Play Protect shows "App scan recommended", tap **Scan app**, or tap **More details → Install without scanning** and confirm with your fingerprint or PIN. If the scan or the install fails, go back and tap **Install** again.
5. Continue with [Set up](#set-up).

### Option B: download the APK

1. On the phone, download [auto-lyrics.apk](https://github.com/chaufon/spotify-auto-lyrics/releases/latest/download/auto-lyrics.apk).
2. Open it from the Files app or the download notification and tap **Install**. If Android asks, allow that app to install unknown apps, then go back and tap **Install**.
3. Continue with [Set up](#set-up).

For a new version, repeat both steps. Your settings stay.

### If Google Play Protect blocks the install

Play Protect can stop the install with "App blocked to protect your device", because the app uses an accessibility service. Turn its scan off just for the install:

1. Open the Play Store, tap your profile picture → **Play Protect** → the gear icon.
2. Turn off **Scan apps with Play Protect**.
3. Install Auto Lyrics again.
4. Turn **Scan apps with Play Protect** back on.

## Set up

1. Open **Settings → Accessibility → Auto Lyrics** and turn it on. On Android 13 and newer, Android shows "Restricted setting" the first time.
2. If it does: open **Settings → Apps → Auto Lyrics**, tap the three-dot menu, then **Allow restricted settings**, and confirm with your fingerprint or PIN. Then repeat step 1.
3. In Spotify, turn on **Settings → Playback → Device broadcast status**.
4. Play a song, open Now Playing and skip to the next song. The lyrics open after about 2 seconds.

The Auto Lyrics screen shows **Ready** when everything is set. If something is missing, it shows **Setup needed** with buttons that take you to the right settings page.

## Why these steps

Auto Lyrics is shared straight from GitHub, not through the Play Store. Android is careful with apps from outside the store, and even more with apps that use an accessibility service, so a few extra prompts show up.

**Allow this app to install unknown apps.** Android installs apps only from the Play Store until you allow another app to do it. The permission is per app: Chrome or Files for the APK, Obtainium for Option A. You can turn it off again in **Settings → Apps → Special app access → Install unknown apps**.

**Play Protect: "App scan recommended".** Play Protect has never seen an app that doesn't come from the Play Store. **Scan app** sends the APK to Google to check it; **Install without scanning** keeps it on the phone. Either way works. The prompt shows up again for each update; answer it within a few minutes, or the install times out and you tap **Update** again. The fingerprint or PIN proves that you, and not another app, made the choice.

**Play Protect: "App blocked to protect your device".** Scam apps use accessibility services to read the screen and tap for you, so Play Protect can refuse any such app from outside the store. Turning the scan off lets the install through; turn it back on right after.

**Restricted setting.** On Android 13 and newer, Android greys out the accessibility switch for apps installed from outside an app store, so a scam app can't talk you into turning it on with one tap. **Allow restricted settings** tells Android you chose this app yourself. It is needed once.

**The accessibility service.** It is the only way an Android app can tap a button inside another app. Auto Lyrics uses it to tap Spotify's lyrics button, and it listens to Spotify only: other apps' screens never reach it.

**Device broadcast status.** Spotify tells other apps about song changes only when this is on, and it is off by default. Without it, Auto Lyrics doesn't know when the song changes.

**Updates.** Every release is signed with the same key, so a new version installs over the old one and your settings stay. Android refuses an update signed with a different key.

## Use

The switch at the top turns Auto Lyrics on or off. Below it, the screen shows when the last song info arrived from Spotify.

Options, under **When to open**:

- **Wait before opening**: 1 to 5 seconds, default 2. How long the app waits before it looks for the lyrics button, and again before it taps it. Raise it if lyrics sometimes don't open on a slow phone.
- **When Now Playing opens**: also open lyrics when you open Now Playing, once per song. If you close the lyrics yourself, they stay closed for that song.
- **Only with Bluetooth audio**: act only while headphones, a speaker or a car is connected over Bluetooth.

**Recent activity** lists the last 50 songs with what happened: lyrics opened, no lyrics for that song, Now Playing was not open, skipped because no Bluetooth audio was connected, or error. **Clear** empties the list; **Undo** brings it back. The list stays on the phone.

## Banking apps

Some banking apps refuse to open while an accessibility service from outside the Play Store is on. Turn Auto Lyrics off in **Settings → Accessibility** before you open the bank app, and turn it back on afterwards. The app can stay installed.

Shortcut: in **Settings → Accessibility → Auto Lyrics**, turn on the shortcut. Then holding both volume keys for a few seconds turns Auto Lyrics on or off.

## Build from source

You need JDK 17 or newer and the Android SDK. Set `ANDROID_HOME`, or put `sdk.dir=/path/to/Android/Sdk` in `android/local.properties`.

```
cd android && ./gradlew apk
```

The APK is at `android/build/auto-lyrics.apk`. It is signed with the release key named in the Gradle properties `autolyrics.keystore`, `autolyrics.keystorePassword` and `autolyrics.keyAlias`; without them, it is signed with the debug key. Install it on a phone connected over adb with `adb install android/build/auto-lyrics.apk` (Play Protect does not block adb installs).

Unit tests: `cd android && ./gradlew testDebugUnitTest`.

## Release a new version

Push a version tag:

```
git tag v1.1.0
git push origin v1.1.0
```

The Release workflow in GitHub Actions runs the tests, builds the APK signed with the release key, and publishes it as a GitHub Release with notes made from the commits. Obtainium and the download link above pick it up from there.

The tag sets the version: `v1.1.0` becomes version name `1.1.0` and version code `10100` (major × 10000 + minor × 100 + patch). Each new tag must be higher than the last one, or Android refuses the update.

The workflow reads the release key from two repository secrets: `KEYSTORE_BASE64` (the key file in base64) and `KEYSTORE_PASSWORD`. Running the workflow by hand from the Actions tab builds a test APK (version 0.0.1) without publishing it; it is kept for a few days as a download on the run page.

## License

[MIT](LICENSE). Auto Lyrics is not affiliated with or endorsed by Spotify.
