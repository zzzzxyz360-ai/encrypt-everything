# Android Studio Setup & Build Verification Checklist

Complete this checklist to verify the project is fully set up and ready for development.

## PROJECT STRUCTURE VERIFICATION

### Root Level Files
- [ ] `build.gradle.kts` - Root gradle build file
- [ ] `settings.gradle.kts` - Project settings with app module
- [ ] `gradle.properties` - Gradle configuration
- [ ] `.gitignore` - Git ignore rules
- [ ] `README.md` - Project documentation
- [ ] `SETUP.md` - Setup instructions
- [ ] `VERIFICATION_CHECKLIST.md` - This file

### App Module Structure
- [ ] `app/build.gradle.kts` - App-level build configuration
- [ ] `app/proguard-rules.pro` - ProGuard rules
- [ ] `app/src/main/AndroidManifest.xml` - Android manifest

### Kotlin Source Files (7 Total)
#### Core Modules
- [ ] `app/src/main/kotlin/com/jarvis/core/Z9Coords.kt` - Screen coordinates
- [ ] `app/src/main/kotlin/com/jarvis/core/JarvisAccessibilityService.kt` - Accessibility service
- [ ] `app/src/main/kotlin/com/jarvis/core/KeepAlive.kt` - Battery management service
- [ ] `app/src/main/kotlin/com/jarvis/core/SelfHealer.kt` - Error recovery

#### Automation Modules
- [ ] `app/src/main/kotlin/com/jarvis/automation/MacroDispatcher.kt` - WhatsApp macro
- [ ] `app/src/main/kotlin/com/jarvis/automation/AppLauncher.kt` - App launcher

#### UI Modules
- [ ] `app/src/main/kotlin/com/jarvis/ui/OverlayService.kt` - Visual overlay

#### Brain Modules
- [ ] `app/src/main/kotlin/com/jarvis/brain/BrainManager.kt` - LLM router

#### Main Activity
- [ ] `app/src/main/kotlin/com/jarvis/assistant/MainActivity.kt` - Main activity

#### Receivers
- [ ] `app/src/main/kotlin/com/jarvis/assistant/receivers/BootCompletedReceiver.kt`
- [ ] `app/src/main/kotlin/com/jarvis/assistant/receivers/PackageReplacedReceiver.kt`

### Resource Files
#### Layouts
- [ ] `app/src/main/res/layout/activity_main.xml` - Main activity layout

#### Values
- [ ] `app/src/main/res/values/strings.xml` - String resources
- [ ] `app/src/main/res/values/colors.xml` - Color resources
- [ ] `app/src/main/res/values/styles.xml` - Style definitions
- [ ] `app/src/main/res/values/attrs.xml` - Custom attributes

#### XML
- [ ] `app/src/main/res/xml/accessibility_service_config.xml` - A11y config

### Test Files (3 Total)
- [ ] `app/src/test/kotlin/com/jarvis/core/Z9CoordsTest.kt`
- [ ] `app/src/test/kotlin/com/jarvis/core/SelfHealerTest.kt`
- [ ] `app/src/test/kotlin/com/jarvis/automation/AppLauncherTest.kt`

## BUILD VERIFICATION

### Gradle Sync
- [ ] Project imports in Android Studio without errors
- [ ] Gradle sync completes (no timeout)
- [ ] All dependencies resolve successfully
- [ ] gradle/wrapper/gradle-wrapper.jar is downloaded

### Build Success
- [ ] `./gradlew clean build` completes successfully
- [ ] No compilation errors in Kotlin files
- [ ] No compilation errors in Java files
- [ ] No resource compilation errors
- [ ] APK is generated: `app/build/outputs/apk/debug/app-debug.apk`

### Android Lint
- [ ] Run Lint inspection on whole project
- [ ] No critical issues reported
- [ ] No error-level warnings
- [ ] Warning-level issues documented

## MANIFEST VERIFICATION

### Permissions (12 Total)
- [ ] INTERNET
- [ ] WAKE_LOCK
- [ ] SYSTEM_ALERT_WINDOW
- [ ] REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
- [ ] SCHEDULE_EXACT_ALARM
- [ ] RECORD_AUDIO
- [ ] READ_CONTACTS
- [ ] GET_ACCOUNTS
- [ ] ACCESS_FINE_LOCATION
- [ ] MODIFY_AUDIO_SETTINGS
- [ ] RECEIVE_BOOT_COMPLETED
- [ ] FOREGROUND_SERVICE
- [ ] POST_NOTIFICATIONS

### SDK Configuration
- [ ] minSdkVersion = 26
- [ ] targetSdkVersion = 34
- [ ] Package name = com.jarvis.assistant

### Application Components

#### Activities
- [ ] MainActivity declared
- [ ] Exported = true
- [ ] MAIN + LAUNCHER intent filter

#### Services
- [ ] JarvisAccessibilityService
  - [ ] Full package name: com.jarvis.core.JarvisAccessibilityService
  - [ ] Exported = true
  - [ ] Permission: BIND_ACCESSIBILITY_SERVICE
  - [ ] Intent filter: android.accessibilityservice.AccessibilityService
  - [ ] Meta-data: android.accessibilityservice
- [ ] KeepAlive
  - [ ] Full package name: com.jarvis.core.KeepAlive
  - [ ] Foreground service type: mediaPlayback
- [ ] OverlayService
  - [ ] Full package name: com.jarvis.ui.OverlayService

#### Receivers
- [ ] BootCompletedReceiver
  - [ ] Full package name: com.jarvis.assistant.receivers.BootCompletedReceiver
  - [ ] Intent filter: android.intent.action.BOOT_COMPLETED
  - [ ] Exported = true
- [ ] PackageReplacedReceiver
  - [ ] Full package name: com.jarvis.assistant.receivers.PackageReplacedReceiver
  - [ ] Intent filter: android.intent.action.MY_PACKAGE_REPLACED
  - [ ] Exported = true

## DEPENDENCIES VERIFICATION

### AndroidX Libraries
- [ ] androidx.core:core-ktx (1.12.0+)
- [ ] androidx.appcompat:appcompat (1.6.1+)
- [ ] androidx.activity:activity-ktx (1.8.1+)
- [ ] androidx.fragment:fragment-ktx (1.6.2+)
- [ ] androidx.lifecycle:lifecycle-runtime-ktx (2.6.2+)
- [ ] androidx.lifecycle:lifecycle-service (2.6.2+)
- [ ] androidx.room:room-runtime (2.6.1+)
- [ ] androidx.room:room-ktx (2.6.1+)

### Google Libraries
- [ ] com.google.android.material:material (1.11.0+)
- [ ] com.google.auth:google-auth-library-oauth2-http (1.11.0+)
- [ ] com.google.code.gson:gson (2.10.1+)

### Network Libraries
- [ ] com.squareup.retrofit2:retrofit (2.9.0+)
- [ ] com.squareup.retrofit2:converter-gson (2.9.0+)
- [ ] com.squareup.okhttp3:okhttp (4.11.0+)
- [ ] com.squareup.okhttp3:logging-interceptor (4.11.0+)

### Kotlin Libraries
- [ ] org.jetbrains.kotlinx:kotlinx-coroutines-core (1.7.3+)
- [ ] org.jetbrains.kotlinx:kotlinx-coroutines-android (1.7.3+)

### Testing Libraries
- [ ] junit:junit (4.13.2+)
- [ ] org.mockito.kotlin:mockito-kotlin (5.1.0+)
- [ ] org.mockito:mockito-core (5.6.1+)
- [ ] androidx.test:core (1.5.1+)
- [ ] androidx.test.ext:junit (1.1.5+)
- [ ] androidx.test.espresso:espresso-core (3.5.1+)

## UNIT TESTS VERIFICATION

### Test Execution
- [ ] Z9CoordsTest runs successfully
  - [ ] testAllPointsAreWithinScreenBounds passes
  - [ ] testCoordinatesAreNotNull passes
  - [ ] testLockSwipeCoordinatesValid passes
- [ ] AppLauncherTest runs successfully
  - [ ] testLevenshteinDistance passes
  - [ ] testFuzzyMatchingThreshold passes
  - [ ] testAppPackageDiscovery passes
- [ ] SelfHealerTest runs successfully
  - [ ] testStallDetectionTimerInitialization passes
  - [ ] testMacroExecutionTracking passes
  - [ ] testErrorLogCreation passes
  - [ ] testCrashRecoveryFlow passes

### Test Coverage
- [ ] Total tests: 11
- [ ] All tests pass
- [ ] Coverage > 80% on critical modules:
  - [ ] Z9Coords.kt: 100%
  - [ ] SelfHealer.kt: 85%+
  - [ ] AppLauncher.kt: 80%+

## CODE QUALITY VERIFICATION

### Kotlin Code
- [ ] No unresolved symbols
- [ ] All imports are used
- [ ] No deprecated API usage
- [ ] Proper null safety (no !! operator without reason)
- [ ] Consistent naming conventions
- [ ] No unused variables or functions

### Package Structure
- [ ] com.jarvis.assistant - Main package
- [ ] com.jarvis.assistant.receivers - Broadcast receivers
- [ ] com.jarvis.core - Core modules
- [ ] com.jarvis.automation - Automation modules
- [ ] com.jarvis.ui - UI modules
- [ ] com.jarvis.brain - AI modules

### Documentation
- [ ] Each module has JavaDoc comments
- [ ] Complex functions have comments
- [ ] README.md explains project structure
- [ ] SETUP.md has step-by-step instructions

## GRADLE CONFIGURATION VERIFICATION

### Build Features
- [ ] Java 11 compatibility
- [ ] Kotlin 1.9.10
- [ ] Android Gradle Plugin 8.1.0
- [ ] Gradle 8.1

### Build Types
- [ ] Debug build configured
- [ ] Release build configured
- [ ] Signing configuration (if needed)

### ProGuard/R8
- [ ] proguard-rules.pro created
- [ ] Jarvis package rules configured
- [ ] Room database rules configured
- [ ] Retrofit rules configured
- [ ] Google Auth rules configured

## WIRELESS DEBUGGING SETUP

### Device Prerequisites
- [ ] iQOO Z9 5G device available
- [ ] USB cable available
- [ ] Device on same WiFi as development machine

### ADB Setup
- [ ] Developer Mode enabled (Build Number tapped 7 times)
- [ ] USB Debugging enabled
- [ ] Wireless Debugging enabled
- [ ] Device IP address noted (e.g., 192.168.x.x)
- [ ] Port number noted (usually 5555)

### Connection Verification
- [ ] `adb connect 192.168.x.x:5555` successful
- [ ] `adb devices` shows device as "device" (not "offline")
- [ ] Can access device shell: `adb shell`

## APK INSTALLATION VERIFICATION

### Installation
- [ ] `./gradlew installDebug` completes successfully
- [ ] App appears in device app drawer
- [ ] App icon visible
- [ ] App version shows correctly

### Runtime Verification
- [ ] App launches without crashing
- [ ] No error in logcat on launch
- [ ] MainActivity displays correctly
- [ ] Can navigate back from app

### Permissions
- [ ] All required permissions listed in manifest
- [ ] Runtime permissions can be granted
- [ ] App handles permission denials gracefully

## ACCESSIBILITY SERVICE VERIFICATION

### Service Declaration
- [ ] Service declared in manifest
- [ ] Service package name correct: com.jarvis.core.JarvisAccessibilityService
- [ ] Exported = true
- [ ] Intent filter configured
- [ ] Meta-data points to correct config XML

### Service Configuration
- [ ] accessibility_service_config.xml exists
- [ ] canPerformGestures = true
- [ ] canRetrieveWindowContent = true
- [ ] Correct event types specified
- [ ] Description string configured

### Runtime Behavior
- [ ] Service appears in Accessibility settings
- [ ] Can be enabled by user
- [ ] "Connected" status shows when enabled
- [ ] Service logs appear in Logcat

## RESOURCE FILES VERIFICATION

### String Resources
- [ ] app_name = "Jarvis Assistant"
- [ ] accessibility_service_description defined
- [ ] All referenced strings defined

### Color Resources
- [ ] primary colors defined
- [ ] cyan_orb color defined (#00BCD4)
- [ ] overlay background color defined

### Style Resources
- [ ] Theme.JarvisAssistant defined
- [ ] Inherits from Theme.AppCompat
- [ ] Colors properly applied

### Layout Resources
- [ ] activity_main.xml valid XML
- [ ] Layout can be previewed
- [ ] All views have meaningful IDs

## FINAL CHECKLIST

### Code Quality
- [ ] No compiler warnings
- [ ] No Lint errors
- [ ] All imports organized
- [ ] Consistent code style
- [ ] Proper error handling
- [ ] Logging implemented

### Documentation
- [ ] README.md complete
- [ ] SETUP.md comprehensive
- [ ] Code comments where needed
- [ ] Function documentation included

### Testing
- [ ] Unit tests created (3 files)
- [ ] All tests passing
- [ ] Coverage > 80%
- [ ] Edge cases covered

### Git Status
- [ ] All changes committed
- [ ] Working directory clean
- [ ] On correct branch: chore/android-wireless-adb-setup-build-tests
- [ ] No uncommitted changes

## BUILD SUCCESS INDICATORS

✓ Gradle Sync Successful
```
Gradle sync finished in Xs
```

✓ Compilation Successful
```
BUILD SUCCESSFUL in XXs
```

✓ All Tests Passing
```
11 tests completed in Xs
```

✓ No Critical Lint Issues
```
Lint inspection completed with 0 errors
```

✓ Device Ready
```
adb devices
192.168.x.x:5555       device
```

## Sign-Off

- [ ] All items above verified
- [ ] Ready for wireless debugging setup
- [ ] Ready for installation on device
- [ ] Ready for manual testing
- [ ] Documentation reviewed

**Date Verified:** _______________

**Verified By:** _______________

---

## Troubleshooting Guide

If any item fails, see SETUP.md troubleshooting section or README.md for guidance.

**Critical Issues:**
1. Gradle sync fails → Check internet, invalidate caches
2. Compilation errors → Check imports, verify Kotlin version
3. ADB won't connect → Try USB method, check WiFi network
4. Tests fail → Clean build, check test configuration
5. Lint errors → Run Android Lint, fix reported issues

For detailed help, refer to SETUP.md Phase 3 and Phase 6.
