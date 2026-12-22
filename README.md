# FrigateTV

A secure, native Google TV / Android TV application for [Frigate NVR](https://github.com/blakeblackshear/frigate). Built with Jetpack Compose for TV, Media3/ExoPlayer, and modern Android security practices.

![FrigateTV Screenshot](docs/screenshot.png)

## Features

- **Live Camera Streams** - HLS, WebRTC, and MJPEG via go2rtc
- **Event Browser** - View, filter, and search motion/events with thumbnails
- **Semantic Search** - Natural language event search ("red car in driveway at night")
- **PTZ Control** - Pan, tilt, zoom, and presets for ONVIF cameras
- **Secure by Default** - Certificate pinning, encrypted storage, biometric auth
- **TV Optimized** - 10-foot UI, D-pad navigation, Leanback launcher

## Security

| Feature | Implementation |
|---------|----------------|
| Certificate Pinning | SHA-256 pins stored in EncryptedSharedPreferences |
| Credential Storage | Android Keystore + EncryptedSharedPreferences (AES-256-GCM) |
| Biometric Auth | BiometricPrompt with device credentials fallback |
| Network Security | Network Security Config, no cleartext traffic |
| Backup | Disabled - no cloud/device backup of sensitive data |
| ProGuard | Enabled for release builds |

## Requirements

- Android TV / Google TV device running Android 9 (API 28) or higher
- Frigate NVR with go2rtc enabled (version 0.14+)
- Network connectivity between TV and Frigate server

## Installation

### Option 1: GitHub Releases (Recommended)

1. Go to [Releases](https://github.com/Gishankrishka/frigate-tv/releases)
2. Download the latest `frigate-tv-release.apk`
3. Install using wireless debugging (see below)

### Option 2: Build from Source

```bash
# Clone repository
git clone https://github.com/Gishankrishka/frigate-tv.git
cd frigate-tv

# Build debug APK
./gradlew assembleDebug

# Build release APK (requires keystore)
./gradlew assembleRelease
```

### Option 3: Wireless Debugging Installation

This is the easiest way to install on Google TV without USB.

#### Step 1: Enable Developer Options on Google TV
1. Go to **Settings** → **System** → **About**
2. Scroll to **Android TV OS build** and click 7 times
3. "You are now a developer!" message appears

#### Step 2: Enable Wireless Debugging
1. Go to **Settings** → **System** → **Developer options**
2. Enable **USB debugging**
3. Enable **Wireless debugging**
4. A pairing code and IP:Port will be displayed (e.g., `192.168.1.100:38231`)

#### Step 3: Pair and Install from Your Computer

**On your computer (with ADB installed):**

```bash
# Pair with the TV (run once)
adb pair 192.168.1.100:38231
# Enter the 6-digit pairing code shown on TV

# Connect to TV
adb connect 192.168.1.100:38231

# Verify connection
adb devices
# Should show: 192.168.1.100:38231  device

# Install APK
adb install -r frigate-tv-release.apk

# Launch app
adb shell monkey -p com.frigate.tv -c android.intent.category.LEANBACK_LAUNCHER 1
```

#### Step 4: First Launch Configuration
1. Open FrigateTV from your apps
2. Enter your Frigate server URL (e.g., `https://frigate.local:8971` or `http://192.168.1.50:5000`)
3. Enter username/password if authentication is enabled
4. Enable biometric unlock (optional but recommended)
5. Test connection

## Configuration

### Frigate Server Requirements

Ensure your Frigate config has go2rtc enabled:

```yaml
go2rtc:
  streams:
    # Your camera streams
```

For HLS live streams (recommended for TV):
```yaml
cameras:
  your_camera:
    ffmpeg:
      outputs:
        - hlss
```

### Certificate Pinning (Production)

For production use with self-signed certificates:

1. Export your Frigate server's certificate:
   ```bash
   openssl s_client -connect frigate.local:8971 -showcerts </dev/null 2>/dev/null | openssl x509 -outform PEM > frigate-cert.pem
   ```

2. Extract the pin:
   ```bash
   openssl x509 -in frigate-cert.pem -pubkey -noout | openssl pkey -pubin -outform DER | openssl dgst -sha256 -binary | base64
   ```

3. In the app: Settings → Security → Manage Certificates → Add the pin

## Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                        FrigateTV App                          │
├─────────────────────────────────────────────────────────────┤
│  UI Layer (Compose for TV)                                   │
│  ├─ MainActivity (Camera Grid, Events, Search)              │
│  ├─ PlayerActivity (Media3/ExoPlayer)                       │
│  └─ SettingsActivity                                         │
├─────────────────────────────────────────────────────────────┤
│  Domain Layer (Repositories)                                 │
│  ├─ CameraRepository                                         │
│  ├─ EventRepository                                          │
│  ├─ ServerRepository                                         │
│  ├─ AuthRepository                                           │
│  ├─ Go2rtcRepository                                         │
│  ├─ PtzRepository                                            │
│  └─ MediaRepository                                          │
├─────────────────────────────────────────────────────────────┤
│  Data Layer                                                  │
│  ├─ FrigateApi (Retrofit + Moshi)                           │
│  ├─ FrigateWebSocket (OkHttp WebSocket)                     │
│  ├─ Room Database (Caching)                                 │
│  └─ EncryptedSharedPreferences (Secure Storage)             │
├─────────────────────────────────────────────────────────────┤
│  Security Layer                                              │
│  ├─ CertificatePinner                                        │
│  ├─ SecureStorage (Android Keystore)                        │
│  ├─ BiometricPrompt                                          │
│  └─ Network Security Config                                  │
└─────────────────────────────────────────────────────────────┘
```

## API Endpoints Used

| Feature | Endpoints |
|---------|-----------|
| Auth | `POST /api/auth`, `POST /api/auth/logout`, `GET /api/auth` |
| Config | `GET /api/config`, `GET /api/config/{camera}` |
| Cameras | `GET /api/cameras`, `GET /api/cameras/{camera}` |
| Live Streams | `GET /api/media/{camera}/hls/manifest.m3u8`, `GET /api/media/{camera}/live` |
| Snapshots | `GET /api/media/{camera}/latest.jpg`, `GET /api/media/{camera}/snapshot.jpg` |
| Events | `GET /api/events`, `GET /api/events/{id}`, `GET /api/events/{id}/clip.mp4` |
| Semantic Search | `POST /api/events/semantic_search` |
| go2rtc | `GET /api/go2rtc/streams`, `GET /api/go2rtc/streams/{name}/url` |
| PTZ | `POST /api/cameras/{camera}/ptz/move`, `POST /api/cameras/{camera}/ptz/preset/{preset}` |
| Stats | `GET /api/stats`, `GET /api/version` |
| WebSocket | `ws://host/api/ws` (real-time updates) |

## Version Control

Version format: `MAJOR.MINOR.PATCH` (Semantic Versioning)

- **MAJOR** - Breaking changes
- **MINOR** - New features, backwards compatible
- **PATCH** - Bug fixes, backwards compatible

Version is defined in `app/build.gradle.kts`:
```kotlin
defaultConfig {
    versionCode = 1        // Increment for each build
    versionName = "1.0.0"  // Semantic version
}
```

Release tags follow: `v1.0.0`, `v1.1.0`, `v2.0.0`, etc.

## Building Release APK

### Local Build with Keystore

```bash
# Set environment variables
export KEYSTORE_PATH=/path/to/keystore.jks
export KEYSTORE_PASSWORD=your_keystore_password
export KEY_ALIAS=your_key_alias
export KEY_PASSWORD=your_key_password

# Build
./gradlew assembleRelease
```

### GitHub Actions (Automated)

1. Add secrets in GitHub repository settings:
   - `KEYSTORE_PATH` - Base64 encoded keystore file
   - `KEYSTORE_PASSWORD` - Keystore password
   - `KEY_ALIAS` - Key alias
   - `KEY_PASSWORD` - Key password

2. Push a tag:
   ```bash
   git tag v1.0.0
   git push origin v1.0.0
   ```

3. GitHub Actions will build, sign, and create a release automatically

## Troubleshooting

### "Cannot connect to server"
- Verify Frigate URL is correct (include `http://` or `https://`)
- Check firewall allows TV to reach Frigate port (default 8971/5000)
- Try IP address instead of hostname

### "Certificate validation failed"
- For self-signed certs: Add certificate pin in Settings → Security
- Or use HTTP on local network (less secure)

### No video playback
- Ensure go2rtc is running in Frigate
- Check camera has `hlss` output in FFmpeg config
- Try different stream format in Settings → Video

### App not appearing on TV launcher
- Ensure `android.software.leanback` feature is declared
- Check `LEANBACK_LAUNCHER` category in manifest
- Reboot TV after installation

## Contributing

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit changes (`git commit -m 'Add amazing feature'`)
4. Push to branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

## License

MIT License - see [LICENSE](LICENSE) for details.

## Acknowledgments

- [Frigate NVR](https://github.com/blakeblackshear/frigate) - The amazing NVR this app connects to
- [go2rtc](https://github.com/AlexxIT/go2rtc) - Universal camera streaming
- [Media3/ExoPlayer](https://github.com/androidx/media) - Video playback
- [Jetpack Compose for TV](https://developer.android.com/tv/compose) - Modern TV UI

## Support

- **Issues**: [GitHub Issues](https://github.com/Gishankrishka/frigate-tv/issues)
- **Discussions**: [GitHub Discussions](https://github.com/Gishankrishka/frigate-tv/discussions)
- **Frigate Discord**: #frigate-tv channel

---

**Built with ❤️ for the Frigate community**