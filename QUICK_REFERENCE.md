# Voice Control App - Quick Reference

## File Locations

| File | Path | Purpose |
|------|------|---------|
| Main UI | `app/src/main/java/com/voicecontrol/app/MainActivity.kt` | App entry point |
| Voice Service | `app/src/main/java/com/voicecontrol/app/service/VoiceControlService.kt` | Voice + Accessibility |
| Action Executor | `app/src/main/java/com/voicecontrol/app/MacroExecutor.kt` | Execute actions |
| Confirmation | `app/src/main/java/com/voicecontrol/app/ConfirmationUI.kt` | Confirmation dialogs |
| Contacts | `app/src/main/java/com/voicecontrol/app/ContactManager.kt` | Contact access |
| Database | `app/src/main/java/com/voicecontrol/app/db/AppDatabase.kt` | Room database |
| Manifest | `app/src/main/AndroidManifest.xml` | Permissions & config |
| Strings | `app/src/main/res/values/strings.xml` | UI text |
| Colors | `app/src/main/res/values/colors.xml` | Theme colors |
| Build Config | `app/build.gradle.kts` | Dependencies |

## Build Commands

```bash
# Build debug APK
./gradlew build

# Install on device
./gradlew installDebug

# View logs
adb logcat | grep VoiceControl

# Clean build
./gradlew clean build
```

## Key Classes

### MainActivity
```kotlin
- onCreate() - Initialize UI and database
- updateServiceStatus() - Check if Accessibility Service is enabled
- showActionLogs() - Display action history
```

### VoiceControlService
```kotlin
- onServiceConnected() - Initialize voice recognition
- startVoiceListening() - Begin listening for commands
- processVoiceCommand() - Parse recognized text
- showActionConfirmation() - Display confirmation popup
```

### MacroExecutor
```kotlin
- executeAction() - Execute confirmed action
- openApp() - Launch an application
- sendMessage() - Send message to contact
- performTextInput() - Type text via Accessibility
```

### ConfirmationUI
```kotlin
- showConfirmation() - Show custom confirmation
- showActionConfirmation() - Show action-specific confirmation
- dismissIfShowing() - Close active dialog
```

### ContactManager
```kotlin
- getContactByName() - Find contact by name
- getAllContacts() - Get all contacts
- findSimilarContact() - Fuzzy search contacts
```

### AppDatabase
```kotlin
- voiceMacroDao() - Access voice macro table
- actionHistoryDao() - Access action history table
```

## Permissions

```xml
<!-- Voice Input -->
<uses-permission android:name="android.permission.RECORD_AUDIO" />

<!-- Contact Access -->
<uses-permission android:name="android.permission.READ_CONTACTS" />
<uses-permission android:name="android.permission.WRITE_CONTACTS" />

<!-- Required for Service -->
<uses-permission android:name="android.permission.BIND_ACCESSIBILITY_SERVICE" />

<!-- Network & Other -->
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.QUERY_ALL_PACKAGES" />
```

## Database Schema

### voice_macros
```
id (Integer, Primary Key)
voiceCommand (String)
actionType (String)
targetApp (String)
targetContact (String)
messageText (String)
isEnabled (Boolean)
createdAt (Long)
```

### action_history
```
id (Integer, Primary Key)
voiceCommand (String)
actionType (String)
status (String)
timestamp (Long)
details (String)
```

## Voice Commands

```
"open whatsapp"     → Opens WhatsApp
"open messenger"    → Opens Messenger
"open gmail"        → Opens Gmail
"open contacts"     → Opens Contacts
```

## Package Names

| App | Package |
|-----|---------|
| WhatsApp | com.whatsapp |
| Messenger | com.facebook.orca |
| Gmail | com.google.android.gm |
| Contacts | com.android.contacts |

## Configuration

### Change App Name
Edit `app/src/main/res/values/strings.xml`:
```xml
<string name="app_name">Your App Name</string>
```

### Change Package
Edit `app/build.gradle.kts`:
```kotlin
applicationId = "com.yourcompany.voicecontrol"
```

### Add New Command
Edit `VoiceControlService.kt` in `parseGenericCommand()`:
```kotlin
lowerInput.contains("open") && lowerInput.contains("telegram") -> {
    confirmAndExecute("OPEN_APP", "org.telegram.messenger", "", "", voiceInput)
}
```

## Debugging

### View All Logs
```bash
adb logcat
```

### Filter by App
```bash
adb logcat | grep com.voicecontrol.app
```

### Filter by Service
```bash
adb logcat | grep VoiceControlService
```

### Clear Logs
```bash
adb logcat -c
```

### Save to File
```bash
adb logcat > debug.log
```

## Database Access

### View Database
```bash
adb shell
su
sqlite3 /data/data/com.voicecontrol.app/databases/voice_control_db

# List tables
.tables

# Query macros
SELECT * FROM voice_macros;

# Query history
SELECT * FROM action_history;
```

## Accessibility Service

### Check if Enabled
```bash
adb shell dumpsys accessibility | grep com.voicecontrol.app
```

### Device Settings Path
Settings → Accessibility → Services → Voice Control Service

## Wireless Debugging Steps

1. **On Device:**
   - Settings → Developer Options → Wireless debugging
   - Note IP address and port

2. **On PC:**
   ```bash
   adb pair <ip>:<port> <code>
   adb connect <ip>:<port>
   ```

3. **Verify:**
   ```bash
   adb devices
   ```

## Troubleshooting

| Issue | Solution |
|-------|----------|
| Service won't enable | Restart device, check Accessibility Settings |
| No voice recognition | Install Google Play Services |
| Confirmation not showing | Check overlay permissions in Android Settings |
| Commands not working | Enable Accessibility Service first |
| Build fails | Run `./gradlew clean build` |

## Resource IDs

Used in ConfirmationUI:
```kotlin
R.id.confirmation_title
R.id.confirmation_message
R.id.confirm_btn
R.id.cancel_btn
```

## Important Constants

```kotlin
// Package
const val PACKAGE_NAME = "com.voicecontrol.app"

// Database
const val DB_NAME = "voice_control_db"

// Timeouts
const val LISTENING_TIMEOUT = 10000 // milliseconds
const val DB_CLEANUP_DAYS = 30
```

## Dependencies Versions

- Kotlin: 1.9.10
- AndroidX Core: 1.12.0
- AndroidX AppCompat: 1.6.1
- Room: 2.6.1
- Coroutines: 1.7.3
- Gradle: 8.5

## Target Compatibility

- **Compile SDK:** 34
- **Target SDK:** 34
- **Min SDK:** 26
- **Java Version:** 11

## Resources

- 📚 [Android Accessibility Guide](https://developer.android.com/guide/topics/ui/accessibility)
- 🎤 [SpeechRecognizer API](https://developer.android.com/reference/android/speech/SpeechRecognizer)
- 🗄️ [Room Database Guide](https://developer.android.com/training/data-storage/room)
- 📱 [ADB Wireless Debugging](https://developer.android.com/studio/command-line/adb)

---

**Quick Reference Version 1.0**
