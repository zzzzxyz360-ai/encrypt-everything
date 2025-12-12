# JARVIS Automation Handlers

This document describes the automation handlers module (`jarvis/`) that provides higher-level automation for messaging, phone calls, media searches, and web searches.

## Overview

The automation handlers build on top of the ADB layer to provide convenient APIs for common automation tasks. Each handler module exposes clear functions that consume parsed intents and use config-defined coordinates for tap operations.

## Module Structure

```
jarvis/
├── __init__.py              # Package exports
├── messaging.py             # WhatsApp/Messenger automation
├── phone_handler.py         # Phone dialing with SIM selection
├── media_handler.py         # YouTube/Instagram/Facebook/Google searches
└── search_handler.py        # Weather and generic web searches
```

## Messaging Handler (`jarvis/messaging.py`)

Handles opening and sending messages on WhatsApp and Messenger using URL schemes.

### Functions

#### `send_message(platform, contact, text, when=None, delay_before_send=1.0)`

Send a message via WhatsApp or Messenger.

**Parameters:**
- `platform` (str): 'whatsapp' or 'messenger'
- `contact` (str): Phone number (WhatsApp) or Messenger ID
- `text` (str): Message text to send
- `when` (float, optional): Unix timestamp for delayed sending. Uses `threading.Timer` if provided
- `delay_before_send` (float): Time to wait after opening app before sending (default: 1.0s)

**Returns:** `(success: bool, message: str)`

**Examples:**
```python
from jarvis import send_message

# Send immediate message
success, msg = send_message(
    'whatsapp',
    '+8801712345678',
    'Hello, how are you?'
)

# Send message to Messenger
success, msg = send_message(
    'messenger',
    '100001234567890',
    'Message text'
)

# Schedule message for later
import time
future_time = time.time() + 3600  # 1 hour from now
success, msg = send_message(
    'whatsapp',
    '+8801712345678',
    'Good morning!',
    when=future_time
)
```

#### `open_whatsapp(contact, wait_delay=2.0)`

Open a WhatsApp chat without sending a message.

**Parameters:**
- `contact` (str): Phone number with country code
- `wait_delay` (float): Time to wait after opening (default: 2.0s)

**Returns:** `(success: bool, message: str)`

#### `open_messenger(contact, wait_delay=2.0)`

Open a Messenger chat without sending a message.

**Parameters:**
- `contact` (str): Messenger user ID
- `wait_delay` (float): Time to wait after opening (default: 2.0s)

**Returns:** `(success: bool, message: str)`

## Phone Handler (`jarvis/phone_handler.py`)

Handles phone dialing with optional SIM selection.

### Functions

#### `dial_number(phone_number, sim=None, instruction=None)`

Dial a phone number with optional SIM selection.

**Parameters:**
- `phone_number` (str): Phone number to dial
- `sim` (int, optional): SIM slot to use (1 or 2)
- `instruction` (str, optional): Instruction string (e.g., "using SIM 2")

**Returns:** `(success: bool, message: str)`

**Examples:**
```python
from jarvis import dial_number

# Dial with default SIM 1
success, msg = dial_number('+8801712345678')

# Dial with SIM 2
success, msg = dial_number('+8801712345678', sim=2)

# Parse SIM from instruction
success, msg = dial_number(
    '+8801712345678',
    instruction='Call using SIM 2'
)
```

#### `dial_from_contact(contact_name, contact_phone, sim=None, instruction=None)`

Dial a contact by name.

**Parameters:**
- `contact_name` (str): Name of the contact
- `contact_phone` (str): Phone number of the contact
- `sim` (int, optional): SIM slot to use
- `instruction` (str, optional): Instruction string

**Returns:** `(success: bool, message: str)`

#### `end_call()`

End the current phone call.

**Returns:** `(success: bool, message: str)`

#### `answer_call()`

Answer an incoming call.

**Returns:** `(success: bool, message: str)`

## Media Handler (`jarvis/media_handler.py`)

Handles searches on YouTube, Instagram, Facebook, and Google.

### Functions

#### `search_youtube(query, tap_first=True, wait_delay=2.0)`

Search YouTube for a query.

**Parameters:**
- `query` (str): Search query
- `tap_first` (bool): Whether to tap the first result (default: True)
- `wait_delay` (float): Time to wait after opening (default: 2.0s)

**Returns:** `(success: bool, message: str)`

#### `search_google(query, tap_first=False, wait_delay=2.0)`

Search Google for a query.

**Parameters:**
- `query` (str): Search query
- `tap_first` (bool): Whether to tap the first result
- `wait_delay` (float): Time to wait after opening

**Returns:** `(success: bool, message: str)`

#### `search_instagram(query, tap_first=True, wait_delay=2.0)`

Search Instagram for a query (hashtag or account).

**Parameters:**
- `query` (str): Search query (hashtag or username)
- `tap_first` (bool): Whether to tap the first result
- `wait_delay` (float): Time to wait after opening

**Returns:** `(success: bool, message: str)`

#### `search_facebook(query, tap_first=True, wait_delay=2.0)`

Search Facebook for a query.

**Parameters:**
- `query` (str): Search query
- `tap_first` (bool): Whether to tap the first result
- `wait_delay` (float): Time to wait after opening

**Returns:** `(success: bool, message: str)`

**Examples:**
```python
from jarvis import search_youtube, search_instagram

# Search YouTube
success, msg = search_youtube('python tutorial')

# Search Instagram for a hashtag
success, msg = search_instagram('#photography')
```

## Search Handler (`jarvis/search_handler.py`)

Handles weather and generic web searches.

### Functions

#### `search_weather(location=None, wait_delay=2.0)`

Search for weather information.

**Parameters:**
- `location` (str, optional): Location to search. If None, uses device location
- `wait_delay` (float): Time to wait after opening

**Returns:** `(success: bool, message: str)`

#### `search_generic(query, wait_delay=2.0)`

Perform a generic web search using Google.

**Parameters:**
- `query` (str): Search query
- `wait_delay` (float): Time to wait after opening

**Returns:** `(success: bool, message: str)`

#### `search_news(query=None, wait_delay=2.0)`

Search for news articles.

**Parameters:**
- `query` (str, optional): News query. If None, opens general news
- `wait_delay` (float): Time to wait after opening

**Returns:** `(success: bool, message: str)`

#### `search_maps(location, wait_delay=2.0)`

Search for a location on Google Maps.

**Parameters:**
- `location` (str): Location to search for
- `wait_delay` (float): Time to wait after opening

**Returns:** `(success: bool, message: str)`

#### `search_wikipedia(query, wait_delay=2.0)`

Search Wikipedia for a topic.

**Parameters:**
- `query` (str): Search query
- `wait_delay` (float): Time to wait after opening

**Returns:** `(success: bool, message: str)`

**Examples:**
```python
from jarvis import search_weather, search_maps, search_wikipedia

# Search weather
success, msg = search_weather('New York')

# Search maps
success, msg = search_maps('Eiffel Tower')

# Search Wikipedia
success, msg = search_wikipedia('Artificial Intelligence')
```

## Configuration

The automation handlers support reading tap coordinates from a `config.json` file in the project root. This is used for tapping buttons like "Send" or "First Result".

**Example `config.json`:**

```json
{
  "coordinates": {
    "whatsapp": {
      "send": [500, 600]
    },
    "messenger": {
      "send": [500, 600]
    },
    "youtube": {
      "first_result": [400, 300]
    },
    "instagram": {
      "first_result": [400, 300]
    },
    "facebook": {
      "first_result": [400, 300]
    },
    "google": {
      "first_result": [400, 300]
    }
  }
}
```

If no coordinates are configured, the handlers will:
1. For messaging: Fall back to using ENTER key instead of tapping send button
2. For media/search: Skip tapping the first result

You can use a tool like `adb shell dumpsys input_method` or screen recording to determine the correct coordinates for your device.

## Logging

All handlers use Python's standard logging module. Logs include:
- Command execution details
- Success/failure of ADB operations
- Timing information for delays

Access logs via:
```python
import logging
logger = logging.getLogger('jarvis.messaging')
logger.info("Message sent successfully")
```

## Testing

Comprehensive tests are provided in `test_automation_handlers.py`. Run tests with:

```bash
python3 -m unittest test_automation_handlers -v
```

The test suite includes:
- Individual function tests for each handler
- ADB command execution mocking
- Integration tests for complete workflows
- Edge case handling

## URL Schemes Used

The handlers leverage Android URL schemes:

- **WhatsApp**: `https://wa.me/{phone_number}`
- **Messenger**: `fb-messenger://user/{user_id}`
- **Instagram**: `https://instagram.com/{username}` or hashtag searches
- **Facebook**: `https://facebook.com/search/top/?q={query}`
- **YouTube**: `https://www.youtube.com/results?search_query={query}`
- **Google Search**: `https://www.google.com/search?q={query}`
- **Google Maps**: `https://maps.google.com/?q={location}`
- **Wikipedia**: `https://en.wikipedia.org/wiki/Special:Search?search={query}`
- **Phone**: `tel:{phone_number}`

## Error Handling

All functions return `(success: bool, message: str)` tuples. Check the `success` flag to determine if the operation completed:

```python
success, msg = send_message('whatsapp', '+8801712345678', 'Test')
if success:
    print(f"Success: {msg}")
else:
    print(f"Error: {msg}")
```

## Performance Considerations

- **Delays**: Default delays are 1-2 seconds. Adjust for slower devices.
- **Scheduling**: Scheduled messages use `threading.Timer`, which runs in the background.
- **Timeouts**: ADB commands have a 10-second timeout by default.
- **Retries**: Failed commands are not automatically retried. Add your own retry logic if needed.

## Integration with Main App

These handlers can be integrated into `app.py` for voice command automation:

```python
from jarvis import send_message, dial_number, search_weather

# In command processing:
if 'send message' in command.lower():
    success, msg = send_message('whatsapp', contact, message_text)
    return success, msg
```

## Development Notes

### Adding Coordinates to Config

To make tap operations work, users need to:

1. Take a screenshot of the app UI
2. Identify button positions
3. Add coordinates to `config.json`

Example:
```json
{
  "coordinates": {
    "whatsapp": {
      "send": [500, 600]
    }
  }
}
```

### Extending Handlers

To add a new platform (e.g., Telegram):

1. Create a new function in the appropriate handler
2. Follow the existing pattern of opening app → wait → optionally tap
3. Return `(success: bool, message: str)`
4. Add tests in `test_automation_handlers.py`
5. Export from `jarvis/__init__.py`

## Troubleshooting

### Messages not sending
- Check that coordinates are configured in `config.json`
- Increase `delay_before_send` if app needs more time to load
- Verify phone number format (should include country code)

### Scheduled messages not executing
- Ensure device stays awake during scheduled time
- Check system logs for threading errors

### Search results not tapping first result
- Verify `first_result` coordinates for the platform
- Check that `wait_delay` is sufficient for page to load

## Related Documentation

- [ADB Layer Documentation](README.md)
- [Contact Management](README.md#contact-management)
- [Testing Guide](test_automation_handlers.py)
