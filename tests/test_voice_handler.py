"""Tests for the voice_handler module."""

import unittest
from jarvis.voice_handler import IntentParser, Intent, IntentType, VoiceHandler


class TestIntentParser(unittest.TestCase):
    """Test cases for IntentParser."""

    def setUp(self):
        """Set up test fixtures."""
        self.parser = IntentParser()

    def test_parse_send_message(self):
        """Test parsing 'send message' intent."""
        intent = self.parser.parse("Send message to John saying hello")
        self.assertEqual(intent.intent_type, IntentType.SEND_MESSAGE)
        self.assertEqual(intent.action, "send_message")
        self.assertIn("recipient", intent.params)
        self.assertIn("message", intent.params)
        self.assertEqual(intent.params["recipient"], "john")
        self.assertEqual(intent.params["message"], "hello")

    def test_parse_whatsapp_message(self):
        """Test parsing WhatsApp message intent."""
        intent = self.parser.parse("WhatsApp Jane happy birthday")
        self.assertEqual(intent.intent_type, IntentType.SEND_MESSAGE)
        self.assertEqual(intent.action, "whatsapp_message")
        self.assertIn("recipient", intent.params)
        self.assertEqual(intent.params["recipient"], "jane")

    def test_parse_play_media(self):
        """Test parsing 'play media' intent."""
        intent = self.parser.parse("Play Bohemian Rhapsody by Queen")
        self.assertEqual(intent.intent_type, IntentType.PLAY_MEDIA)
        self.assertEqual(intent.action, "play_media")
        self.assertIn("song", intent.params)
        self.assertEqual(intent.params["song"], "bohemian rhapsody")
        self.assertEqual(intent.params["artist"], "queen")

    def test_parse_make_call_with_sim(self):
        """Test parsing 'make call' intent with SIM specification."""
        intent = self.parser.parse("Call 555-1234 using SIM 2")
        self.assertEqual(intent.intent_type, IntentType.MAKE_CALL)
        self.assertIn("number", intent.params)
        self.assertEqual(intent.params["number"], "555-1234")
        self.assertEqual(intent.params["sim"], "2")

    def test_parse_make_call_simple(self):
        """Test parsing simple 'make call' intent."""
        intent = self.parser.parse("Call 555-9876")
        self.assertEqual(intent.intent_type, IntentType.MAKE_CALL)
        self.assertEqual(intent.action, "make_call")
        self.assertIn("number", intent.params)
        self.assertEqual(intent.params["number"], "555-9876")

    def test_parse_unknown_intent(self):
        """Test parsing unknown intent."""
        intent = self.parser.parse("Tell me a joke about cats")
        self.assertEqual(intent.intent_type, IntentType.UNKNOWN)
        self.assertEqual(intent.action, "unknown")

    def test_intent_to_dict(self):
        """Test Intent.to_dict() method."""
        intent = Intent(
            intent_type=IntentType.SEND_MESSAGE,
            action="send_message",
            params={"recipient": "John", "message": "Hi"},
            confidence=0.95,
            raw_input="Send message to John saying Hi",
        )
        result = intent.to_dict()
        self.assertEqual(result["type"], "send_message")
        self.assertEqual(result["action"], "send_message")
        self.assertEqual(result["params"]["recipient"], "John")


class TestVoiceHandler(unittest.TestCase):
    """Test cases for VoiceHandler."""

    def setUp(self):
        """Set up test fixtures."""
        self.callbacks = {
            "listening": [],
            "error": [],
            "intent": [],
        }

        def on_listening(msg):
            self.callbacks["listening"].append(msg)

        def on_error(msg):
            self.callbacks["error"].append(msg)

        def on_intent(intent):
            self.callbacks["intent"].append(intent)

        self.handler = VoiceHandler(
            timeout=5,
            max_retries=2,
            on_listening=on_listening,
            on_error=on_error,
            on_intent=on_intent,
        )

    def test_voice_handler_initialization(self):
        """Test VoiceHandler initialization."""
        self.assertEqual(self.handler.timeout, 5)
        self.assertEqual(self.handler.max_retries, 2)
        self.assertIsNotNone(self.handler.parser)
        self.assertFalse(self.handler.running)

    def test_speak_graceful_failure(self):
        """Test speak() gracefully handles missing termux-tts-speak."""
        result = self.handler.speak("Test message")
        # Should return False when termux-tts-speak is not available
        self.assertIsInstance(result, bool)

    def test_listen_graceful_failure(self):
        """Test listen() gracefully handles missing termux-speech-to-text."""
        result = self.handler.listen()
        # Should return None when termux-speech-to-text is not available
        self.assertIsNone(result)

    def test_process_command_creates_intent(self):
        """Test process_command creates an intent and triggers callbacks."""
        self.handler.process_command("Play Thriller")
        self.assertEqual(len(self.callbacks["intent"]), 1)

    def test_process_command_unknown_intent(self):
        """Test process_command handles unknown intents."""
        self.handler.process_command("Do something weird")
        self.assertEqual(len(self.callbacks["intent"]), 1)
        self.assertEqual(self.callbacks["intent"][0].intent_type, IntentType.UNKNOWN)

    def test_confirmation_message_send_message(self):
        """Test confirmation message for send_message intent."""
        intent = Intent(
            intent_type=IntentType.SEND_MESSAGE,
            action="send_message",
            params={"recipient": "Alice", "message": "Hello"},
        )
        msg = self.handler._get_confirmation_message(intent)
        self.assertIn("Alice", msg)

    def test_confirmation_message_play_media(self):
        """Test confirmation message for play_media intent."""
        intent = Intent(
            intent_type=IntentType.PLAY_MEDIA,
            action="play_media",
            params={"song": "Bohemian Rhapsody"},
        )
        msg = self.handler._get_confirmation_message(intent)
        self.assertIn("Bohemian Rhapsody", msg)

    def test_confirmation_message_make_call(self):
        """Test confirmation message for make_call intent."""
        intent = Intent(
            intent_type=IntentType.MAKE_CALL,
            action="make_call",
            params={"number": "555-1234"},
        )
        msg = self.handler._get_confirmation_message(intent)
        self.assertIn("555-1234", msg)


if __name__ == "__main__":
    unittest.main()
