# JARVIS V55 - Usage Examples

This document provides comprehensive examples of how to use JARVIS V55 voice assistant.

## Table of Contents
1. [WhatsApp Commands](#whatsapp-commands)
2. [Messenger Commands](#messenger-commands)
3. [Instagram Commands](#instagram-commands)
4. [Phone Call Commands](#phone-call-commands)
5. [System Commands](#system-commands)
6. [App Control Commands](#app-control-commands)
7. [Search Commands](#search-commands)

---

## WhatsApp Commands

### Open WhatsApp Chat with Contact

**Pattern Variations:**
```
"open nafis chat in whatsapp"
"open nafis in whatsapp"
"whatsapp nafis"
"whatsapp chat with nafis"
"wa nafis"
"send message to nafis on whatsapp"
"message nafis on whatsapp"
```

**What Happens:**
- Searches for "nafis" in contacts.json
- Retrieves WhatsApp number (or falls back to phone number)
- Opens WhatsApp app directly to chat with that contact
- Uses Android intent: `am start -a android.intent.action.VIEW -d 'https://wa.me/XXXXXXXXXX' com.whatsapp`

**Requirements:**
- Contact must exist in contacts.json
- Contact must have "whatsapp" or "phone" field
- WhatsApp app must be installed

---

## Messenger Commands

### Open Messenger Chat with Contact

**Pattern Variations:**
```
"send message to sara on messenger"
"messenger sara"
"messenger chat with sara"
"open sara chat in messenger"
"fb sara"
"facebook message sara"
```

**What Happens:**
- Searches for "sara" in contacts.json
- Retrieves Messenger ID (Facebook user ID)
- Opens Messenger app directly to chat with that contact
- Uses Android intent: `am start -a android.intent.action.VIEW -d 'fb-messenger://user/FBID' com.facebook.orca`

**Requirements:**
- Contact must exist in contacts.json
- Contact must have "messenger" field with Facebook user ID
- Messenger app must be installed

**Finding Facebook ID:**
1. Go to facebook.com/your-friend-profile
2. Check the URL for numeric ID
3. Or use: facebook.com/app_scoped_user_id/NUMERIC_ID/
4. Add the numeric ID to contacts.json

---

## Instagram Commands

### Open Instagram Profile

**Pattern Variations:**
```
"open jamal profile on instagram"
"instagram jamal"
"ig jamal"
"check jamal on instagram"
"follow jamal on instagram"
```

**What Happens:**
- Searches for "jamal" in contacts.json
- Retrieves Instagram handle
- Opens Instagram app to that profile
- Uses Android intent: `am start -a android.intent.action.VIEW -d 'https://instagram.com/handle' com.instagram.android`

**Requirements:**
- Contact must exist in contacts.json
- Contact must have "instagram" field with handle
- Instagram app must be installed

---

## Phone Call Commands

### Make a Phone Call

**Pattern Variations:**
```
"call ahmed"
"phone ahmed"
"dial ahmed"
```

**What Happens:**
- Searches for "ahmed" in contacts.json
- Retrieves phone number
- Initiates phone call via dialer
- Uses Android intent: `am start -a android.intent.action.CALL -d 'tel:+XXXXXXXXXX'`

**Requirements:**
- Contact must exist in contacts.json
- Contact must have "phone" field
- Phone/Dialer app must have CALL permission

**Note:** First time may request permission to make calls

---

## System Commands

### Time Query

**Commands:**
```
"what time is it"
"tell me the time"
"current time"
"what's the time"
```

**Response:** Current time in 12-hour format (e.g., "03:45 PM")

---

### Date Query

**Commands:**
```
"what's the date"
"what's today's date"
"tell me the date"
"what day is it"
```

**Response:** Current date (e.g., "December 10, 2025")

---

### Battery Status

**Commands:**
```
"check battery"
"battery status"
"how much battery"
"battery level"
```

**Response:** Battery percentage and charging status

**Requirements:** Termux:API installed (`pkg install termux-api`)

---

### Volume Control

**Increase Volume:**
```
"volume up"
"increase volume"
"louder"
```

**Decrease Volume:**
```
"volume down"
"decrease volume"
"quieter"
```

**Mute:**
```
"mute volume"
"mute"
"silent"
```

---

### Brightness Control

**Increase Brightness:**
```
"increase brightness"
"brightness up"
"brighter"
```

**Decrease Brightness:**
```
"decrease brightness"
"brightness down"
"dimmer"
```

---

## App Control Commands

### Open Apps

**WhatsApp:**
```
"open whatsapp"
```

**Messenger:**
```
"open messenger"
"open facebook messenger"
```

**Instagram:**
```
"open instagram"
```

**Browser:**
```
"open browser"
"open chrome"
```

---

## Search Commands

### Google Search

**Pattern:**
```
"search for termux commands"
"google termux commands"
"search termux installation"
```

**What Happens:**
- Extracts search query
- Opens browser with Google search results
- Uses Android intent with Google search URL

---

## Advanced Features

### Fuzzy Contact Matching

JARVIS uses intelligent matching to find contacts even with typos or partial names:

**Examples:**
- "sara" matches both "Sara" and "Sarah"
- "naf" matches "Nafis"
- "ahm" matches "Ahmed"
- "jam" matches "Jamal"

**Matching Priority:**
1. Exact match (case-insensitive)
2. Partial match (contains or is contained)
3. Fuzzy match (similarity score > 0.7)

---

### Multiple Phone Numbers per Contact

A contact can have different numbers for different purposes:

```json
{
  "John Doe": {
    "phone": "+8801712345678",        // Primary phone (for calls)
    "whatsapp": "+1234567890",        // Different WhatsApp number
    "messenger": "100001234567890",   // Facebook ID
    "instagram": "john.doe.official"  // Instagram handle
  }
}
```

Commands automatically use the appropriate field:
- `"call john"` → uses `phone`
- `"whatsapp john"` → uses `whatsapp` (falls back to `phone` if missing)
- `"messenger john"` → uses `messenger`
- `"instagram john"` → uses `instagram`

---

### Fallback Behavior

**WhatsApp without dedicated number:**
```json
{
  "Alice": {
    "phone": "+8801712345678"
    // No "whatsapp" field
  }
}
```
Command: `"whatsapp alice"` → Uses `phone` field as fallback

**Missing field error:**
```json
{
  "Bob": {
    "phone": "+8801712345678"
    // No "messenger" field
  }
}
```
Command: `"messenger bob"` → Error: "No Messenger ID for 'Bob'"

---

## Error Messages

### Contact Not Found
**Command:** `"whatsapp unknown"`  
**Response:** `"Contact 'unknown' not found in contacts"`

### Missing Field
**Command:** `"messenger ahmed"` (Ahmed has no messenger field)  
**Response:** `"No Messenger ID for 'Ahmed'"`

### Invalid Command
**Command:** `"random gibberish"`  
**Response:** `"Command not recognized"`

### Timeout
**Response:** `"Command timed out after 10s"`

---

## Contact Setup Examples

### Minimal Contact (Phone Only)
```json
{
  "Jane": {
    "phone": "+8801712345678"
  }
}
```
**Supported:** Calls, WhatsApp (fallback)  
**Not Supported:** Messenger, Instagram

### Complete Contact (All Fields)
```json
{
  "John Smith": {
    "phone": "+8801712345678",
    "whatsapp": "+1234567890",
    "messenger": "100001234567890",
    "instagram": "johnsmith"
  }
}
```
**Supported:** All features (Calls, WhatsApp, Messenger, Instagram)

### Social Media Only
```json
{
  "InfluencerName": {
    "instagram": "influencer.handle",
    "messenger": "100009999999999"
  }
}
```
**Supported:** Messenger, Instagram  
**Not Supported:** Calls, WhatsApp

---

## Tips & Tricks

### 1. Voice Recognition Accuracy
- Speak clearly and naturally
- Use contact names as stored in contacts.json
- If recognition fails, try typing the command

### 2. Adding New Contacts
1. Edit `contacts.json`
2. Add contact with required fields
3. Click "Reload Contacts" in UI
4. Try the command

### 3. Testing Commands
- Use the text input box to test commands before voice
- Check the status box for detailed error messages
- Review logs with `python app.py` (shows command execution)

### 4. Country Codes
- Always use international format: `+CountryCode + Number`
- Examples:
  - Bangladesh: `+8801712345678`
  - USA: `+11234567890`
  - UK: `+441234567890`

### 5. Facebook ID Finder
To find Facebook/Messenger ID:
1. Visit friend's Facebook profile
2. Right-click → "View Page Source"
3. Search for `"userID":"` or `"entity_id":"`
4. Copy the numeric ID
5. Add to contacts.json as "messenger" field

### 6. Instagram Handle
- Use username without `@`
- Example: For `@john.doe`, use `"john.doe"`

---

## Troubleshooting

### WhatsApp Opens But Wrong Chat
**Cause:** Incorrect phone number in contacts.json  
**Fix:** Verify and update the "whatsapp" or "phone" field

### Messenger Not Opening
**Cause:** Invalid Facebook ID  
**Fix:** Double-check the numeric Facebook ID (must be all digits)

### "Command not recognized"
**Cause:** Pattern doesn't match any known command  
**Fix:** Use one of the example patterns above or check spelling

### Voice Recognition Not Available
**Cause:** Browser doesn't support Web Speech API  
**Fix:** Use Chrome or Edge browser, or type commands manually

### Termux Commands Failing
**Cause:** Termux:API not installed  
**Fix:** 
1. Install Termux:API app from F-Droid
2. Run: `pkg install termux-api`
3. Grant necessary permissions

---

## API Usage (For Developers)

### Send Command via API
```bash
curl -X POST http://localhost:5000/api/command \
  -H "Content-Type: application/json" \
  -d '{"command":"whatsapp nafis"}'
```

### Search Contact
```bash
curl http://localhost:5000/api/contacts/search?name=nafis
```

### Get All Contacts
```bash
curl http://localhost:5000/api/contacts
```

### Reload Contacts
```bash
curl -X POST http://localhost:5000/api/reload-contacts
```

---

## Integration with Other Apps

JARVIS can be extended to support other apps by adding new intent handlers in `app.py`:

```python
def open_custom_app(contact_name):
    found_name, contact_info, custom_id = contact_search(contact_name, field='custom_app_id')
    if not found_name or not custom_id:
        return False, "Contact not found or missing custom_app_id"
    
    intent_cmd = f"am start -n com.custom.app/.MainActivity -d 'custom://user/{custom_id}'"
    success, _, error = execute_shell_command(intent_cmd)
    return success, f"Opened custom app for {found_name}" if success else f"Failed: {error}"
```

Then add pattern to `extract_intent_and_target()` and handle in `process_contact_command()`.

---

## Example Workflow

### Morning Routine
1. `"what time is it"` → Check time
2. `"check battery"` → Check battery status
3. `"whatsapp john"` → Send good morning message
4. `"search for today's news"` → Browse news

### Quick Contact
1. Voice button → Start listening
2. Say: `"messenger sara"`
3. JARVIS opens Messenger chat with Sara
4. Type and send message
5. Done!

---

## Conclusion

JARVIS V55 provides a powerful, hands-free way to control your phone and communicate with contacts. With intelligent contact matching, direct app integration, and robust error handling, it's optimized for the Termux environment.

For more information, see [README.md](README.md) or check the source code in `app.py`.
