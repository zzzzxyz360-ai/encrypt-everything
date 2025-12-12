# JARVIS - Voice Interaction Engine

A lightweight voice interaction engine for Termux that provides speech-to-text input, text-to-speech output, and intelligent intent parsing for voice commands.

## Features

- **Voice Input**: Wraps `termux-speech-to-text` with timeout and retry logic
- **Voice Output**: Wraps `termux-tts-speak` for audio feedback
- **Intent Parsing**: Regex-based parser for recognizing voice commands
- **Error Handling**: Graceful degradation when Termux APIs are unavailable
- **Callbacks**: Support for custom handlers on listening, errors, and intent parsing
- **Standalone Testing**: Interactive mode for manual testing in Termux

## Installation

1. Ensure you're running on Termux with the required packages:
   ```bash
   pkg install termux-api termux-tools python
   ```

2. Clone and set up the repository:
   ```bash
   git clone <repository>
   cd project
   ```

3. Install Python dependencies (if any):
   ```bash
   pip install -r requirements.txt
   ```

## Usage

### Basic Usage

```python
from jarvis.voice_handler import VoiceHandler

# Create a handler
handler = VoiceHandler(timeout=10, max_retries=3)

# Listen and process a command
intent = handler.listen_and_process("What would you like to do?")

# Process a text command directly
intent = handler.process_command("Send WhatsApp message to John saying hello")

# Print intent information
if intent:
    print(f"Intent: {intent.intent_type.value}")
    print(f"Params: {intent.params}")
```

### With Callbacks

```python
from jarvis.voice_handler import VoiceHandler

def on_listening(msg):
    print(f"[LISTENING] {msg}")

def on_error(msg):
    print(f"[ERROR] {msg}")

def on_intent(intent):
    print(f"[INTENT] {intent.to_dict()}")

handler = VoiceHandler(
    timeout=10,
    max_retries=3,
    on_listening=on_listening,
    on_error=on_error,
    on_intent=on_intent
)

# Listen with retry logic
intent = handler.listen_with_retry("What can I help you with?")
```

### Interactive Loop

```python
from jarvis.voice_handler import VoiceHandler

handler = VoiceHandler()
handler.start_loop(exit_phrase="exit")
```

### Command-Line Testing

Start the interactive voice handler in Termux:

```bash
python -m jarvis.voice_handler
```

This will:
1. Display available commands
2. Start listening for voice input
3. Parse recognized commands into intents
4. Provide spoken confirmations
5. Continue until you say "exit"

## Supported Intent Types

### Send Message
Sends a message via WhatsApp, SMS, or other messaging apps.

Examples:
- "Send message to John saying hello"
- "WhatsApp Jane happy birthday"
- "Send SMS to 555-1234 with hello world"

Parsed Intent:
```python
Intent(
    type="send_message",
    action="send_message" or "whatsapp_message",
    params={"recipient": "...", "message": "..."}
)
```

### Play Media
Plays a song or audio content.

Examples:
- "Play Bohemian Rhapsody"
- "Play Never Gonna Give You Up by Rick Astley"
- "Listen to Thriller"

Parsed Intent:
```python
Intent(
    type="play_media",
    action="play_media",
    params={"song": "...", "artist": "..."}
)
```

### Make Call
Initiates a phone call.

Examples:
- "Call 555-1234"
- "Call John using SIM 2"
- "Phone Mom"

Parsed Intent:
```python
Intent(
    type="make_call",
    action="make_call",
    params={"number": "...", "sim": "..."}
)
```

## API Reference

### VoiceHandler

Main class for voice interaction.

#### Methods

**`__init__(timeout=10, max_retries=3, on_listening=None, on_error=None, on_intent=None)`**
- Initialize a VoiceHandler
- `timeout`: Speech recognition timeout in seconds
- `max_retries`: Maximum retry attempts for failed recognition
- `on_listening`: Callback when listening starts
- `on_error`: Callback when an error occurs
- `on_intent`: Callback when an intent is parsed

**`speak(text: str) -> bool`**
- Speak text using Termux TTS
- Returns: True if successful, False otherwise

**`listen(prompt: str = "") -> Optional[str]`**
- Listen for voice input
- `prompt`: Optional prompt to speak before listening
- Returns: Transcribed text or None if failed

**`process_command(text: str) -> Optional[Intent]`**
- Parse and process a voice command
- Returns: Parsed Intent object

**`listen_and_process(prompt: str = "What can I help you with?") -> Optional[Intent]`**
- Listen for a command and process it in one call
- Returns: Parsed Intent or None

**`listen_with_retry(prompt: str = "What can I help you with?", max_retries: Optional[int] = None) -> Optional[Intent]`**
- Listen with automatic retry logic
- Returns: Parsed Intent or None after all retries exhausted

**`start_loop(exit_phrase: str = "exit")`**
- Start an interactive listen/speak loop
- Continues until the exit phrase is recognized

### Intent

Structured representation of a parsed voice command.

#### Attributes
- `intent_type`: IntentType enum (SEND_MESSAGE, PLAY_MEDIA, MAKE_CALL, UNKNOWN)
- `action`: String describing the action (e.g., "send_message", "play_media")
- `params`: Dictionary of parsed parameters
- `confidence`: Confidence score (0.0-1.0)
- `raw_input`: Original voice input text

#### Methods
- `to_dict()`: Convert intent to dictionary representation

### IntentParser

Regex-based parser for converting text to Intent objects.

#### Methods
**`parse(text: str) -> Intent`**
- Parse text into an Intent
- Returns: Intent object (may be UNKNOWN type if no pattern matches)

## Error Handling

The module gracefully handles situations where Termux APIs are unavailable:

- **TTS Unavailable**: Prints warning and returns False
- **Speech-to-Text Unavailable**: Prints warning and returns None
- **Timeout**: Gracefully handles timeout and allows retries
- **Unknown Commands**: Creates UNKNOWN intent and informs user via TTS

## Testing

Run the test suite:

```bash
python -m pytest tests/
```

Or use unittest:

```bash
python -m unittest discover tests/
```

## Running in Termux

### Prerequisites

Ensure you have Termux API installed and accessible:

```bash
termux-tts-speak "Testing voice"
```

### Manual Testing

```bash
python -m jarvis.voice_handler
```

Then say voice commands like:
- "Play Thriller"
- "Send message to Alice saying hello"
- "Call 555-1234"
- "Exit" to quit

### Integration with Main Loop

```python
from jarvis.voice_handler import VoiceHandler

handler = VoiceHandler()

while True:
    intent = handler.listen_with_retry("Ready for your command")
    if intent:
        # Handle the intent in your main application
        handle_intent(intent)
```

## Troubleshooting

### "termux-tts-speak not available"
- Ensure you're running in Termux environment
- Install termux-api: `pkg install termux-api`

### "termux-speech-to-text not available"
- Ensure you're running in Termux environment
- Install termux-api: `pkg install termux-api`
- Grant audio recording permission when prompted

### Recognition Timeout
- Increase the timeout parameter: `VoiceHandler(timeout=20)`
- Check microphone permissions in Termux settings

### Poor Recognition Accuracy
- Speak more clearly and slowly
- Reduce background noise
- Try rephrasing the command

## Design Decisions

1. **Regex-based Parsing**: Lightweight and fast, no ML dependencies required
2. **Graceful Degradation**: Works in offline mode without Termux APIs (useful for testing)
3. **Callback Pattern**: Allows loose coupling with main application loop
4. **Timeout Logic**: Prevents hanging on speech recognition failures
5. **Retry Mechanism**: Automatically retries failed recognition attempts

## Future Enhancements

- Add support for more intent types (weather, settings, etc.)
- Implement machine learning-based intent classification
- Add context-aware intent resolution
- Support for multiple languages
- Voice activity detection for better timeout handling
- Integration with local databases for contact/app lookup

## License

[Your License Here]

## Contributing

[Your Contributing Guidelines Here]
