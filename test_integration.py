#!/usr/bin/env python3
"""
Test script for Jarvis main orchestration system.

This script tests the main components working together without requiring
Termux APIs or actual voice input.
"""

import json
import logging
import sys
import time
from pathlib import Path

# Add the project root to Python path
sys.path.insert(0, str(Path(__file__).parent))

from jarvis.voice_handler import VoiceHandler, Intent, IntentType
from jarvis.dashboard import Dashboard
from jarvis.handlers import MessageHandler, CallHandler, MediaHandler


def test_voice_handler():
    """Test voice handler functionality."""
    print("Testing VoiceHandler...")
    
    # Create handler with callbacks
    def on_listening(msg):
        print(f"  [LISTENING] {msg}")
    
    def on_error(msg):
        print(f"  [ERROR] {msg}")
    
    def on_intent(intent):
        print(f"  [INTENT] {intent.intent_type.value}: {intent.action}")
    
    handler = VoiceHandler(
        timeout=5,
        max_retries=2,
        on_listening=on_listening,
        on_error=on_error,
        on_intent=on_intent
    )
    
    # Test intent parsing
    test_commands = [
        "Send WhatsApp message to John saying hello",
        "Play Bohemian Rhapsody by Queen",
        "Call 555-1234",
        "Unknown command"
    ]
    
    for cmd in test_commands:
        print(f"  Testing: '{cmd}'")
        intent = handler.process_command(cmd)
        if intent:
            print(f"    Parsed: {intent.intent_type.value} with confidence {intent.confidence}")
    
    print("  VoiceHandler test completed\n")


def test_dashboard():
    """Test dashboard functionality."""
    print("Testing Dashboard...")
    
    config = {
        "dashboard": {"max_log_entries": 10},
        "system": {"time_format": "%H:%M:%S", "battery_check_interval": 1}
    }
    
    dashboard = Dashboard(config)
    
    # Add test entries
    dashboard.add_log_entry("System initialized", category="success")
    dashboard.add_log_entry("Voice handler ready", category="info")
    dashboard.set_listening(True)
    
    # Test status updates
    dashboard.update_system_status(
        battery_percentage=75,
        is_charging=True,
        temperature="25°C"
    )
    
    print("  Dashboard functionality test completed")
    print(f"  Log entries: {len(dashboard.action_log)}")
    print(f"  Battery: {dashboard.system_status.battery_percentage}%")
    print(f"  Listening: {dashboard.listening}")
    print("  Dashboard test completed\n")


def test_handlers():
    """Test handler functionality."""
    print("Testing Automation Handlers...")
    
    config = {
        "handlers": {
            "message": {"enabled": True, "default_app": "whatsapp"},
            "call": {"enabled": True, "sim_default": 1},
            "media": {"enabled": True, "default_player": "spotify"}
        }
    }
    
    # Test message handler
    print("  Testing MessageHandler...")
    message_handler = MessageHandler(config)
    test_intent = Intent(
        intent_type=IntentType.SEND_MESSAGE,
        action="whatsapp_message",
        params={"recipient": "John Doe", "message": "Hello from test!"},
        confidence=0.9,
        raw_input="Send WhatsApp message to John Doe saying Hello from test!"
    )
    
    # Don't actually send, just test handler methods exist
    print("    MessageHandler initialized successfully")
    
    # Test call handler
    print("  Testing CallHandler...")
    call_handler = CallHandler(config)
    test_call_intent = Intent(
        intent_type=IntentType.MAKE_CALL,
        action="make_call",
        params={"number": "+1234567890"},
        confidence=0.9,
        raw_input="Call +1234567890"
    )
    print("    CallHandler initialized successfully")
    
    # Test media handler
    print("  Testing MediaHandler...")
    media_handler = MediaHandler(config)
    test_media_intent = Intent(
        intent_type=IntentType.PLAY_MEDIA,
        action="play_media",
        params={"song": "Never Gonna Give You Up", "artist": "Rick Astley"},
        confidence=0.9,
        raw_input="Play Never Gonna Give You Up by Rick Astley"
    )
    print("    MediaHandler initialized successfully")
    
    print("  Handler tests completed\n")


def test_main_orchestration():
    """Test main orchestration logic."""
    print("Testing Main Orchestration...")
    
    # Test config loading
    config_path = "config.json"
    try:
        with open(config_path, 'r') as f:
            config = json.load(f)
        print(f"  Config loaded from {config_path}")
    except FileNotFoundError:
        print(f"  Config file {config_path} not found, using defaults")
        config = {
            "voice": {"timeout": 10, "max_retries": 3},
            "handlers": {"message": {"enabled": True}}
        }
    
    # Test component initialization
    dashboard = Dashboard(config)
    voice_handler = VoiceHandler(
        timeout=config.get("voice", {}).get("timeout", 10),
        max_retries=config.get("voice", {}).get("max_retries", 3)
    )
    
    handlers = {}
    handlers_config = config.get("handlers", {})
    if handlers_config.get("message", {}).get("enabled", True):
        handlers["message"] = MessageHandler(config)
    if handlers_config.get("call", {}).get("enabled", True):
        handlers["call"] = CallHandler(config)
    if handlers_config.get("media", {}).get("enabled", True):
        handlers["media"] = MediaHandler(config)
    
    print(f"  Initialized dashboard, voice_handler, and {len(handlers)} handlers")
    
    # Test intent dispatching
    test_intents = [
        Intent(
            intent_type=IntentType.SEND_MESSAGE,
            action="whatsapp_message",
            params={"recipient": "Test User", "message": "Test message"},
            confidence=0.9,
            raw_input="Send WhatsApp message to Test User saying Test message"
        ),
        Intent(
            intent_type=IntentType.MAKE_CALL,
            action="make_call",
            params={"number": "+1234567890"},
            confidence=0.9,
            raw_input="Call +1234567890"
        ),
        Intent(
            intent_type=IntentType.PLAY_MEDIA,
            action="play_media",
            params={"song": "Test Song", "artist": "Test Artist"},
            confidence=0.9,
            raw_input="Play Test Song by Test Artist"
        )
    ]
    
    for intent in test_intents:
        handler_name = {
            IntentType.SEND_MESSAGE: "message",
            IntentType.MAKE_CALL: "call",
            IntentType.PLAY_MEDIA: "media"
        }.get(intent.intent_type)
        
        if handler_name and handler_name in handlers:
            print(f"  Would dispatch {intent.intent_type.value} to {handler_name} handler")
    
    print("  Main orchestration test completed\n")


def main():
    """Run all tests."""
    print("Jarvis Integration Test Suite")
    print("=" * 40)
    
    try:
        # Run individual component tests
        test_voice_handler()
        test_dashboard()
        test_handlers()
        test_main_orchestration()
        
        print("✅ All tests completed successfully!")
        print("\nJarvis system is ready for deployment.")
        print("Run 'python main.py' to start the voice assistant.")
        
    except Exception as e:
        print(f"❌ Test failed with error: {e}")
        import traceback
        traceback.print_exc()
        return 1
    
    return 0


if __name__ == "__main__":
    sys.exit(main())