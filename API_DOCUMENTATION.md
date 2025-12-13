# Voice Control App - API Documentation

## Overview

Complete API documentation for the Voice Control Android application with detailed method signatures and usage examples.

---

## VoiceControlService

### Class Declaration
```kotlin
class VoiceControlService : AccessibilityService()
```

### Key Methods

#### onServiceConnected()
Called when the Accessibility Service is connected.
```kotlin
override fun onServiceConnected()
```
**Purpose:** Initialize all service components  
**Initializes:**
- Room database
- Speech recognizer
- Confirmation UI
- Contact manager
- Macro executor

#### startVoiceListening()
Start listening for voice input.
```kotlin
private fun startVoiceListening()
```
**Parameters:** None  
**Returns:** Unit  
**Throws:** Exception if SpeechRecognizer is null

#### processVoiceCommand(voiceInput: String)
Process a recognized voice command.
```kotlin
private fun processVoiceCommand(voiceInput: String)
```
**Parameters:**
- `voiceInput: String` - The recognized text

**Returns:** Unit  
**Process:**
1. Query database for matching macro
2. Show confirmation if match found
3. Execute or parse generic command

#### onAccessibilityEvent(event: AccessibilityEvent?)
Handle accessibility events.
```kotlin
override fun onAccessibilityEvent(event: AccessibilityEvent?)
```
**Parameters:**
- `event: AccessibilityEvent?` - The accessibility event

**Returns:** Unit

#### onInterrupt()
Called when the service is interrupted.
```kotlin
override fun onInterrupt()
```

---

## MacroExecutor

### Class Declaration
```kotlin
class MacroExecutor(
    private val context: Context,
    private val accessibilityService: AccessibilityService?
)
```

### Key Methods

#### executeAction()
Execute a confirmed action asynchronously.
```kotlin
suspend fun executeAction(
    actionType: String,
    targetApp: String,
    targetContact: String = "",
    messageText: String = ""
): Boolean
```

**Parameters:**
- `actionType: String` - Type of action (OPEN_APP, SEND_MESSAGE, etc.)
- `targetApp: String` - Target application package name
- `targetContact: String` - Contact name or number (optional)
- `messageText: String` - Message text (optional)

**Returns:** `Boolean` - True if execution successful

**Supported Action Types:**
```
"OPEN_APP"       - Launch an application
"SEND_MESSAGE"   - Send message via WhatsApp/Messenger/SMS
"OPEN_CONTACTS"  - Open contacts app
"SEND_EMAIL"     - Send email
```

**Example:**
```kotlin
val success = macroExecutor.executeAction(
    actionType = "OPEN_APP",
    targetApp = "com.whatsapp"
)

val messageSent = macroExecutor.executeAction(
    actionType = "SEND_MESSAGE",
    targetApp = "whatsapp",
    targetContact = "John",
    messageText = "Hello!"
)
```

#### openApp(packageName: String)
Launch an application.
```kotlin
private fun openApp(packageName: String): Boolean
```

**Parameters:**
- `packageName: String` - Package name of the app

**Returns:** `Boolean` - True if app opened successfully

**Example:**
```kotlin
openApp("com.whatsapp")
openApp("com.facebook.orca")
```

#### sendMessage()
Send a message via platform.
```kotlin
private fun sendMessage(
    platform: String,
    contact: String,
    message: String
): Boolean
```

**Platforms:**
- "whatsapp"
- "messenger"
- "sms"

**Example:**
```kotlin
sendMessage("whatsapp", "+1234567890", "Hello from voice control!")
sendMessage("sms", "5551234567", "Test message")
```

#### performTextInput(text: String)
Input text via Accessibility Service.
```kotlin
fun performTextInput(text: String): Boolean
```

**Parameters:**
- `text: String` - Text to input

**Returns:** `Boolean` - True if text input successful

**Example:**
```kotlin
if (macroExecutor.performTextInput("Your message here")) {
    Log.d(tag, "Text input successful")
}
```

#### performClick(nodeDescription: String)
Click a UI element via Accessibility.
```kotlin
fun performClick(nodeDescription: String): Boolean
```

**Parameters:**
- `nodeDescription: String` - Description of element to click

**Returns:** `Boolean` - True if click successful

---

## ConfirmationUI

### Class Declaration
```kotlin
class ConfirmationUI(private val context: Context)
```

### Key Methods

#### showConfirmation()
Show a custom confirmation dialog.
```kotlin
fun showConfirmation(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit = {}
)
```

**Parameters:**
- `title: String` - Dialog title
- `message: String` - Dialog message
- `onConfirm: () -> Unit` - Callback when confirmed
- `onCancel: () -> Unit` - Callback when cancelled (optional)

**Returns:** Unit

**Example:**
```kotlin
confirmationUI.showConfirmation(
    title = "Send WhatsApp Message",
    message = "Send 'Hello' to John?",
    onConfirm = {
        Log.d(tag, "User confirmed")
        macroExecutor.executeAction(...)
    },
    onCancel = {
        Log.d(tag, "User cancelled")
    }
)
```

#### showActionConfirmation()
Show an action-specific confirmation.
```kotlin
fun showActionConfirmation(
    actionType: String,
    targetApp: String,
    onConfirm: () -> Unit = {},
    onCancel: () -> Unit = {}
)
```

**Parameters:**
- `actionType: String` - Type of action
- `targetApp: String` - Target application
- `onConfirm: () -> Unit` - Confirmation callback
- `onCancel: () -> Unit` - Cancellation callback

**Returns:** Unit

**Example:**
```kotlin
confirmationUI.showActionConfirmation(
    actionType = "OPEN_APP",
    targetApp = "com.whatsapp",
    onConfirm = { macroExecutor.executeAction("OPEN_APP", "com.whatsapp") }
)
```

#### dismissIfShowing()
Close the confirmation dialog if visible.
```kotlin
fun dismissIfShowing()
```

**Returns:** Unit

---

## ContactManager

### Class Declaration
```kotlin
class ContactManager(private val context: Context)
```

### Data Class
```kotlin
data class Contact(
    val id: String,
    val name: String,
    val phoneNumber: String,
    val email: String = ""
)
```

### Key Methods

#### getContactByName(name: String)
Find a contact by name.
```kotlin
fun getContactByName(name: String): Contact?
```

**Parameters:**
- `name: String` - Contact name to search

**Returns:** `Contact?` - Contact object or null if not found

**Example:**
```kotlin
val contact = contactManager.getContactByName("John")
if (contact != null) {
    Log.d(tag, "Found: ${contact.name} - ${contact.phoneNumber}")
}
```

#### getAllContacts()
Get all device contacts.
```kotlin
fun getAllContacts(): List<Contact>
```

**Returns:** `List<Contact>` - List of all contacts

**Example:**
```kotlin
val allContacts = contactManager.getAllContacts()
allContacts.forEach { contact ->
    Log.d(tag, "${contact.name}: ${contact.phoneNumber}")
}
```

#### findSimilarContact(query: String)
Fuzzy search for a contact.
```kotlin
fun findSimilarContact(query: String): Contact?
```

**Parameters:**
- `query: String` - Search query

**Returns:** `Contact?` - Best matching contact or null

**Example:**
```kotlin
val contact = contactManager.findSimilarContact("john")
```

---

## AppDatabase

### Class Declaration
```kotlin
@Database(
    entities = [VoiceMacro::class, ActionHistory::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase()
```

### Data Classes

#### VoiceMacro
```kotlin
@Entity(tableName = "voice_macros")
data class VoiceMacro(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val voiceCommand: String,
    val actionType: String,
    val targetApp: String,
    val targetContact: String = "",
    val messageText: String = "",
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)
```

#### ActionHistory
```kotlin
@Entity(tableName = "action_history")
data class ActionHistory(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val voiceCommand: String,
    val actionType: String,
    val status: String,
    val timestamp: Long = System.currentTimeMillis(),
    val details: String = ""
)
```

### DAO Methods

#### VoiceMacroDao

```kotlin
@Insert
suspend fun insertMacro(macro: VoiceMacro)

@Delete
suspend fun deleteMacro(macro: VoiceMacro)

@Query("SELECT * FROM voice_macros WHERE isEnabled = 1 ORDER BY voiceCommand ASC")
suspend fun getAllEnabledMacros(): List<VoiceMacro>

@Query("SELECT * FROM voice_macros WHERE voiceCommand LIKE :command LIMIT 1")
suspend fun getMacroByCommand(command: String): VoiceMacro?

@Query("UPDATE voice_macros SET isEnabled = :isEnabled WHERE id = :id")
suspend fun updateMacroStatus(id: Int, isEnabled: Boolean)
```

#### ActionHistoryDao

```kotlin
@Insert
suspend fun insertAction(action: ActionHistory)

@Query("SELECT * FROM action_history ORDER BY timestamp DESC LIMIT 50")
suspend fun getRecentActions(): List<ActionHistory>

@Query("DELETE FROM action_history WHERE timestamp < :olderThanTimestamp")
suspend fun deleteOldActions(olderThanTimestamp: Long)
```

### Database Access
```kotlin
// Get DAOs
val macroDao = database.voiceMacroDao()
val historyDao = database.actionHistoryDao()

// Example usage in coroutine
lifecycleScope.launch {
    val macros = macroDao.getAllEnabledMacros()
    val history = historyDao.getRecentActions()
}
```

---

## MainActivity

### Key Methods

#### onCreate(savedInstanceState: Bundle?)
Activity initialization.
```kotlin
override fun onCreate(savedInstanceState: Bundle?)
```

**Initializes:**
- Database
- Permissions
- UI layout
- Service status

#### onResume()
Called when activity becomes visible.
```kotlin
override fun onResume()
```

**Updates:**
- Service status display

#### isAccessibilityServiceEnabled()
Check if service is enabled.
```kotlin
private fun isAccessibilityServiceEnabled(): Boolean
```

**Returns:** `Boolean` - True if service enabled

#### openAccessibilitySettings()
Open Android Accessibility Settings.
```kotlin
private fun openAccessibilitySettings()
```

#### showActionLogs()
Display recent action history.
```kotlin
private fun showActionLogs()
```

---

## Initialization Example

```kotlin
// In MainActivity
class MainActivity : AppCompatActivity() {
    private lateinit var database: AppDatabase
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Initialize database
        database = Room.databaseBuilder(
            this,
            AppDatabase::class.java,
            AppDatabase.DATABASE_NAME
        ).build()
        
        // Create default macros
        lifecycleScope.launch {
            val defaultMacros = listOf(
                VoiceMacro(
                    voiceCommand = "open whatsapp",
                    actionType = "OPEN_APP",
                    targetApp = "com.whatsapp"
                )
            )
            
            defaultMacros.forEach { macro ->
                database.voiceMacroDao().insertMacro(macro)
            }
        }
    }
}
```

---

## Usage Patterns

### Voice Command to Action Flow
```kotlin
// 1. Voice recognized in VoiceControlService
val voiceInput = "open whatsapp"

// 2. Process command
val macro = database.voiceMacroDao()
    .getMacroByCommand("%$voiceInput%")

// 3. Show confirmation
confirmationUI.showActionConfirmation(
    macro.actionType,
    macro.targetApp,
    onConfirm = { executeAction(macro) }
)

// 4. Execute confirmed action
suspend fun executeAction(macro: VoiceMacro) {
    val success = macroExecutor.executeAction(
        macro.actionType,
        macro.targetApp,
        macro.targetContact,
        macro.messageText
    )
    
    // 5. Log result
    database.actionHistoryDao().insertAction(
        ActionHistory(
            voiceCommand = macro.voiceCommand,
            actionType = macro.actionType,
            status = if (success) "EXECUTED" else "FAILED"
        )
    )
}
```

### Permission Handling
```kotlin
if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
    if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
        != PackageManager.PERMISSION_GRANTED) {
        requestPermissions(
            arrayOf(android.Manifest.permission.RECORD_AUDIO),
            PERMISSION_REQUEST_CODE
        )
    }
}
```

---

## Error Handling

All methods include try-catch blocks and logging:

```kotlin
try {
    val result = macroExecutor.executeAction(...)
    if (result) {
        Log.d(tag, "Action executed successfully")
    } else {
        Log.w(tag, "Action execution failed")
    }
} catch (e: Exception) {
    Log.e(tag, "Error executing action", e)
}
```

---

## Thread Safety

- All database operations use **Coroutines** with **Dispatchers**
- Main thread UI updates use **Dispatchers.Main**
- Background work uses **Dispatchers.Default**
- Database queries use suspend functions

---

## Constants

```kotlin
// Database
const val DATABASE_NAME = "voice_control_db"

// Logging
private val tag = "VoiceControlService"

// Timeouts
const val ACCESSIBILITY_SERVICE_TIMEOUT = 5000L
```

---

## Version Information

- **API Level:** 26 - 34
- **Kotlin Version:** 1.9.10
- **Room Version:** 2.6.1
- **Coroutines Version:** 1.7.3

---

*API Documentation v1.0*
