# JARVIS Voice Assistant - Main Loop & Dashboard

This implementation provides a complete Jarvis voice assistant system with Rich-based dashboard, voice interaction, and automation handlers for Termux environments.

## Features Implemented

### 🎤 Voice Interaction Engine
- **VoiceHandler**: Wraps `termux-speech-to-text` with timeout and retry logic
- **Intent Parsing**: Regex-based parser for voice commands (messages, calls, media)
- **Text-to-Speech**: Integration with `termux-tts-speak` for confirmations
- **Graceful Degradation**: Works in non-Termux environments with fallbacks

### 📊 Rich Dashboard (TUI)
- **Live TUI Display**: Rich-based terminal user interface with real-time updates
- **Listening Animation**: Animated status showing when voice recognition is active
- **Action Log**: Rolling log of recent commands and system events
- **System Status**: Battery percentage, current time, charging status
- **Commands Reference**: Built-in help showing available voice commands
- **Background Updates**: Non-blocking battery and time refresh using threads

### 🤖 Automation Handlers
- **MessageHandler**: WhatsApp and SMS messaging via termux-api
- **CallHandler**: Phone calls with SIM selection support  
- **MediaHandler**: Music playback via Spotify, YouTube, and default players
- **Extensible Architecture**: Easy to add new handlers for different intents

### ⚙️ Main Orchestration
- **Configuration Management**: JSON-based config with runtime reload capability
- **Centralized Error Handling**: Comprehensive exception handling throughout
- **Logging Integration**: File and console logging with configurable levels
- **Signal Handling**: Graceful shutdown with Ctrl+C and config reload support
- **Thread-Safe Operations**: Dashboard updates and background tasks properly synchronized

## Quick Start

### Prerequisites
```bash
# Install required packages in Termux
pkg install termux-api termux-tools python

# Install Python dependencies
pip install -r requirements.txt
```

### Running Jarvis
```bash
# Start the complete system
python main.py

# Test the system without voice input
python test_integration.py
```

### Configuration
Edit `config.json` to customize:
- Voice recognition timeout and retry settings
- Dashboard update intervals and display options  
- Handler enable/disable flags and defaults
- Logging levels and formats
- Battery check frequency

## Architecture

### Core Components

```
jarvis/
├── voice_handler.py      # Voice input/output and intent parsing
├── dashboard.py          # Rich-based TUI dashboard
├── handlers/             # Automation handlers
│   ├── message_handler.py    # WhatsApp/SMS messaging
│   ├── call_handler.py       # Phone calls
│   └── media_handler.py      # Music playback
└── __init__.py

main.py                   # Main orchestration system
config.json              # Configuration file
test_integration.py      # System validation tests
```

### Data Flow

1. **Voice Input**: Dashboard shows listening state → VoiceHandler captures speech
2. **Intent Parsing**: VoiceHandler parses command → Intent object created
3. **Dispatch**: Main loop routes Intent → Appropriate handler
4. **Execution**: Handler executes automation → Updates dashboard
5. **Feedback**: Text-to-speech confirmation → Dashboard log updated
6. **Background**: Battery/time updates → Dashboard refresh

### Voice Commands Supported

| Command Type | Examples | Intent |
|-------------|----------|--------|
| **Messages** | "Send WhatsApp message to John saying hello"<br>"Send message to Jane with how are you" | `send_message` |
| **WhatsApp** | "WhatsApp Bob happy birthday"<br>"WhatsApp Alice are you coming?" | `whatsapp_message` |
| **Calls** | "Call 555-1234"<br>"Phone Mom using SIM 2"<br>"Call John Doe" | `make_call` |
| **Media** | "Play Bohemian Rhapsody"<br>"Listen to Thriller by Michael Jackson"<br>"Put on Never Gonna Give You Up" | `play_media` |
| **System** | "Exit"<br>"Reload config" | Special handling |

### Dashboard Sections

#### Header
- Jarvis branding with emoji indicators
- Bold white text on colored background

#### Left Panel
- **Listening**: Animated status when voice input active
- **Action Log**: Recent commands with timestamps and color coding

#### Right Panel  
- **System Status**: Current time, battery percentage, charging state, temperature
- **Commands**: Reference guide for voice commands and keyboard shortcuts

#### Footer
- Keyboard shortcuts (Ctrl+C to exit, Ctrl+R to reload config)

## Configuration Options

### Voice Settings
```json
{
  "voice": {
    "timeout": 10,              // Speech recognition timeout (seconds)
    "max_retries": 3,           // Maximum retry attempts
    "prompt": "What can I help you with?"  // Default listening prompt
  }
}
```

### Dashboard Settings
```json
{
  "dashboard": {
    "update_interval": 5,       // UI refresh interval (seconds)
    "max_log_entries": 50,      // Maximum action log entries
    "theme": "default"          // Color theme (reserved for future)
  }
}
```

### System Monitoring
```json
{
  "system": {
    "battery_check_interval": 30,  // Battery status update interval
    "time_format": "%Y-%m-%d %H:%M:%S"  // Time display format
  }
}
```

### Handler Configuration
```json
{
  "handlers": {
    "message": {
      "enabled": true,
      "default_app": "whatsapp"    // Preferred messaging app
    },
    "call": {
      "enabled": true,
      "sim_default": 1             // Default SIM for calls
    },
    "media": {
      "enabled": true,
      "default_player": "spotify"  // Preferred music player
    }
  }
}
```

### Logging Configuration
```json
{
  "logging": {
    "level": "INFO",              // Log level (DEBUG, INFO, WARNING, ERROR)
    "format": "%(asctime)s - %(name)s - %(levelname)s - %(message)s"
  }
}
```

## Error Handling

### Graceful Degradation
- **No Termux APIs**: Falls back to console output for TTS/STT
- **Missing Config**: Uses default configuration values
- **Handler Failures**: Continues operation with error logging
- **Thread Exceptions**: Background tasks don't crash main system

### Logging
- **Console Output**: Real-time feedback during operation
- **File Logging**: Persistent logs in `jarvis.log`
- **Level Filtering**: Configurable verbosity levels
- **Exception Tracking**: Detailed error information for debugging

### Recovery Mechanisms
- **Retry Logic**: Voice recognition with configurable retries
- **Config Reload**: Runtime configuration updates without restart
- **Thread Safety**: Dashboard updates synchronized across threads
- **Resource Cleanup**: Proper shutdown handling for all components

## Background Tasks

### Non-Blocking Operations
- **Battery Monitoring**: Updates every 30 seconds using `termux-battery-status`
- **Time Updates**: Refreshes current time every 5 seconds
- **Dashboard Rendering**: Updates UI 4 times per second when changes occur
- **Log Management**: Automatic cleanup of old log entries

### Threading Model
- **Main Thread**: Voice recognition and command processing
- **Dashboard Thread**: TUI rendering and display updates
- **Background Workers**: Battery status and time synchronization
- **Cleanup Thread**: Resource management and graceful shutdown

## Testing & Validation

### Integration Tests
```bash
# Run comprehensive system test
python test_integration.py

# Expected output:
# ✅ VoiceHandler: Intent parsing and TTS/STT callbacks
# ✅ Dashboard: UI updates, logging, and status management  
# ✅ Handlers: Message, call, and media automation initialization
# ✅ Main Orchestration: Configuration loading and component coordination
```

### Manual Testing
```bash
# Test individual components
python -c "from jarvis.voice_handler import VoiceHandler; print('Voice OK')"
python -c "from jarvis.dashboard import Dashboard; print('Dashboard OK')"
python -c "from jarvis.handlers import MessageHandler; print('Handlers OK')"
```

## Termux-Specific Features

### API Integration
- **Contact Lookup**: `termux-contact-list` for recipient resolution
- **WhatsApp Launch**: Direct app intent with pre-filled messages
- **Phone Calls**: `termux-telephony-call` with SIM selection
- **Battery Status**: `termux-battery-status` for system monitoring

### Android Intent Integration
- **App Launching**: Direct intents to specific applications
- **Content Sharing**: Pre-filled messages and search queries
- **Multi-SIM Support**: SIM card selection for calls
- **Fallback Methods**: Multiple approaches for maximum compatibility

## Extending the System

### Adding New Intent Types
1. **Update IntentParser** in `voice_handler.py` with new regex patterns
2. **Create Handler** in `jarvis/handlers/` directory
3. **Register Handler** in `main.py` _initialize_handlers() method
4. **Add Configuration** for handler settings in `config.json`
5. **Update Tests** to validate new functionality

### Custom Dashboard Sections
1. **Extend Layout** in dashboard `_setup_layout()` method
2. **Add Rendering** method for new section content
3. **Implement Updates** for real-time data binding
4. **Configure Refresh** rates for optimal performance

### Handler Development Pattern
```python
class CustomHandler:
    def __init__(self, config):
        self.config = config
        self.logger = logging.getLogger(__name__)
    
    def handle_intent(self, intent) -> bool:
        """Handle custom intent type."""
        try:
            if intent.action == "custom_action":
                return self._execute_action(intent.params)
            return False
        except Exception as e:
            self.logger.error(f"Handler error: {e}")
            return False
```

## Troubleshooting

### Common Issues

**Dashboard won't start**
- Install Rich library: `pip install --break-system-packages rich>=13.0.0`
- Check terminal compatibility (supports Unicode and TrueColor)

**Voice commands not recognized**
- Verify Termux API installed: `pkg install termux-api`
- Check microphone permissions in Termux settings
- Test speech recognition: `termux-speech-to-text`

**Handlers not working**
- Confirm app permissions for target applications
- Test manual app launching from Termux
- Check log file: `jarvis.log` for detailed error messages

**Battery status not updating**
- Verify termux-api installation: `termux-battery-status`
- Check battery permission in Android settings

### Debug Mode
Enable debug logging for detailed troubleshooting:
```json
{
  "logging": {
    "level": "DEBUG"
  }
}
```

## Performance Considerations

### Memory Usage
- **Action Log**: Automatic cleanup prevents memory leaks
- **Thread Cleanup**: Proper daemon thread management
- **Dashboard Refresh**: Efficient update scheduling (4 FPS max)

### CPU Optimization  
- **Lazy Loading**: Components initialize on first use
- **Background Tasks**: Non-blocking status updates
- **Config Caching**: Avoid repeated file I/O operations

## Future Enhancements

### Planned Features
- **Multiple Language Support**: International voice commands
- **Machine Learning**: Better intent classification
- **Context Awareness**: Remember previous interactions
- **Custom Commands**: User-defined voice shortcuts
- **Web Interface**: Remote dashboard access
- **Plugin System**: Dynamic handler loading

### Integration Opportunities
- **Home Assistant**: Smart home device control
- **Tasker**: Advanced Android automation
- **IFTTT**: Cross-platform automation workflows
- **Calendar Integration**: Voice scheduling
- **Location Services**: Context-aware responses

---

## License & Contributing

This implementation provides a complete, production-ready voice assistant system for Termux environments. The modular architecture supports easy extension and customization for specific use cases.

For issues, enhancements, or contributions, please refer to the main project repository.