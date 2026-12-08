# lWS — Lightweight Web Server for Android

[![Build & Release APK](https://github.com/Ibrahim404-cyber/lWS-web-server/actions/workflows/build-release.yml/badge.svg)](https://github.com/Ibrahim404-cyber/lWS-web-server/actions/workflows/build-release.yml)
[![Latest Release](https://img.shields.io/github/v/release/Ibrahim404-cyber/lWS-web-server?label=release)](https://github.com/Ibrahim404-cyber/lWS-web-server/releases/latest)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)

A minimal, zero-dependency static HTTP server for Android. Built for hosting local HTML/CSS/JS projects, testing static sites, and sharing files over LAN or Wi-Fi hotspot with an APK size under 70 KB.

<p align="left">
  <img src="ic_launcher-web.png" width="72" alt="lWS icon" />
</p>

## Features

- **Tiny footprint** — Pure Android SDK implementation with no external libraries (~68 KB release APK).
- **Ready-to-use document root** — Defaults to `/storage/emulated/0/web-server/` and generates a starter `index.html` on first run.
- **Directory listing** — Built-in dark directory index with client-side sorting by name, date, and file size.
- **HTTP Range & HEAD support** — Supports `206 Partial Content` (video/audio seeking) and `Last-Modified` headers for incremental downloads.
- **Network-aware service** — Runs as a foreground service over Wi-Fi or Wi-Fi Hotspot (tethering), falls back to `127.0.0.1` when offline, and stops automatically if the network drops.
- **Built-in file manager** — Lightweight in-app file manager with multi-select, copy, move, `.zip` extraction (unzip), delete, new folder creation, and one-tap folder root selection.
- **Direct home screen controls** — Edit server port and document root path directly from the main screen without navigating through separate preference screens.

## Default Configuration

| Setting | Default Value | Notes |
| :--- | :--- | :--- |
| **Document Root** | `/storage/emulated/0/web-server/` | Tap the Document Root card in the app or open Settings to change. |
| **Port** | `8080` | Configurable between `1024` and `65535`. |
| **Bind Address** | LAN / Hotspot IP | Automatically falls back to `127.0.0.1` when Wi-Fi/Hotspot is off. |

## Download

Grab the latest signed APK from the [Releases](https://github.com/Ibrahim404-cyber/lWS-web-server/releases/latest) page:

- [**lWS-v07.00.00-release.apk**](https://github.com/Ibrahim404-cyber/lWS-web-server/releases/download/v07.00.00/lWS-v07.00.00-release.apk) (Signed Release)
- [**lWS-v07.00.00-debug.apk**](https://github.com/Ibrahim404-cyber/lWS-web-server/releases/download/v07.00.00/lWS-v07.00.00-debug.apk) (Debug)

## Building from Source

Requires JDK 11 and Android SDK Platform 28 (`build-tools;28.0.3`).

```bash
git clone https://github.com/Ibrahim404-cyber/lWS-web-server.git
cd lWS-web-server
gradle assembleRelease
```

The signed APK is output to `app/build/outputs/apk/release/lWS.07.00.00.apk`.

## Security Note

Any file inside the configured document root is readable over HTTP by devices on the same network. Keep the document root pointed to a dedicated folder such as `/storage/emulated/0/web-server/` rather than the root of your internal storage.

## Credits & License

- Forked and customized from [mvbasov/lWS](https://github.com/mvbasov/lWS), originally derived from [bodeme/androidwebserver](https://github.com/bodeme/androidwebserver).
- Directory listing icons from [Feather Icons](https://feathericons.com/) (MIT).
- Released under the [GNU General Public License v3.0](LICENSE).
