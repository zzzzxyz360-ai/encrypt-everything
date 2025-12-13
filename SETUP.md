# Android Studio Setup & Wireless ADB Configuration Guide

This guide covers complete setup of the Jarvis Assistant project in Android Studio with wireless ADB debugging on an iQOO Z9 5G device.

## PHASE 1: PROJECT SETUP IN ANDROID STUDIO

### Step 1.1: Import Project
1. Open Android Studio
2. Click "File" → "Open"
3. Select the `encrypt-everything` repository root directory
4. Android Studio will automatically detect it as an Android project
5. Wait for Gradle sync to complete (may take 2-5 minutes)
   - This will download all dependencies
   - gradle/wrapper/gradle-wrapper.jar will be created
   - All modules will be indexed

### Step 1.2: Verify Gradle Sync
- Check "Build" → "Rebuild Project" completes without errors
- View → Tool Windows → Build to see build progress
- All dependencies should resolve successfully

### Step 1.3: Verify Project Structure
After opening, verify you see:
```
ProjectRoot/
├── app/                           ✓
│   ├── src/main/kotlin/...       ✓
│   ├── src/main/res/...          ✓
│   ├── src/test/kotlin/...       ✓
│   └── build.gradle.kts          ✓
├── build.gradle.kts              ✓
├── settings.gradle.kts           ✓
├── gradle.properties             ✓
└── .gitignore                    ✓
```

### Step 1.4: Verify Dependencies
- In `app/build.gradle.kts`, verify these are present:
  - ✓ androidx.core:core-ktx
  - ✓ androidx.appcompat:appcompat
  - ✓ com.google.android.material:material
  - ✓ androidx.lifecycle:lifecycle-runtime-ktx
  - ✓ androidx.room:room-runtime
  - ✓ com.google.auth:google-auth-library-oauth2-http
  - ✓ com.squareup.retrofit2:retrofit
  - ✓ com.squareup.okhttp3:okhttp
  - ✓ junit, mockito (testing)

## PHASE 2: WIRELESS ADB DEBUGGING SETUP

### Step 2.1: Enable Developer Mode on Device (iQOO Z9 5G)

1. **Navigate to Settings**
   - Open Settings app
   - Scroll to bottom → About Phone

2. **Enable Developer Mode**
   - Find "Build Number"
   - Tap it 7 times rapidly
   - You'll see: "You are now a developer!"

3. **Enable Debugging Options**
   - Go back to main Settings
   - Scroll down → Developer Options (now visible)
   - Toggle "USB Debugging" ON
   - Toggle "Wireless Debugging" ON

4. **Note Device IP**
   - In Developer Options → Wireless Debugging
   - You'll see: "IP Address: 192.168.x.x"
   - You'll see: "Port: 5555" (usually)
   - **Write these down** or screenshot

### Step 2.2: Connect via ADB (PowerShell)

**Option A: Wireless Direct (Recommended)**

```powershell
# Open PowerShell as Administrator

# Navigate to Android SDK platform-tools
cd "C:\Users\[YourUsername]\AppData\Local\Android\Sdk\platform-tools"

# Connect to device
.\adb connect 192.168.x.x:5555

# You should see: "connected to 192.168.x.x:5555"

# Verify connection
.\adb devices

# Expected output:
# List of attached devices
# 192.168.x.x:5555       device
```

**Option B: USB First, Then Wireless (If Direct Fails)**

```powershell
# Connect device via USB cable first

# Switch ADB to TCP mode
.\adb tcpip 5555

# Device should show: "restarting in TCP mode port: 5555"

# Now connect wirelessly
.\adb connect 192.168.x.x:5555

# Verify
.\adb devices
```

**Option C: Manual Wireless Setup**

```powershell
# On device: Settings → Developer Options → Wireless Debugging
# Click "Pair device"
# Device will show: "Pairing code: XXXXXX"

# In PowerShell:
.\adb pair 192.168.x.x:5555
# Enter pairing code when prompted

# Then connect:
.\adb connect 192.168.x.x:5555

# Verify
.\adb devices
```

### Step 2.3: Troubleshooting ADB Connection

| Problem | Solution |
|---------|----------|
| Connection refused | Ensure device is on same WiFi network, try USB method |
| Timeout | Check firewall isn't blocking port 5555 |
| No devices after adb devices | Kill ADB: `.\adb kill-server` then `.\adb start-server` |
| Pairing fails | Ensure both device and PC have internet access |
| Lost connection | Run `.\adb connect` again (temporary disconnections are normal) |

### Step 2.4: Android Studio Configuration

1. **Run → Edit Configurations**
2. Select "app" debug configuration
3. Under "Deployment Target":
   - Choose "Open Select Deployment Target"
   - Select your wireless device (192.168.x.x:5555)
4. Click OK

## PHASE 3: CODE COMPILATION & WARNINGS CHECK

### Step 3.1: Clean Build

```
In Android Studio:
Build → Clean Project
Build → Rebuild Project
```

Expected output in "Build" window:
```
> Task :app:preBuild
> Task :app:preDebugBuild
> Task :app:compileDebugKotlin
> Task :app:compileDebugJava
...
> Task :app:assembleDebug

BUILD SUCCESSFUL in Xs
```

### Step 3.2: Check for Compilation Errors

1. View → Tool Windows → Build
2. Look for any errors (red X icons)
3. Common errors to check:
   - ❌ Missing imports? Check package names
   - ❌ Type mismatches? Verify function signatures
   - ❌ Accessibility violations? Check manifest exports
   - ❌ Permission issues? Verify AndroidManifest.xml

### Step 3.3: Run Android Lint

1. Analyze → Run Inspection by Name
2. Search: "Lint"
3. Select "Lint" → Click "OK"
4. Wait for analysis to complete
5. Fix any critical issues:
   - ❌ Deprecated API usage → Use newer alternatives
   - ❌ Missing permissions → Add to manifest
   - ❌ Unsafe casts → Add proper type checks
   - ❌ Thread safety issues → Use synchronized blocks

### Step 3.4: Verify Critical Components

| Component | Checklist |
|-----------|-----------|
| JarvisAccessibilityService | ✓ Service exported in manifest ✓ Permissions OK ✓ Intent filter present |
| KeepAlive | ✓ Service declared ✓ Foreground type set ✓ Notification channel created |
| OverlayService | ✓ TYPE_APPLICATION_OVERLAY permission ✓ Window manager configured |
| MacroDispatcher | ✓ All Z9Coords points valid ✓ Timeouts configured ✓ Error handling |
| BrainManager | ✓ API keys not hardcoded ✓ Retrofit setup OK ✓ Error handling |

## PHASE 4: UNIT TEST EXECUTION

### Step 4.1: View Test Files

```
app/src/test/kotlin/
├── com/jarvis/core/
│   ├── Z9CoordsTest.kt        ✓
│   └── SelfHealerTest.kt      ✓
└── com/jarvis/automation/
    └── AppLauncherTest.kt     ✓
```

### Step 4.2: Run Unit Tests

**Option A: From Android Studio**
```
Run → Edit Configurations
Create new "JUnit" configuration
Select app module → OK
Run → Run 'app tests' (or Ctrl+Alt+F10)
```

**Option B: From Command Line**
```powershell
cd [project-root]
.\gradlew test
```

### Step 4.3: Expected Test Results

```
Z9CoordsTest:
✓ testAllPointsAreWithinScreenBounds
✓ testCoordinatesAreNotNull
✓ testLockSwipeCoordinatesValid

AppLauncherTest:
✓ testLevenshteinDistance
✓ testFuzzyMatchingThreshold
✓ testAppPackageDiscovery

SelfHealerTest:
✓ testStallDetectionTimerInitialization
✓ testMacroExecutionTracking
✓ testErrorLogCreation
✓ testCrashRecoveryFlow

TEST SUCCESSFUL: 11 tests passed in Xs
```

### Step 4.4: Check Coverage

```
Run → Edit Configurations
Select "app tests" → Click coverage icon
Run → Run 'app tests' with coverage
```

Target: >80% coverage on critical modules
- Z9Coords: 100%
- SelfHealer: 85%+
- AppLauncher: 80%+

## PHASE 5: DEVICE TESTING

### Step 5.1: Install App

**Option A: From Android Studio**
```
Run → Run 'app' (or Ctrl+F5)
```
Watch progress in "Run" window. Installation may take 30-60 seconds.

**Option B: From Command Line**
```powershell
cd [project-root]
.\gradlew installDebug
```

**Verify Installation**
```powershell
adb shell pm list packages | findstr "jarvis"
# Should output: com.jarvis.assistant
```

### Step 5.2: Enable Accessibility Service

On device:
1. Open Settings
2. Accessibility
3. Voice Assistant (or "Jarvis Assistant")
4. Toggle ON
5. Click "Allow" for all permission prompts:
   - ✓ Modify system settings
   - ✓ Accessibility service
   - ✓ Contact access
   - ✓ Audio recording

### Step 5.3: Manual Testing Checklist

**Launch & Connectivity**
- [ ] App launches without crashing
- [ ] No error in logcat
- [ ] Accessibility Service shows "Connected"

**UI Elements**
- [ ] Cyan orb visible on screen (OverlayService)
- [ ] Orb has smooth breathing animation
- [ ] Can tap orb to activate

**Voice & Commands**
- [ ] Voice input recognized
- [ ] Can say "Open WhatsApp"
- [ ] Toast notifications appear
- [ ] HUD terminal shows logs

**Error Recovery**
- [ ] Force stop app (Settings → Apps → Jarvis → Force Stop)
- [ ] App auto-restarts
- [ ] KeepAlive service maintained
- [ ] No crash in logcat

### Step 5.4: WhatsApp Macro Test

1. Say: "Send WhatsApp message to [Contact Name]"
2. Verify sequence:
   - [ ] Device unlocks (swipe animation visible)
   - [ ] WhatsApp opens
   - [ ] Search bar visible
   - [ ] Contact found and tapped
   - [ ] Message input ready
   - [ ] (Test stops before sending for safety)

### Step 5.5: Error Scenario Testing

**Accessibility Service Disabled**
1. Settings → Accessibility → Toggle Jarvis OFF
2. Try voice command
3. Should show error message: "Accessibility service required"

**Missing Permissions**
1. Settings → Apps → Jarvis → Permissions
2. Turn off "Contacts" permission
3. Try contact macro
4. Should prompt: "Grant contacts permission"

**Network Disconnected**
1. Turn off WiFi
2. Try LLM command (if used)
3. Should fall back to cached response or show offline message

**Emergency Reset**
1. Start a macro and let it stall (>10 seconds)
2. SelfHealer detects timeout
3. Emergency reset triggers
4. Logs show: "Emergency reset executed"

## PHASE 6: LOGCAT MONITORING

### Step 6.1: View Real-Time Logs

**Option A: Android Studio**
```
View → Tool Windows → Logcat
```

**Option B: Command Line**
```powershell
adb logcat | findstr "Jarvis"
```

### Step 6.2: Filter for Critical Messages

```powershell
# Main service
adb logcat | findstr "JarvisAccessibilityService"

# Keep-alive
adb logcat | findstr "KeepAlive"

# Brain manager
adb logcat | findstr "BrainManager"

# Error recovery
adb logcat | findstr "SelfHealer"

# All errors
adb logcat | findstr "ERROR"
```

### Step 6.3: Expected Logs

**On App Start:**
```
I/JarvisAccessibilityService: Accessibility service connected
I/KeepAlive: KeepAlive service created
I/OverlayService: Overlay initialized
I/SelfHealer: SelfHealer initialized
```

**During Macro Execution:**
```
D/JarvisAccessibilityService: Safe click executed at 540, 330
D/MacroDispatcher: Contact search in progress
D/Z9Coords: Using WhatsApp coordinates
```

**No Errors Expected:**
```
❌ DON'T SEE: "Exception", "Error", "Permission denied"
❌ DON'T SEE: "Null pointer exception"
❌ DON'T SEE: "Service crashed"
```

### Step 6.4: Monitor Performance

```
View → Tool Windows → Profiler
```

Monitor during app idle and macro execution:
- **Memory:** Should stay < 200MB
- **CPU:** Should spike only during macros
- **Battery:** WakeLock hold < 10 minutes per cycle

## PHASE 7: GITHUB PR VALIDATION

### Step 7.1: Verify All Merges

Check all PRs are merged to current branch:
- ✓ PR #7: Z9Coords.kt merged
- ✓ PR #9: JarvisAccessibilityService.kt merged
- ✓ PR #10: KeepAlive.kt merged
- ✓ PR #11: MacroDispatcher.kt merged
- ✓ PR #12: OverlayService.kt merged

Verify in Android Studio:
```
Git → Branches → Local Branches
```
Should see all feature branches merged into main.

### Step 7.2: Resolve Merge Conflicts

If conflicts exist:
```powershell
git status  # See conflicted files
```

Android Studio can help:
```
VCS → Git → Resolve Conflicts
```

Or manually in text editor - keep both versions if needed.

### Step 7.3: Final Build

```powershell
cd [project-root]
.\gradlew clean build
```

Expected output:
```
> Task :app:compileDebugKotlin
> Task :app:compileDebugJava
...
BUILD SUCCESSFUL in XXs
```

## ACCEPTANCE CRITERIA CHECKLIST

- [ ] Project imports and syncs successfully in Android Studio
- [ ] Wireless ADB connection established and verified
- [ ] Clean build with zero compilation errors
- [ ] Zero critical Lint warnings
- [ ] All unit tests pass (>80% coverage)
- [ ] App installs on wireless device without errors
- [ ] Accessibility Service enables and shows "Connected"
- [ ] Cyan orb visible on screen (OverlayService working)
- [ ] Voice commands recognized and routed correctly
- [ ] WhatsApp macro executes all phases successfully
- [ ] Emergency error recovery works as expected
- [ ] No crashes in Logcat (all exceptions handled)
- [ ] Memory usage stays under 200MB
- [ ] All GitHub PRs merged to main branch
- [ ] Final APK builds successfully

## Quick Reference

### Command Cheat Sheet

```powershell
# ADB Connection
adb connect 192.168.x.x:5555
adb disconnect
adb devices
adb kill-server
adb start-server

# Build Commands
gradlew clean build
gradlew assembleDebug
gradlew installDebug
gradlew test
gradlew connectedAndroidTest

# Logcat
adb logcat
adb logcat | findstr "TAG"
adb logcat -c  # Clear logcat

# Package Management
adb shell pm list packages
adb uninstall com.jarvis.assistant
adb shell am force-stop com.jarvis.assistant
```

### Debug Tips

1. **Stuck on Gradle Sync?**
   - File → Invalidate Caches
   - Close and reopen project

2. **Tests failing?**
   - Build → Clean Project
   - Run → Edit Configurations
   - Check test path is correct

3. **App won't install?**
   - adb uninstall com.jarvis.assistant
   - gradlew clean installDebug

4. **Accessibility Service issues?**
   - Uninstall app completely
   - Restart device
   - Reinstall app
   - Re-enable service

5. **Wireless ADB keeps disconnecting?**
   - Check WiFi signal strength
   - Try moving closer to router
   - Reconnect: adb connect 192.168.x.x:5555

## Next Steps

After successful setup:
1. ✓ Review code in each module
2. ✓ Understand macro execution flow
3. ✓ Test with actual WhatsApp contacts
4. ✓ Configure LLM API keys in BrainManager
5. ✓ Create custom macros
6. ✓ Deploy to production device

Good luck! 🚀
