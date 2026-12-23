# KEY2 Launcher · KEY2 Toolkit

[한국어](README.md)

Two apps that make the most of the **physical keyboard** and the **keyboard touch pad** of the
BlackBerry KEY2 on LineageOS 22 (Android 15). Both apps follow the phone's language: Korean on a
phone set to Korean, English otherwise.

- **KEY2 Launcher**: a keyboard-first home screen with realistic animated weather behind it.
- **KEY2 Toolkit**: Korean/English switching, Speed key shortcuts, a command palette, keys per
  app and a PC key layer, the touch pad as a mouse, a privacy shade, and more.

> A personal project, not affiliated with BlackBerry Limited or TCL. "BlackBerry" and "KEY2" are
> trademarks of their owners. Still in development: features and screens change often.

Screenshots of a real KEY2 are in the [Korean README](README.md).

## Install

1. Download both APKs (`KEY2-Launcher-…apk`, `KEY2-Toolkit-…apk`) from
   [Releases](https://github.com/Moooooomin/key2-toolkit/releases/latest). They are signed with
   the same key and share information.
2. **Play Protect** may block installing the toolkit (an app from outside a store that uses
   accessibility and notification access). Install it from a PC instead:
   ```
   adb install KEY2-Toolkit.apk
   ```
3. On Android 13+, accessibility for apps from outside a store is blocked as a "restricted
   setting": **App info → ⋮ (top right) → Allow restricted settings**, then turn it on in
   Accessibility (the toolkit's tutorial shows how).
4. Set the launcher as the default home app (app shortcuts only show for the default home app).

**Shizuku (optional)**: used for the virtual mouse, sending keys (PC key layer, macros, clipboard history, sticky Shift/Alt,
remapped keys) and granting the Korean/English key's permission. Start Shizuku with wireless
debugging or adb from a PC and allow the toolkit when asked. It has to be started again after a
reboot. Without Shizuku, the Korean/English key can be enabled once from a PC:
```
adb shell pm grant io.github.moooooomin.key2toolkit android.permission.WRITE_SECURE_SETTINGS
```

## KEY2 Launcher

**A home screen you drive with the keyboard**
- Type on the home screen to find apps right away (Korean initials work too); Enter opens the
  first result. The search also answers sums and finds settings pages, the web and (if turned on) contacts.
- Letter shortcuts: a short or long press of a letter key opens its app (26 letters × 2), with
  suggestions from the apps you use most.
- Arrow keys (from the toolkit's PC key layer, e.g. Sym + W A S D) move a ring over the icons;
  Enter opens.
- With the toolkit's touch pad in default mode, swiping the keyboard opens the app drawer (up),
  notifications (down) and moves between pages and the Google feed (sideways).

**Home screen**
- Pages, widgets (resizable, widget stacks), folders, dock, icon packs, icon shapes.
- Long-press an app for its app shortcuts; other apps' "add to home screen" requests work.
- Long-press an empty spot for edit mode (pages, default page, wallpaper, theme, widgets).
- Gestures (double tap, swipe up, swipe down): screen off, notifications, recent apps, screenshot …
- Swipe right on the first page for the Google feed (Discover) when the Google app allows it.
- Clock block with the next alarm and event, and a notice when a newer release is out; tap it for the hourly and
  weekly forecast.
- Productivity tab (right edge): month calendar, events, to-dos, favorite contacts and the
  keyboard Hub of notifications (needs the toolkit's "keyboard Hub" switch).
- Widgets for any home screen: KEY2 weather, KEY2 to-dos (tap to tick off) and the toolkit's KEY2 Hub.
- Charging clock: a big clock and the battery on a dark screen while charging (chosen as Android's screen saver).
- Backup and restore (of widgets, only their places and sizes), hidden and protected apps, Material 3 themes.

**Realistic weather**
- One AGSL shader draws the sky and the weather: clouds, sun, moon and stars, sunset glow and the
  blue hour; rain with drops on the glass and a wiper; snow with a breath drawing on the glass;
  fog, lightning, a hazy sky when the air is bad; a rainbow after rain and petals in spring.
- Display modes: the sky for a moment when you come home, effects only over your wallpaper, or the
  full sky (some can be combined). "Weather view" shows it full screen, and as a live
  wallpaper it moves on the lock screen too.
- Tuned for the KEY2's Adreno 512: the slowly changing sky is redrawn a few times a second, only
  rain, drops, snow and the wiper every frame.
- Weather data from [Open-Meteo](https://open-meteo.com/) (CC BY 4.0), no API key.

## KEY2 Toolkit

On first launch a tutorial shows each feature with an animated picture and how to turn it on. Each feature's screen starts with its own animation too, and while it is off, a drawing walks through Settings → Accessibility to turn it on.
Each feature has its own accessibility service, so turn on only the ones you want.

| Feature | What it does |
|---|---|
| KR/EN indicator | Shows KR · EN in the status bar while the keyboard is open |
| Korean/English key | Switches the keyboard language with Shift + Space or a key you pick, with vibration and sound feedback |
| Speed key shortcuts | Hold Speed and press a letter to open that letter's app from anywhere (letters shared with the launcher) |
| Command palette | Speed + Space: apps · contacts · settings · math · web search |
| Keys per app | While not typing: Space one screen down, Shift + Space up, T top, B bottom. On/off and keys per app |
| PC key layer | Hold Sym and press a key: Q Esc, E Tab, W A S D arrows, R/F Page Up/Down, T/G Home/End, X Delete, V clipboard history. Per app, keys can be changed (Shizuku) |
| Key macros | One key does several steps in order: type text, open an app, PC keys, Ctrl + a letter, Back/Home, wait. Any key stops it |
| Clipboard history | Off by default. Sym + V picks one of the last 30 copied texts and pastes it. Kept in memory only, without what apps mark as sensitive (Shizuku) |
| Notification glance | Off by default. When a notification comes while the screen is off, a dim clock and the app's icon show for a few seconds, never the contents |
| Key helpers | Sticky Shift/Alt (tap once for the next key, twice to lock), remap a rarely used key (Shizuku) |
| Peek | Hold Speed alone while not typing to see the newest notifications (on the lock screen, only app names and counts) |
| Keyboard Hub | Optional: notifications as an inbox in the launcher's productivity tab, driven by keys (J/K, Enter, R reply, D dismiss) |
| Privacy shade | Darkens the screen except one band you can move; Speed + Sym (changeable), quick settings tile and app shortcut. Optionally one finger on the touch pad moves the band and two fingers scroll. It can turn on by itself in the apps you choose |
| Text expansion | Type a set word like `:smile` and a space to get the text you chose; `{날짜}` date, `{시간}` time, `{클립보드}` clipboard and `{커서}` caret place work inside it |
| Touch pad | Press Speed twice and the keyboard becomes a mouse (see below) |
| Launcher notification dots | Dots with counts on KEY2 Launcher icons |

**Touch pad**
- Default mode: swiping the keyboard scrolls as the phone normally does.
- Cursor mode: slide one finger to move the pointer, tap to click, rest and lift for a long press,
  slide two fingers to scroll.
- While typing: hold Speed and slide to move the text cursor; hold Shift and slide to select.
- With Shizuku a virtual USB mouse (uhid) gives the phone's own pointer, instant clicks and smooth
  two-finger scrolling; without it an on-screen arrow is used and two-finger scrolling is off.

## Permissions and why

| App | Permission | Why |
|---|---|---|
| Launcher | Internet | Weather and air quality from Open-Meteo (location rounded to about 1 km); once a day the public GitHub release list for the update notice |
| Launcher | Approximate location | Only with "Use current location" |
| Launcher | Calendar · contacts (read) | Productivity tab and the next event under the clock, contacts in the drawer search (if turned on); asked the first time, shown on screen only |
| Launcher | Expand status bar | Swipe down for notifications · quick settings |
| Launcher | Biometrics | Opening protected apps |
| Toolkit | Accessibility services (per feature) | Keys it handles, whether a keyboard is open, which app is in front and what to scroll when you press such a key, which app comes to the front if you chose apps for the privacy shade, text expansion and macros, touch pad input and taps |
| Toolkit | Notifications · notification access | KR/EN status bar icon, launcher dots (counts only); notification text only when the keyboard Hub is on, kept in memory |
| Toolkit | Wake lock | Notification glance (when on): a moment awake to look at the proximity sensor before the screen turns on |
| Toolkit | Contacts (read) | Contacts in the command palette (when chosen) |
| Toolkit | Write secure settings | Korean/English key (switching the keyboard language); only when you grant it yourself |
| Toolkit | Vibrate | Korean/English feedback (optional) |

The toolkit has no internet permission. Neither app has analytics or ads, and neither saves or
sends what you type or what is on screen. Crash logs stay in each app's own files until you copy
them yourself ("Copy problem report").

## Build

- JDK 17 and the Android SDK (compileSdk 35).
- Debug APKs: `./gradlew assembleDebug`
- Unit tests (Robolectric screen renders are saved as PNGs in `*/build/shots`):
  `./gradlew testDebugUnitTest`
- Release signing reads `KEY2_RELEASE_KEYSTORE`, `KEY2_RELEASE_STORE_PASSWORD`,
  `KEY2_RELEASE_KEY_ALIAS`, `KEY2_RELEASE_KEY_PASSWORD` (`signing.gradle`). Key files are never
  committed. On Windows, `tools/build-release.ps1` asks for the password, builds both apps and checks the
  signature matches the earlier releases.
- Translations: texts in code are Korean and go through `Tr.t(...)` (common module); the English
  lines are in `common/src/main/assets/i18n/en.tsv` (Korean TAB English).

| Module | Contents |
|---|---|
| `common` | Shared code: initial-consonant search, letter shortcuts, calculator, Material 3 settings screens, translations |
| `launcher` | KEY2 Launcher (a separate app so the home screen never waits on the toolkit) |
| `toolkit` | KEY2 Toolkit (accessibility features, the Shizuku-side mouse and key service) |

## License

[GPL-3.0](LICENSE). Uses AndroidX · Material Components (Apache-2.0), the Shizuku API
(Apache-2.0) and Open-Meteo weather data (CC BY 4.0).
