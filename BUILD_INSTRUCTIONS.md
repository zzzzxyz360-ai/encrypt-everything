# Quick Build Instructions

## Prerequisites
- Android Studio Electric Eel or newer
- JDK 11 or higher
- Android SDK with API 34 installed
- USB cable or WiFi for device connection

## Build Steps

### Option 1: Using Android Studio

1. Open Android Studio
2. Click "File" → "Open"
3. Navigate to the `voice-control-app` directory and click "Open"
4. Wait for Gradle sync to complete
5. Connect your Android device via USB
6. Click "Run" → "Run 'app'" (or press Shift+F10)
7. Select your device and click "OK"

### Option 2: Using Command Line

```bash
cd /path/to/voice-control-app

# Build debug APK
./gradlew assembleDebug

# Install on connected device
./gradlew installDebug

# Or run directly (requires device connected)
./gradlew run
```

### Option 3: Build Release APK

```bash
./gradlew assembleRelease

# APK will be at: app/build/outputs/apk/release/app-release.apk
```

## Troubleshooting Build Issues

### Gradle Sync Fails
```bash
# Clean and rebuild
./gradlew clean
./gradlew build
```

### No JDK Found
- Install JDK 11+
- Set JAVA_HOME environment variable:
  ```bash
  export JAVA_HOME=/path/to/jdk
  ```

### Android SDK Issues
- Open Android Studio
- Go to Tools → SDK Manager
- Install API 34 and Build Tools 34.0.0

### Daemon Issues
```bash
./gradlew --stop
./gradlew build
```

## Verification

After installation, check:

1. App appears on device home screen
2. Can open the app
3. See "Service Disabled" message initially
4. Can tap "Enable Accessibility Service"

## Next Steps

See [SETUP_GUIDE.md](SETUP_GUIDE.md) for:
- Enabling the Accessibility Service on device
- Granting permissions
- Testing voice commands
- Setting up wireless debugging

## File Summary

| File | Purpose | SDK Target |
|------|---------|-----------|
| build.gradle.kts | Root build config | N/A |
| app/build.gradle.kts | App dependencies | API 34 |
| AndroidManifest.xml | Permissions & services | API 34 |
| MainActivity.kt | Main UI entry | API 26+ |
| VoiceControlService.kt | Voice + Accessibility | API 26+ |
| MacroExecutor.kt | Action execution | API 26+ |
| ConfirmationUI.kt | Confirmation dialogs | API 26+ |
| ContactManager.kt | Contact access | API 26+ |
| AppDatabase.kt | Room database | API 26+ |
| strings.xml | UI text resources | N/A |
| colors.xml | Color theme | N/A |
| accessibility_service_config.xml | A11y service config | N/A |

## Build Output

After successful build:
- **Debug APK:** `app/build/outputs/apk/debug/app-debug.apk`
- **Release APK:** `app/build/outputs/apk/release/app-release.apk`

## Support

All build commands use Gradle 8.5 wrapper.
No additional setup needed beyond the prerequisites.
