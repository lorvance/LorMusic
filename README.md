<div align="center">

# 🎵 LorMusic

**Modern Android & Desktop music player with unified streaming, cloud sync, social profiles, Liquid Glass UI, and built-in Lorraine AI.**

[![Android](https://img.shields.io/badge/Platform-Android_8.0+-3DDC84.svg?logo=android&logoColor=white)](https://android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0+-7F52FF.svg?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203%20Expressive-4285F4.svg?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Media3](https://img.shields.io/badge/Media3-ExoPlayer-red.svg)](https://developer.android.com/media/media3)
[![Releases](https://img.shields.io/github/v/release/Lorvance/LorMusic?logo=github&color=blue)](https://github.com/Lorvance/LorMusic/releases/latest)
[![License: GPL-3.0](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)

*English • [Русская версия](#-русская-версия)*

</div>

---

## ✨ What Makes LorMusic Different

### 🎧 Unified Music Catalog & Local Library
- **LorMusic Catalog (YouTube Music + SoundCloud)**: Search, stream, and download tracks from both platforms in a single unified interface with source badges.
- **Local Media**: Fast MediaStore scanner, folder view, synthwave fallback covers, built-in **Tag Editor** & **TagFix** metadata cleaner.
- **Unified Playlists & Favorites**: Mix local files and online tracks in the same playlist with seamless gapless playback, or publish any playlist to **Public Playlists**.
- **Playlist Crafting**: Generate personalized 25-track playlists based on your listening history.
- **Server-Side Automix**: Smooth crossfade transitions powered by the LorMusic server.
- **Rich Lyrics & Artist Profiles**: Fullscreen animated lyrics with living artwork, automatic **Explicit (E)** detection, and redesigned artist pages.

### ☁️ LorMusic Accounts & Cloud Sync
- **Multiple Sign-In Methods**: Google OAuth, GitHub OAuth, Email verification code, or instant **QR Code** login between devices.
- **Cross-Device Sync**: Listening history, favorites, playlists, recommendations, and Lorraine AI chats sync via LorMusic servers.
- **Device Management & Backups**: View active sessions, sign out remotely, and back up app settings to the cloud or locally.

### 🤖 Lorraine AI Assistant
- **Built-In Music & Web AI**: Ask questions, control playback, inspect your library, or ask Lorraine to find and send downloadable tracks directly in chat.
- **Reasoning Levels**: Switch between *Light*, *Medium*, and *High* reasoning modes.
- **GitHub & Web Search Engine**: Inspect repositories, commits, releases, contributors, and user profiles right from chat.

### 👥 Social & Community
- **Customizable Profiles**: Avatars, video/GIF banners (up to 30s) with cropping, bio, unique user ID, playable pinned favorite track, gradient nicknames, custom RGB/gradient backgrounds, and interactive achievement badges.
- **Public Playlists**: Publish playlists with online tracks and discover playlists created by other users.
- **News & Discussions**: Built-in news feed with fullscreen chat-style comments, swipe-to-reply, photo attachments, and instant update/news notifications.
- **Mini-Game**: Play Cat Checkers right in the app.

### 🎨 Liquid Glass & Expressive Customization
- **Material 3 Expressive + Liquid Glass**: Dynamic Material You colors, real-time frosted blur, parallax effects, predictive back gestures, and fluid `LiquidWindow` transitions.
- **iOS & Expressive Controls**: Switchable iOS-style playback buttons (including MiniPlayer), seekbar styles, volume slider, auto-hiding navigation bar, and animated wave progress bar.
- **Emoji Store & App Icons**: Download custom emoji packs from LorMusic servers or revert to system emojis; switch launcher icons (including iOS style) with matching splash animations.

### 🖥️ LorMusic Desktop
- Companion desktop client available in the [`Desktop/`](Desktop) directory *(version 1.10.0 is the final release — Desktop development is temporarily frozen)*.

---

## 🏗️ Tech Stack
- **UI**: Jetpack Compose, Material 3 Expressive, Hardware Blur (`RenderEffect` / `Haze`)
- **Audio**: AndroidX Media3 ExoPlayer (HLS & local playback) with `MediaSessionService`
- **Networking & Sync**: OkHttp 4, LorMusic Cloud API, YouTube Music & SoundCloud clients
- **Images & Media**: Coil 3 (static, GIF, video frames)
- **Localization**: English (`en`), Russian (`ru`), Ukrainian (`uk`), Kazakh (`kk`), German (`de`), Polish (`pl`)

---

## 🛠️ Building from Source

**Requirements:** Android Studio Ladybug+, JDK 17, Android SDK 35 (Min SDK 26 / Android 8.0+)

```bash
git clone https://github.com/Lorvance/LorMusic.git
cd LorMusic
./gradlew assembleRelease
```

---

## 👥 Contributors
- **[Lorvance](https://github.com/Lorvance)** — Creator & Lead Developer
- **[AkezhanWithMotorola](https://github.com/AkezhanWithMotorola)** — Contributor
- **[lembelen322](https://github.com/lembelen322)** — Contributor
- **Claude** — AI Contributor

---

## 🇷🇺 Русская версия

**LorMusic** — современный музыкальный плеер для Android и Desktop в стиле Material 3 Expressive и Liquid Glass с единым каталогом музыки, облачной синхронизацией, профилями и встроенным ИИ-ассистентом Lorraine.

### Основные возможности
- **Единый каталог + локальная музыка**: треки из YouTube Music и SoundCloud в одном интерфейсе с метками источников, локальная медиатека с папочным видом, редактором тегов и **TagFix**.
- **Общие плейлисты и крафтинг**: объединяйте локальные и онлайн-треки, превращайте свои плейлисты в публичные, собирайте авто-плейлисты на 25 треков и пользуйтесь серверным **Automix**.
- **Аккаунты и облако LorMusic**: вход через Google, GitHub, почту или QR-код; синхронизация истории, избранного, плейлистов, чатов Lorraine и управление устройствами.
- **Lorraine AI**: встроенный ассистент с уровнями рассуждения, поиском в интернете и по GitHub, управлением воспроизведением и скачиванием треков прямо в чат.
- **Сообщество**: кастомные профили (видео/GIF-баннеры, цветные ники и фоны, бейджи, любимый трек), публичные плейлисты, новости с чат-комментариями и шашки с котом.
- **Глубокая кастомизация**: Material You, Liquid Glass, параллакс, магазин эмодзи, стили кнопок и ползунков (включая iOS), смена иконок приложения, новые тексты песен и профили артистов.
- **Языки**: русский, английский, украинский, казахский, немецкий и польский.

---

## 📄 License
Licensed under the [GNU General Public License v3.0 (GPL-3.0)](LICENSE).
