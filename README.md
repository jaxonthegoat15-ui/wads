# Peanut Explorer — project skeleton

(Formerly "Version Snatcher.") An Android app for Quest 3 / 3S VR modding, with four tabs:

1. **Explorer** — open a Unity serialized file (level0, globalgamemanagers,
   sharedassets*.assets) and inspect it, UABEA-style.
2. **Game Extracter** — scan installed apps and pull a picked game's base + split APK(s)
   out to accessible storage.
3. **Apktool-Kit** — a 1:1-with-apktool pipeline: decompile -> edit -> compile -> zipalign
   -> sign -> verify.
4. **Version Snatcher** — the original, narrow idea: pick a scanned game, see what Unity
   editor version built it. Deliberately does **not** pull or match any .so/.dll
   "compatibility" files anymore - that's a dropped feature, not a stub. For raw file
   pulls, use Game Extracter; for browsing a file's contents, use Explorer.

All four run through **Shizuku** where elevated access is actually needed (signing,
installing, reading another app's private data), so no root is required on-device.

## Building it

This repo includes a GitHub Actions workflow (`.github/workflows/android-build.yml`) that
builds the debug APK on every push to `main` and on pull requests, and can also be run
manually from the Actions tab (`workflow_dispatch`). Once the run finishes, grab the APK
from the run's **Artifacts** section (`PeanutExplorer-debug-apk`).

There's no committed `gradlew` wrapper — this project was scaffolded somewhere without
network access to Gradle's/Google's distribution servers, so a wrapper jar couldn't be
fetched there. The workflow installs a real Gradle directly on the runner instead
(`gradle/actions/setup-gradle`), so CI builds work with no wrapper needed. To build
locally:
- **Android Studio**: open this folder — it'll offer to generate the wrapper for you the
  first time, if your machine has normal internet access.
- **Command line**: install Gradle 8.7+ yourself, then run `gradle assembleDebug` from the
  project root (or `gradle wrapper --gradle-version 8.7` once, to generate `./gradlew` for
  next time).

This is a *scaffold*: project structure, build config, navigation, and the data/API
shapes are all in place and will compile conceptually, but the two hardest pieces
(full Unity TypeTree asset parsing, and the apktool-kit backend) are stubbed with
clear TODOs rather than faked. Below is what's real right now vs. what's next.

## What actually works in this skeleton

- **Game Extracter** - `InstalledGameScanner` walks every installed non-system app via
  `PackageManager`, flags Unity/il2cpp games, and `ApkExtractor` copies the tapped game's
  base + split APK(s) to `Android/data/com.peanut.explorer/files/PeanutExplorer/extracted/`.
  No Shizuku needed - APK source files are world-readable by design.
- **Version Snatcher** - extracts `globalgamemanagers` (or `level0`) straight out of the
  APK zip into cache, then runs it through the real Unity header parser to report just the
  editor version string. Nothing else.
- **Unity file header parser** - `UnityAssetReader.readHeader()` correctly parses the real
  Unity serialized-file header (format versions 7 through 22+, i.e. Unity 5.x through
  2023.x): editor version, target platform code, endianness, 32-bit vs. 64-bit size fields.
- **Shizuku plumbing** - permission request/check lifecycle, binder listeners, and a shell
  command bridge, wired against the real `dev.rikka.shizuku:api` library.
- **UI shell** - four tabs, a Shizuku status banner, dark/black Material3 theme.

## What's stubbed, and the recommended order to fill it in

1. **Zipalign reimplementation** (`ApktoolKit.zipAlign`) - easiest real win. A
   well-documented 4-byte local-file-header alignment pass; doable in pure Kotlin.
2. **APK signing** (`ApktoolKit.sign` / `verify`) - v1 (JAR) signing via
   `java.security.KeyStore` + `java.util.jar`. v2/v3 needs a from-scratch implementation
   of Google's documented APK Signing Block format.
3. **Unity object-table / TypeTree reader** (`UnityAssetReader.readObjectTable`) - the
   actual "browse and export individual assets like UABEA" feature for the Explorer tab.
   Needs the embedded TypeTree node table, a generic field reader keyed off it, and a
   ClassID -> name table. The single biggest remaining chunk.
4. **Decompile/compile** (`ApktoolKit.decompile` / `compile`) - recommended path is
   **not** bundling a JVM to run apktool.jar as-is. Instead: smali+baksmali (pure JVM
   bytecode, runs fine on Android's ART) for dex <-> smali, a Kotlin ARSC/AXML reader for
   resources/manifest, and `aapt2` (native ELF, no JVM needed) for final repackaging only.
5. A shared ViewModel between Game Extracter -> Explorer / Apktool-Kit so an extracted
   file can be opened in the other tabs without a manual re-pick.

## Why Shizuku and not root

Quest headsets are effectively unrootable for most users, and Shizuku (via wireless ADB
pairing, no PC needed after first pairing) gives shell-UID-level access - enough for
signing, installing, and reading other apps' public files - without root.

## Not a 1:1 UABEA port

UABEA/AssetsTools.NET represent years of reverse-engineered Unity format coverage across
every Unity version's quirks. This skeleton gets the header and file-discovery layer
right as a foundation; full feature parity is a large ongoing effort, not a single build.
