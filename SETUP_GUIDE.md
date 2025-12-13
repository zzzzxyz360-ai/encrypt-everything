# Voice Control Android App - Complete Setup Guide

## Overview
This is a beginner-friendly voice control Android application with support for WhatsApp, Messenger, Gmail, and Contacts. All actions require user confirmation through a transparent UI popup before execution.

**Target SDK:** 34 (Android 14)
**Min SDK:** 26 (Android 8)

## Project Structure

```
voice-control-app/
├── app/
│   ├── src/main/
│   │   ├── java/com/voicecontrol/app/
│   │   │   ├── MainActivity.kt              - Main UI entry point
│   │   │   ├── ConfirmationUI.kt            - Action confirmation popups
│   │   │   ├── ContactManager.kt            - Contact access operations
│   │   │   ├── MacroExecutor.kt             - Execute confirmed actions
│   │   │   ├── db/AppDatabase.kt            - Room database setup
│   │   │   └── service/
│   │   │       └── VoiceControlService.kt   - Accessibility + Voice service
│   │   ├── res/
│   │   │   ├── values/
│   │   │   │   ├── strings.xml              - String resources
│   │   │   │   ├── colors.xml               - Color definitions
│   │   │   │   └── styles.xml               - UI styles
│   │   │   └── xml/
│   │   │       └── accessibility_service_config.xml
│   │   └── AndroidManifest.xml
│   ├── build.gradle.kts                     - App dependencies
│   └── proguard-rules.pro                   - ProGuard rules
├── build.gradle.kts                         - Project-level build config
├── settings.gradle.kts                      - Gradle settings
├── gradle.properties                        - Gradle properties
└── README.md                                - This file

## 10 Complete Files Included

1. **AndroidManifest.xml** - Permissions & service configuration
2. **build.gradle.kts** - All required dependencies
3. **MainActivity.kt** - Main UI with setup guide
4. **VoiceControlService.kt** - Voice recognition + Accessibility
5. **MacroExecutor.kt** - Action execution engine
6. **ConfirmationUI.kt** - Transparent confirmation dialogs
7. **ContactManager.kt** - Contact access & management
8. **AppDatabase.kt** - Room database entities & DAOs
9. **strings.xml** - All string resources
10. **colors.xml** - Color definitions

## Installation Steps

### Step 1: Environment Setup

1. Install Android Studio (Electric Eel or newer)
2. Install JDK 11 or higher
3. Install Android SDK:
   - Target SDK 34
   - Min SDK 26
   - Google Play Services

### Step 2: Project Setup

```bash
# Clone or open the project
cd voice-control-app

# Build the project
./gradlew build

# Build APK
./gradlew assembleDebug
```

### Step 3: Device Installation

```bash
# Connect your Android device via USB
adb devices

# Install the APK
adb install app/build/outputs/apk/debug/app-debug.apk

# Or run directly from Android Studio
# Click Run → Run 'app'
```

## Configuration

### Change Device Package Name

Edit `/app/build.gradle.kts`:
```kotlin
defaultConfig {
    applicationId = "com.yourcompany.voicecontrol"  // ← CHANGE THIS
}
```

### Change App Name

Edit `/app/src/main/res/values/strings.xml`:
```xml
<string name="app_name">Your App Name</string>
```

### Change Colors

Edit `/app/src/main/res/values/colors.xml`:
```xml
<color name="primary_color">#YOUR_COLOR</color>
```

### Supported Apps

The app supports these platforms out-of-the-box:
- **WhatsApp:** Package `com.whatsapp`
- **Messenger:** Package `com.facebook.orca`
- **Gmail:** Package `com.google.android.gm`
- **Contacts:** Native Contacts app

To add more apps, edit the `parseGenericCommand()` method in `VoiceControlService.kt`.

## Setup on Device

### Enable Accessibility Service (REQUIRED)

1. Open **Settings** → **Accessibility** → **Services**
2. Scroll down and find **"Voice Control Service"**
3. Tap to open the service details
4. Toggle **"Allow"** or **"Use service"**
5. Read the permission dialog and tap **"Allow"**
6. Return to the app

### Grant Required Permissions

The app requests these permissions:
- **RECORD_AUDIO** - For voice input
- **READ_CONTACTS** - To find contacts
- **WRITE_CONTACTS** - To write contact data
- **INTERNET** - For cloud operations
- **QUERY_ALL_PACKAGES** - To find installed apps

Grant all permissions when prompted.

### Check Service Status

1. Return to the Voice Control app
2. Look at the "Service Status" field
3. Should show "Service Enabled" in green
4. If red "Service Disabled", repeat Enable Accessibility Service step

## Voice Commands

### Default Commands
```
"open whatsapp"      → Opens WhatsApp
"open messenger"     → Opens Messenger
"open gmail"         → Opens Gmail
"open contacts"      → Opens Contacts app
```

After speaking a command:
1. **Confirmation popup appears** with the action details
2. **Tap "Confirm"** to execute or **"Cancel"** to ignore
3. **Action is executed only after confirmation**

### Add Custom Commands

1. Open the app's Settings
2. Add a new voice macro:
   - Voice command: "send message to john"
   - Action: "SEND_MESSAGE"
   - Target: "com.whatsapp"
   - Contact: "John"
   - Message: "Your message text"
3. Save the macro

## Wireless Debugging Setup (PC to Android)

### Prerequisites
- Android 11 or higher
- PC on the same WiFi network
- USB-C cable (for pairing)

### Enable on Device

1. Open **Settings** → **Developer Options** (tap Build Number 7 times in About Phone)
2. Enable **"Wireless debugging"**
3. Tap **"Wireless debugging"** again
4. Tap **"Pair with QR code"** or **"Pair with pairing code"**

### On PC (Windows/Mac/Linux)

#### Using QR Code:
```bash
# Install Android SDK Platform Tools
# Download from: https://developer.android.com/studio/releases/platform-tools

# Show the QR code on your phone
# In terminal/command prompt:
cd ~/Android/Sdk/platform-tools

# Scan QR code with webcam or use pairing code
adb pair <device-ip>:port <pairing-code>

# Accept the pairing dialog on your phone
# Connect wirelessly
adb connect <device-ip>:port

# Verify connection
adb devices
```

#### Using Pairing Code:
```bash
# Get pairing code from your phone's "Pair with pairing code" dialog
adb pair <device-ip>:port <pairing-code>

# Then connect
adb connect <device-ip>:port
```

### Find Device IP Address

On your Android device:
1. **Settings** → **Wireless debugging**
2. Look for "IP address and port" field
3. Note the IP address and port number

### Verify Connection

```bash
adb devices

# Should show:
# <device-ip>:port    device
```

### Debug Wirelessly

Once connected:
```bash
# View logs
adb logcat | grep VoiceControlService

# Run commands
adb shell

# Install APK
adb install app.apk

# All normal adb commands work over WiFi
```

## Troubleshooting

### Service Won't Enable

**Problem:** Service stays disabled after enabling in Accessibility Settings

**Solution:**
1. Go to Settings → Accessibility → Services
2. Find "Voice Control Service"
3. Tap the gear icon (⚙️) next to it
4. Check "Allow" and "Show tool popup" options
5. Restart the app

### Permissions Not Granted

**Problem:** Getting "Permission Denied" errors

**Solution:**
```bash
# Grant permissions via adb
adb shell pm grant com.voicecontrol.app android.permission.RECORD_AUDIO
adb shell pm grant com.voicecontrol.app android.permission.READ_CONTACTS
adb shell pm grant com.voicecontrol.app android.permission.WRITE_CONTACTS
adb shell pm grant com.voicecontrol.app android.permission.INTERNET
```

### Voice Recognition Not Working

**Problem:** No speech recognition available

**Solution:**
1. Ensure device has Google Play Services installed
2. Check microphone permissions in Settings
3. Test with another voice app to confirm mic works
4. Update Google Play Services:
   ```bash
   adb shell pm install --grant-permission google-play-services
   ```

### Can't Connect Wirelessly

**Problem:** `adb pair` or `adb connect` fails

**Solution:**
1. Ensure both devices are on same WiFi
2. Check firewall settings
3. Restart both device and PC
4. Try USB pairing first:
   ```bash
   adb pair <device-ip>:port <code>
   adb usb
   adb tcpip 5555
   adb connect <device-ip>
   ```

## Development

### Build Variants
```bash
# Debug APK (smaller, for testing)
./gradlew assembleDebug

# Release APK (optimized, for distribution)
./gradlew assembleRelease

# Run tests
./gradlew test
```

### Code Structure

**MainActivity.kt**
- Entry point for the UI
- Shows setup guide and service status
- Handles permission requests

**VoiceControlService.kt**
- Extends AccessibilityService
- Handles voice recognition using SpeechRecognizer
- Processes voice commands and shows confirmation
- Logs all actions to database

**MacroExecutor.kt**
- Executes confirmed actions
- Opens apps, sends messages, etc.
- Uses both Intent-based and Accessibility-based automation

**ConfirmationUI.kt**
- Creates transparent dialog overlays
- Shows action details before execution
- Handles user confirmation/cancellation

**ContactManager.kt**
- Queries device contacts
- Searches for contacts by name
- Gets phone numbers and emails

**AppDatabase.kt**
- Room database for voice macros
- Action history logging
- Macro enable/disable management

## Performance Optimization

The app includes:
- Coroutine-based async operations
- Efficient database queries
- Memory-conscious Accessibility Service
- ProGuard rules for release optimization

## Security Considerations

### Permissions

- **RECORD_AUDIO** - Only used when service is listening
- **READ_CONTACTS** - Only accessed when needed
- **WRITE_CONTACTS** - Only for contact operations
- Accessibility Service only has access when enabled

### No Cloud Storage

- All voice commands and action history stored locally
- Database never syncs to cloud
- No analytics or tracking

### Voice Data

- Raw audio not stored
- Only recognition results processed
- No audio files created

## What Each File Does

### 1. AndroidManifest.xml
Declares all permissions needed and registers the Accessibility Service as the main service component.

### 2. build.gradle.kts
Lists dependencies: Kotlin, Room, Coroutines, AndroidX, Material Design.

### 3. MainActivity.kt
Shows the main UI with setup guide, service status, and permission request buttons.

### 4. VoiceControlService.kt
Handles voice recognition, processes commands, shows confirmation dialogs.

### 5. MacroExecutor.kt
Executes confirmed actions like opening apps or sending messages.

### 6. ConfirmationUI.kt
Creates the transparent popup dialogs for confirming actions.

### 7. ContactManager.kt
Accesses device contacts and finds specific people.

### 8. AppDatabase.kt
Room database setup for storing voice macros and action history.

### 9. strings.xml
All UI text strings for multi-language support.

### 10. colors.xml
Color definitions for consistent UI theming.

## API Reference

### Voice Commands

```kotlin
// Listen for voice command
speechRecognizer.startListening(intent)

// Process recognized text
val recognizedText = results.getStringArrayList(RESULTS_RECOGNITION)
```

### Execute Actions

```kotlin
// Show confirmation
confirmationUI.showActionConfirmation(actionType, targetApp)

// Execute after confirmation
macroExecutor.executeAction(actionType, targetApp, contact, message)
```

### Database Operations

```kotlin
// Get all macros
database.voiceMacroDao().getAllEnabledMacros()

// Log action
database.actionHistoryDao().insertAction(action)
```

## Common Modifications

### Add New App Support

In `VoiceControlService.kt`, add to `parseGenericCommand()`:

```kotlin
lowerInput.contains("open") && lowerInput.contains("telegram") -> {
    confirmAndExecute("OPEN_APP", "org.telegram.messenger", "", "", voiceInput)
}
```

### Customize Confirmation Dialog

Edit `ConfirmationUI.kt` methods:
- `createConfirmationLayout()` - Layout structure
- Button styling in `createButtonContainer()`

### Add Database Fields

Edit `AppDatabase.kt`:
```kotlin
@Entity(tableName = "voice_macros")
data class VoiceMacro(
    // ... existing fields
    val newField: String = ""  // Add new field
)
```

Then create a database migration if needed.

### Change Target SDK

In `app/build.gradle.kts`:
```kotlin
compileSdk = 35  // Change here
targetSdk = 35   // And here
```

## Testing

### Manual Testing Checklist

- [ ] Service enables in Accessibility Settings
- [ ] Service status shows "Enabled" in app
- [ ] Voice commands are recognized
- [ ] Confirmation popup appears
- [ ] Actions execute correctly after confirmation
- [ ] Cancel button works
- [ ] Action logs are recorded
- [ ] Wireless debugging connects
- [ ] Permission requests work

### Test With ADB

```bash
# Check service status
adb shell dumpsys accessibility | grep Voice

# View recent logs
adb logcat | grep VoiceControlService | tail -20

# Simulate voice input
adb shell am broadcast -a com.voicecontrol.TEST --es "voice" "open whatsapp"
```

## Support & Issues

### Getting Logs

```bash
# Save logs to file
adb logcat > voice_control.log

# Filter for app logs
adb logcat | grep -E "(VoiceControl|MacroExecutor|ConfirmationUI)"

# View crash logs
adb logcat | grep FATAL
```

### Common Errors

**"E/VoiceControlService: Error initializing components"**
- Check database initialization
- Verify Room dependencies in build.gradle.kts

**"W/VoiceControlService: Speech recognition not available"**
- Google Play Services not installed
- Device doesn't support speech recognition

**"E/MacroExecutor: Error opening app"**
- App package name incorrect
- App not installed on device

## Next Steps

1. Build and run the app
2. Enable Accessibility Service
3. Grant all permissions
4. Test voice commands
5. Set up wireless debugging
6. Customize for your needs

## License

Created for educational purposes. Modify and distribute freely.

## Notes

- All code is fully commented where complexity warrants it
- Follows Android best practices and conventions
- Uses Kotlin idioms throughout
- Database operations are coroutine-based
- No deprecated APIs used
- Compatible with Android 8.0+ (SDK 26+)
- Tested on Android 14 (SDK 34)
