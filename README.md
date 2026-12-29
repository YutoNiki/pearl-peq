<p align="center">
  <img src="docs/icon.svg" width="128" height="128" alt="PearlPEQ icon" />
</p>

<p align="center">
  <a href="https://github.com/YutoNiki/pearl-peq/stargazers"><img src="https://img.shields.io/github/stars/YutoNiki/pearl-peq?style=social" alt="Stars" /></a>
  <a href="https://github.com/YutoNiki/pearl-peq/network/members"><img src="https://img.shields.io/github/forks/YutoNiki/pearl-peq?style=social" alt="Forks" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-4c1" alt="MIT License" /></a>
  <a href="https://github.com/YutoNiki/pearl-peq/releases/latest"><img src="https://img.shields.io/badge/platform-Android%2010%2B-007ec6" alt="Android 10+" /></a>
</p>

# PearlPEQ

<p align="center">
  <a href="https://github.com/YutoNiki/pearl-peq/releases/latest"><img src="https://img.shields.io/github/v/release/YutoNiki/pearl-peq?label=release" alt="Release" /></a>
  <a href="https://github.com/YutoNiki/pearl-peq/commits/main"><img src="https://img.shields.io/github/commits-since/YutoNiki/pearl-peq/latest" alt="Commits since latest release" /></a>
  <a href="https://github.com/YutoNiki/pearl-peq/graphs/contributors"><img src="https://img.shields.io/github/contributors/YutoNiki/pearl-peq" alt="Contributors" /></a>
  <a href="https://github.com/YutoNiki/pearl-peq/releases"><img src="https://img.shields.io/github/downloads/YutoNiki/pearl-peq/total" alt="Downloads" /></a>
</p>

**PearlPEQ** is an **unofficial**, open-source Android controller app for the **TRN Black Pearl** USB DAC (Walkplay `TE-C`, VID `0x3302` / PID `0x43E8`). Built from scratch with Kotlin and Jetpack Compose, it communicates directly with the device via Android's USB Host API using HID reports (Report ID `0x4B`).

<h3 align="center">
  <a href="https://eucaly-labs.net/pearl-peq/">👉 Try the App UI Demo right now, no install needed 👈</a>
</h3>

## Screenshots

<table>
  <tr>
    <td align="center" width="50%">
      <strong>Top</strong><br />
      <img src="docs/screenshots/01_top.jpg" width="260" alt="Top" />
    </td>
    <td align="center" width="50%">
      <strong>10-Band PEQ</strong><br />
      <img src="docs/screenshots/02_eq.jpg" width="260" alt="10-Band PEQ" />
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <strong>Presets</strong><br />
      <img src="docs/screenshots/03_presets.jpg" width="260" alt="Presets" />
    </td>
    <td align="center" width="50%">
      <strong>DAC</strong><br />
      <img src="docs/screenshots/04_dac.jpg" width="260" alt="DAC" />
    </td>
  </tr>
</table>

## Download & Install

Download the latest APK from the [Releases](https://github.com/YutoNiki/pearl-peq/releases/latest) page.

1. Download the latest `PearlPEQ-v*.apk` on your Android device (Android 10+).
2. Enable **Install unknown apps** when prompted and install the APK.
3. Connect your TRN Black Pearl via USB-C and grant USB access permission.

## Features

- **Now Playing (Top)**
  - Displays current track title, artist, and album artwork (via Notification Access)
  - Playback seek bar with elapsed/total duration and transport controls
  - Live signal-path and EQ / DAC configuration summary
- **10-Band Parametric EQ**
  - Real-time 20 Hz – 20 kHz frequency response analyzer
  - 10 console-style vertical faders with double-tap `0.0 dB` reset and accidental-touch lock
  - Per-band detail sheet supporting `PK`, `LS`, `HS`, `LP`, and `HP` filters (Frequency, Q, Gain)
  - One-tap **EQ ON / BYPASS** A/B comparison and quick preset dropdown
- **DAC Settings**
  - 5 digital filters (`FAST-LL`, `FAST-PC`, `SLOW-LL`, `SLOW-PC`, `NON-OS`) with impulse-response visualization
  - Amp architecture (`Class-H` / `Class-AB`), output gain (`Low` / `High`), and L/R channel balance (`-15` to `+15 dB`)
- **Preset Management**
  - 5 built-in presets plus custom user preset creation, renaming, and deletion
- **Hardware M-Button & Background Control**
  - Customizable actions for **Single Press**, **Double Press**, **Triple Press**, and **Long Press** (Play/Pause, Next/Previous Track, Toggle EQ ON/BYPASS, Next Preset, Volume Up/Down, or None)
  - Optional lightweight background service (`connectedDevice` foreground service) so the M button works even with the screen off or in other apps, automatically stopping on USB disconnect
  - Toggleable **Auto-launch on USB connect** while preserving Android's persistent USB permission
- **Settings & Personalization**
  - Dark / Light / System theme
  - Bronze, Monochrome, and Dynamic Color (Material You) accent palettes
  - English and Japanese language switching

## Disclaimer

- This is an **unofficial**, independent open-source project. It is **not affiliated with, endorsed by, or sponsored by TRN or Walkplay**. All product names and trademarks belong to their respective owners.
- This software is provided **"AS IS"** without warranty of any kind. Use at your own risk; the author is not responsible for any device malfunction, data loss, or hearing damage.

## Project Structure

- `android/` — Android application source code (Kotlin + Jetpack Compose)
- `docs/` — Interactive Web UI Demo (`index.html`), app icon, and screenshots for GitHub Pages
- `mockup/` — Local HTML UI prototype

## License

MIT License — see [LICENSE](LICENSE) for details.
