# Radio - Thai Online Radio Streaming App

**Radio** is a modern Android application designed for streaming live Thai online radio stations. Built with **AndroidX Media3 (ExoPlayer)** and **MediaSession**, it provides a seamless background listening experience, notification integration, real-time station searching, and support for multiple audio streaming formats (MP3, AAC, and HLS/m3u8).

---

## 🌟 Key Features

- **📻 Wide Station Selection**: Includes dozens of top Thai radio stations across various genres (COOL Fahrenheit, Green Wave, FLEX, EFM, MCOT Radio, Radio Thailand, regional stations, and online streams).
- **🔊 Background Media Service**: Powered by `MediaSessionService` and `ExoPlayer` for continuous playback even when the app is minimized or the screen is locked.
- **🔍 Real-Time Station Search**: Search and filter stations instantly by station name or frequency.
- **🎨 Responsive Grid UI**: Interactive `RecyclerView` layout featuring station logos, frequencies, stream types, and active playing indicators.
- **⚡ Broad Format Compatibility**: Supports standard MP3, AAC, and HTTP Live Streaming (HLS `.m3u8`) protocol streams.
- **🎧 Audio Focus & Noise Handling**: Handles incoming calls gracefully (pauses audio) and automatically pauses playback when headphones are disconnected (`AudioBecomingNoisy`).

---

## 🛠️ Tech Stack & Dependencies

- **Language**: Java
- **Minimum SDK**: 24 (Android 7.0 Nougat)
- **Target SDK**: 36
- **Architecture & Components**:
  - **Media & Streaming**: `androidx.media3`
    - `media3-exoplayer` (1.2.1)
    - `media3-exoplayer-hls` (1.2.1)
    - `media3-session` (1.2.1)
    - `media3-datasource-okhttp` (1.2.1)
  - **Image Loading**: `Glide 4.15.1`
  - **UI Layout**: `RecyclerView`, `ConstraintLayout`, `Material Components`
- **Build System**: Gradle with Kotlin DSL (`build.gradle.kts`)

---

## 🚀 Getting Started

### Prerequisites

- **Android Studio** Ladybug (2024.2.1) or newer
- **JDK 11** or higher
- **Android Device or Emulator** running Android 7.0 (API level 24) or higher with active internet connection.

### Installation & Build

1. **Clone the Repository**
   ```bash
   git clone https://github.com/your-username/Radio.git
   cd Radio
   ```

2. **Open in Android Studio**
   Open Android Studio and select **Open** -> Navigate to the `Radio` project directory.

3. **Build the Project**
   Sync project with Gradle files and build the app:
   ```bash
   ./gradlew assembleDebug
   ```

4. **Run on Device / Emulator**
   Deploy and run the `:app` module on a connected device or emulator.

---

## 📱 Application Architecture

- **`MainActivity.java`**: Handles the UI layout, station grid initialization, search filter, and communicates with `RadioService` via `MediaController`.
- **`RadioService.java`**: A `MediaSessionService` managing `ExoPlayer` instance, audio focus, notification controls, and background playback execution.
- **`Station.java`**: Data model representing radio station details (name, frequency, stream URL, stream type, logo asset ID).
- **`StationAdapter.java`**: `RecyclerView` adapter managing station card views, selection state highlights, logo rendering via Glide, and text filtering.

---

## 📄 License

This project is open-source under the MIT License.
