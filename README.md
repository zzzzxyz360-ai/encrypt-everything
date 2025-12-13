# Jarvis Assistant - Android Voice-Controlled Automation

Comprehensive Android application for voice-controlled automation with accessibility service integration, wireless ADB debugging, and advanced error recovery.

## Project Structure

```
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── kotlin/
│   │   │   │   └── com/jarvis/
│   │   │   │       ├── assistant/          # Main activity & receivers
│   │   │   │       │   ├── MainActivity.kt
│   │   │   │       │   └── receivers/
│   │   │   │       │       ├── BootCompletedReceiver.kt
│   │   │   │       │       └── PackageReplacedReceiver.kt
│   │   │   │       ├── core/               # Core modules
│   │   │   │       │   ├── Z9Coords.kt     # Screen coordinate singleton
│   │   │   │       │   ├── JarvisAccessibilityService.kt  # Gesture engine
│   │   │   │       │   ├── KeepAlive.kt    # Battery bypass & WakeLock
│   │   │   │       │   └── SelfHealer.kt   # Error recovery
│   │   │   │       ├── automation/         # Automation modules
│   │   │   │       │   ├── MacroDispatcher.kt  # WhatsApp macro
│   │   │   │       │   └── AppLauncher.kt     # Fuzzy app matching
│   │   │   │       ├── ui/                 # UI modules
│   │   │   │       │   └── OverlayService.kt  # Visual feedback overlay
│   │   │   │       └── brain/              # AI modules
│   │   │   │           └── BrainManager.kt    # LLM router & Gmail personality
│   │   │   ├── res/
│   │   │   │   ├── layout/
│   │   │   │   │   └── activity_main.xml
│   │   │   │   ├── values/
│   │   │   │   │   ├── strings.xml
│   │   │   │   │   ├── colors.xml
│   │   │   │   │   ├── styles.xml
│   │   │   │   │   └── attrs.xml
│   │   │   │   └── xml/
│   │   │   │       └── accessibility_service_config.xml
│   │   │   └── AndroidManifest.xml
│   │   └── test/
│   │       └── kotlin/
│   │           ├── com/jarvis/core/
│   │           │   ├── Z9CoordsTest.kt
│   │           │   └── SelfHealerTest.kt
│   │           └── com/jarvis/automation/
│   │               └── AppLauncherTest.kt
│   ├── build.gradle.kts
│   └── proguard-rules.pro
├── build.gradle.kts (root)
├── settings.gradle.kts
├── gradle.properties
└── .gitignore
```

## Core Modules

### 1. Z9Coords (Module 1)
- Screen coordinate singleton for iQOO Z9 5G (1080x2400)
- Predefined coordinates for all major apps
- Used by MacroDispatcher for accurate tapping

### 2. JarvisAccessibilityService (Module 2a)
- Accessibility Service implementation
- Gesture engine: tap, swipe, pinch
- Window content reading
- Global actions: Home, Back, Recents

### 3. KeepAlive (Module 6)
- Foreground service for battery bypass
- WakeLock management
- Alarm scheduling for periodic checks
- Request to disable battery optimization

### 4. SelfHealer (Module 5)
- Self-healing error recovery system
- Stall detection (10-second timeout)
- Crash recovery & emergency reset
- Error logging with details

### 5. MacroDispatcher (Module 3a)
- WhatsApp Zero-Touch Messaging Macro
- Contact search
- Message composition
- Send confirmation

### 6. AppLauncher (Module 3b)
- Fuzzy app name matching (Levenshtein distance)
- 70% similarity threshold
- App cache with 30-minute TTL
- Safe launch with timeout

### 7. OverlayService (Module 7)
- Visual feedback overlay with cyan orb
- Voice state indicators: Idle, Listening, Processing, Error
- Breathing animation during listening
- HUD terminal for macro logs

### 8. BrainManager (Module 4a)
- Multi-LLM router (OpenAI, Anthropic, local models)
- Gmail personality engine
- Natural language processing
- Intent classification & routing

## Build Configuration

- **minSdkVersion:** 26 (Android 8.0)
- **targetSdkVersion:** 34 (Android 14)
- **Gradle:** 8.1
- **Kotlin:** 1.9.10
- **Java:** 11

## Dependencies

### AndroidX
- androidx.core:core-ktx:1.12.0
- androidx.appcompat:appcompat:1.6.1
- androidx.lifecycle:lifecycle-runtime-ktx:2.6.2
- androidx.room:room-runtime:2.6.1

### Google
- com.google.android.material:material:1.11.0
- com.google.auth:google-auth-library-oauth2-http:1.11.0
- com.google.code.gson:gson:2.10.1

### Network
- com.squareup.retrofit2:retrofit:2.9.0
- com.squareup.okhttp3:okhttp:4.11.0

### Testing
- junit:junit:4.13.2
- org.mockito.kotlin:mockito-kotlin:5.1.0
- androidx.test.espresso:espresso-core:3.5.1

## Permissions Required

```xml
<!-- Core -->
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.RECORD_AUDIO" />

<!-- Power Management -->
<uses-permission android:name="android.permission.WAKE_LOCK" />
<uses-permission android:name="android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS" />
<uses-permission android:name="android.permission.SCHEDULE_EXACT_ALARM" />

<!-- UI -->
<uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW" />

<!-- Data Access -->
<uses-permission android:name="android.permission.READ_CONTACTS" />
<uses-permission android:name="android.permission.GET_ACCOUNTS" />
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />

<!-- System -->
<uses-permission android:name="android.permission.MODIFY_AUDIO_SETTINGS" />
<uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
```

## Setup Instructions

### 1. Import in Android Studio
- File → Open → Select project directory
- Wait for Gradle sync

### 2. Enable Wireless Debugging
On device (iQOO Z9 5G):
- Settings → About Phone → Tap "Build Number" 7 times
- Settings → Developer Options → USB Debugging ON
- Settings → Developer Options → Wireless Debugging ON
- Note IP and port

### 3. Connect via ADB
```powershell
cd "C:\Users\[User]\AppData\Local\Android\Sdk\platform-tools"
.\adb connect 192.168.x.x:5555
.\adb devices  # Verify connection
```

### 4. Build & Run
- Build → Clean Project
- Build → Rebuild Project
- Run → Run 'app'

### 5. Enable Accessibility Service
- Device Settings → Accessibility
- Find "Jarvis Assistant"
- Toggle ON
- Grant all permissions

## Testing

Run all tests:
```bash
./gradlew test
./gradlew connectedAndroidTest
```

Test coverage:
```bash
./gradlew test --coverage
```

## Known Issues & Solutions

| Issue | Solution |
|-------|----------|
| Wireless ADB won't connect | Try USB first: `adb tcpip 5555` |
| App crashes on launch | Check Logcat for specific exception |
| Accessibility Service won't enable | Verify manifest configuration, reinstall app |
| Coordinates seem off | Use Layout Inspector to verify actual coordinates |
| API calls fail | Check network, API keys, endpoint URLs |

## Performance Targets

- Memory usage: < 200MB
- CPU usage: Spikes only during macros
- Battery: WakeLock max 10 minutes per cycle
- Accessibility Service: Always responsive
- Overlay: Smooth animations, no stuttering

## Development Guidelines

1. **Code Style:** Follow Kotlin conventions
2. **Logging:** Use Log.d for debug, Log.e for errors
3. **Error Handling:** Always use try-catch, report to SelfHealer
4. **Permissions:** Check at runtime, handle denials gracefully
5. **Threading:** Use coroutines, avoid blocking UI thread
6. **Resources:** Clean up listeners, cancel jobs on destroy

## Security Notes

- Never hardcode API keys (use BuildConfig)
- Sanitize user input before passing to shell commands
- Verify app signatures for inter-process communication
- Use encrypted storage for sensitive data
- Validate permissions before accessing protected resources

## Future Enhancements

- [ ] Machine learning for macro optimization
- [ ] Multi-language support
- [ ] Custom macro recording
- [ ] Cloud backup & sync
- [ ] Advanced voice recognition
- [ ] Offline LLM support
- [ ] Custom app profiles
- [ ] Advanced gesture recognition

## Support

For issues or questions, please check:
1. Logcat for error details
2. Android Lint results
3. Unit test failures
4. Device Layout Inspector for coordinate verification
5. Accessibility Service logs in Settings

## License

This project is part of the Encrypt Everything initiative.
