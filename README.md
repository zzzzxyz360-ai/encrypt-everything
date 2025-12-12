# JARVIS V55 - Termux Voice Assistant

A Flask-based voice assistant optimized for Termux with advanced contact management and direct app integration for WhatsApp, Messenger, and Instagram.

## Features

### 🎯 Core Capabilities
- **Voice Recognition**: Web-based speech recognition for hands-free control
- **Smart Contact Management**: Load contacts from JSON with fuzzy matching
- **Direct App Integration**: Native Android intents for WhatsApp, Messenger, Instagram
- **Phone Calls**: Initiate calls directly from voice commands
- **System Control**: Battery status, volume, brightness, and more
- **Robust Execution**: Retry logic and timeout handling for reliable command execution

### 📱 Contact-Based Commands

#### WhatsApp
- "open nafis chat in whatsapp"
- "whatsapp jamal"
- "send message to sara on whatsapp"
- "wa ahmed"

#### Messenger
- "send message to sara on messenger"
- "messenger chat with ahmed"
- "fb message nafis"

#### Instagram
- "open jamal profile on instagram"
- "instagram sara"
- "check ahmed on ig"

#### Phone Calls
- "call ahmed"
- "phone nafis"
- "dial sara"

### 🔧 System Commands
- **Time**: "what time is it"
- **Date**: "what's the date today"
- **Battery**: "check battery"
- **Volume**: "volume up", "volume down", "mute volume"
- **Brightness**: "increase brightness", "decrease brightness"
- **Search**: "search for termux commands"
- **Open Apps**: "open whatsapp", "open messenger", "open instagram"

## Installation

### Prerequisites
- Termux app on Android
- Python 3.7+
- Termux:API app (for system commands)

### Setup

1. **Install required packages in Termux:**
```bash
pkg update && pkg upgrade
pkg install python git termux-api
```

2. **Clone the repository:**
```bash
git clone <repository-url>
cd <repository-name>
```

3. **Install Python dependencies:**
```bash
pip install flask
```

4. **Configure contacts:**
Edit `contacts.json` with your contacts:
```json
{
  "ContactName": {
    "phone": "+8801XXXXXXXXX",
    "whatsapp": "+8801XXXXXXXXX",
    "messenger": "100001234567890",
    "instagram": "username"
  }
}
```

5. **Run the application:**
```bash
python app.py
```

6. **Access the UI:**
Open your browser and navigate to:
```
http://localhost:5000
```

## Contact.json Structure

The contacts.json file supports multiple fields per contact:

```json
{
  "Name": {
    "phone": "Phone number with country code",
    "whatsapp": "WhatsApp number (can be different from phone)",
    "messenger": "Facebook/Messenger user ID",
    "instagram": "Instagram handle (without @)"
  }
}
```

### Field Details:

- **phone**: Primary phone number (required for calls)
  - Format: `+CountryCodeNumber` (e.g., `+8801712345678`)
  
- **whatsapp**: WhatsApp number (optional, falls back to phone)
  - Format: `+CountryCodeNumber`
  - Can be different from primary phone
  
- **messenger**: Facebook/Messenger ID (required for Messenger)
  - Format: Numeric user ID (e.g., `100001234567890`)
  - Find by visiting facebook.com/your-profile and checking URL
  
- **instagram**: Instagram handle (optional)
  - Format: Username without @ (e.g., `username`)

### Contact Matching

The system uses intelligent contact matching:

1. **Exact Match**: Case-insensitive exact name match
2. **Partial Match**: Name contains or is contained in search
3. **Fuzzy Match**: Similarity scoring (threshold: 0.7)

Examples:
- "sara" matches "Sara" or "Sarah"
- "naf" matches "Nafis"
- "ahm" matches "Ahmed"

## Architecture

### Code Structure

```
app.py
├── Contact Management
│   ├── load_contacts()          # Load and validate contacts.json
│   ├── contact_search()         # Fuzzy contact search
│   └── validate_phone_number()  # Normalize phone formats
│
├── App Integration
│   ├── open_whatsapp_chat()     # Direct WhatsApp intent
│   ├── open_messenger_chat()    # Direct Messenger intent
│   ├── open_instagram_profile() # Instagram profile intent
│   └── make_phone_call()        # Phone call intent
│
├── Command Processing
│   ├── extract_intent_and_target() # Parse command intent
│   ├── process_contact_command()   # Handle contact commands
│   ├── process_general_command()   # Handle system commands
│   └── process_command()           # Main command router
│
└── Execution Layer
    ├── execute_shell_command()  # Retry + timeout logic
    └── kill_process()           # Process management
```

### Command Flow

```
User Voice Input
    ↓
Speech Recognition (Web API)
    ↓
process_command()
    ↓
extract_intent_and_target()
    ↓
├── Contact Command?
│   ├── contact_search()
│   └── open_whatsapp_chat() / open_messenger_chat() / make_phone_call()
│
└── General Command?
    └── execute_shell_command()
        ↓
    Android Intent / Termux Command
```

## Android Intents

### WhatsApp
```bash
# Method 1: Direct chat via wa.me link
am start -a android.intent.action.VIEW -d 'https://wa.me/8801712345678' com.whatsapp

# Method 2: WhatsApp-specific intent
am start -n com.whatsapp/.Conversation -d 'whatsapp://send?phone=8801712345678'
```

### Messenger
```bash
# Direct user chat
am start -a android.intent.action.VIEW -d 'fb-messenger://user/100001234567890' com.facebook.orca
```

### Instagram
```bash
# Open profile
am start -a android.intent.action.VIEW -d 'https://instagram.com/username' com.instagram.android
```

### Phone Call
```bash
# Initiate call
am start -a android.intent.action.CALL -d 'tel:+8801712345678'
```

## API Endpoints

### POST /api/command
Process a voice command.

**Request:**
```json
{
  "command": "open nafis chat in whatsapp"
}
```

**Response:**
```json
{
  "success": true,
  "message": "Opened WhatsApp chat with Nafis"
}
```

### GET /api/contacts
Get all contacts.

**Response:**
```json
{
  "success": true,
  "contacts": { ... }
}
```

### GET /api/contacts/search?name=nafis
Search for a specific contact.

**Response:**
```json
{
  "success": true,
  "contact": {
    "name": "Nafis",
    "info": { ... }
  }
}
```

### POST /api/reload-contacts
Reload contacts from file.

**Response:**
```json
{
  "success": true,
  "message": "Loaded 5 contacts",
  "count": 5
}
```

## Error Handling

The application includes comprehensive error handling:

- **Timeout Handling**: Commands timeout after 10 seconds by default
- **Retry Logic**: Failed commands are retried up to 3 times
- **Graceful Degradation**: Fallback mechanisms for missing contact fields
- **Logging**: Detailed logging for debugging command execution
- **User Feedback**: Clear error messages in the UI

## Configuration

### Environment Variables

- `PORT`: Flask server port (default: 5000)

### Constants (app.py)

```python
CONTACTS_FILE = Path(__file__).parent / 'contacts.json'
COMMAND_TIMEOUT = 10  # Seconds
MAX_RETRIES = 3       # Retry attempts
```

## Troubleshooting

### WhatsApp not opening
- Ensure WhatsApp is installed
- Check phone number format (must include country code)
- Verify contact exists in contacts.json

### Messenger not opening
- Ensure Messenger is installed
- Verify Facebook ID is correct (numeric only)
- Check Messenger permissions

### Voice recognition not working
- Use Chrome or Edge browser (best support)
- Grant microphone permissions
- Check browser console for errors

### Commands timing out
- Increase `COMMAND_TIMEOUT` in app.py
- Check Termux:API is installed
- Verify Android permissions

## Development

### Adding New Commands

1. **Contact-based command:**
   - Add pattern to `extract_intent_and_target()`
   - Create handler function if needed
   - Add to `process_contact_command()`

2. **General command:**
   - Add logic to `process_general_command()`
   - Use `execute_shell_command()` for system calls

### Testing

Test commands via:
- Web UI (http://localhost:5000)
- API endpoint (`curl -X POST http://localhost:5000/api/command -H "Content-Type: application/json" -d '{"command":"test"}'`)
- Python shell (`process_command("test command")`)

## Security Notes

- The app runs locally on your device
- No data is sent to external servers (except for web speech API)
- Contact data remains on device
- Suitable for personal use in Termux environment

## License

MIT License

## Contributing

Contributions welcome! Please:
1. Test on Termux environment
2. Follow existing code style
3. Add comments for complex logic
4. Update README for new features

## Credits

JARVIS V55 - Optimized for Termux by the community
