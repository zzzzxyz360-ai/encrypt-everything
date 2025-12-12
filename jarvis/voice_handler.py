"""
Voice interaction engine for Termux.

This module provides a VoiceHandler class that wraps Termux TTS and speech-to-text APIs,
along with an intent parser to convert voice commands into structured intent objects.
"""

import re
import subprocess
import sys
import time
from dataclasses import dataclass
from enum import Enum
from typing import Callable, List, Optional, Dict, Any
import json


class IntentType(Enum):
    """Supported intent types."""
    SEND_MESSAGE = "send_message"
    PLAY_MEDIA = "play_media"
    MAKE_CALL = "make_call"
    UNKNOWN = "unknown"


@dataclass
class Intent:
    """Structured representation of a voice command intent."""
    intent_type: IntentType
    action: str
    params: Dict[str, Any]
    confidence: float = 1.0
    raw_input: str = ""

    def __str__(self) -> str:
        return f"Intent({self.intent_type.value}, {self.action}, {self.params})"

    def to_dict(self) -> Dict[str, Any]:
        """Convert intent to dictionary representation."""
        return {
            "type": self.intent_type.value,
            "action": self.action,
            "params": self.params,
            "confidence": self.confidence,
            "raw_input": self.raw_input,
        }


class IntentParser:
    """Lightweight regex/keyword-based intent parser."""

    def __init__(self):
        """Initialize intent patterns."""
        self.patterns = [
            {
                "type": IntentType.SEND_MESSAGE,
                "regex": r"(?:send|write|compose)\s+(?:a\s+)?(?:message|msg|text)\s+to\s+(.+?)\s+(?:saying|with\s+message|containing)\s+(.+)",
                "action": "send_message",
                "params_map": {"recipient": 0, "message": 1},
            },
            {
                "type": IntentType.SEND_MESSAGE,
                "regex": r"(?:send|write|compose)\s+(?:a\s+)?(?:sms|whatsapp)\s+(?:to\s+)?(.+?)\s+(?:saying|with\s+message|containing)\s+(.+)",
                "action": "send_message",
                "params_map": {"recipient": 0, "message": 1},
            },
            {
                "type": IntentType.SEND_MESSAGE,
                "regex": r"whatsapp\s+(.+?)\s+(.+)",
                "action": "whatsapp_message",
                "params_map": {"recipient": 0, "message": 1},
            },
            {
                "type": IntentType.PLAY_MEDIA,
                "regex": r"(?:play|start|listen\s+to|put\s+on)\s+(.+?)(?:\s+by\s+(.+))?(?:\s+(?:song|music|track|audio))?$",
                "action": "play_media",
                "params_map": {"song": 0, "artist": 1},
            },
            {
                "type": IntentType.MAKE_CALL,
                "regex": r"(?:call|phone)\s+([0-9\s\-\+]+)\s+using\s+(?:sim|card)?\s*([12])",
                "action": "make_call",
                "params_map": {"number": 0, "sim": 1},
            },
            {
                "type": IntentType.MAKE_CALL,
                "regex": r"(?:call|phone)\s+(.+)",
                "action": "make_call",
                "params_map": {"number": 0},
            },
        ]

    def parse(self, text: str) -> Intent:
        """
        Parse a text command into an Intent.

        Args:
            text: Voice input text to parse

        Returns:
            Intent object with parsed information
        """
        text_lower = text.lower().strip()

        for pattern in self.patterns:
            match = re.search(pattern["regex"], text_lower)
            if match:
                params = {}
                params_map = pattern.get("params_map", {})

                for param_name, group_idx in params_map.items():
                    if group_idx < len(match.groups()):
                        value = match.group(group_idx + 1)
                        if value:
                            params[param_name] = value.strip()

                return Intent(
                    intent_type=pattern["type"],
                    action=pattern["action"],
                    params=params,
                    confidence=0.95,
                    raw_input=text,
                )

        return Intent(
            intent_type=IntentType.UNKNOWN,
            action="unknown",
            params={"input": text},
            confidence=0.0,
            raw_input=text,
        )


class VoiceHandler:
    """
    Handles voice input/output using Termux APIs.

    Wraps termux-tts-speak for output and termux-speech-to-text for listening
    with timeout and retry logic.
    """

    def __init__(
        self,
        timeout: int = 10,
        max_retries: int = 3,
        on_listening: Optional[Callable[[str], None]] = None,
        on_error: Optional[Callable[[str], None]] = None,
        on_intent: Optional[Callable[[Intent], None]] = None,
    ):
        """
        Initialize VoiceHandler.

        Args:
            timeout: Timeout in seconds for speech recognition
            max_retries: Maximum number of retry attempts
            on_listening: Callback when listening starts
            on_error: Callback when an error occurs
            on_intent: Callback when an intent is parsed
        """
        self.timeout = timeout
        self.max_retries = max_retries
        self.on_listening = on_listening
        self.on_error = on_error
        self.on_intent = on_intent
        self.parser = IntentParser()
        self.running = False

    def speak(self, text: str) -> bool:
        """
        Speak text using Termux TTS.

        Args:
            text: Text to speak

        Returns:
            True if successful, False otherwise
        """
        try:
            result = subprocess.run(
                ["termux-tts-speak", text],
                timeout=5,
                capture_output=True,
                text=True,
            )
            return result.returncode == 0
        except FileNotFoundError:
            print(f"[WARNING] termux-tts-speak not available. Would speak: {text}")
            return False
        except subprocess.TimeoutExpired:
            print(f"[ERROR] TTS timeout while speaking: {text}")
            return False
        except Exception as e:
            print(f"[ERROR] TTS error: {e}")
            return False

    def listen(self, prompt: str = "") -> Optional[str]:
        """
        Listen for voice input using Termux speech-to-text.

        Args:
            prompt: Optional prompt to speak before listening

        Returns:
            Transcribed text or None if failed
        """
        if prompt:
            self.speak(prompt)

        try:
            if self.on_listening:
                self.on_listening("Listening...")

            result = subprocess.run(
                ["termux-speech-to-text"],
                timeout=self.timeout,
                capture_output=True,
                text=True,
            )

            if result.returncode == 0:
                text = result.stdout.strip()
                if text:
                    return text
            return None
        except FileNotFoundError:
            print("[WARNING] termux-speech-to-text not available")
            return None
        except subprocess.TimeoutExpired:
            print(f"[ERROR] Speech recognition timeout after {self.timeout}s")
            return None
        except Exception as e:
            print(f"[ERROR] Speech recognition error: {e}")
            return None

    def process_command(self, text: str) -> Optional[Intent]:
        """
        Process a voice command and return parsed intent.

        Args:
            text: Voice command text

        Returns:
            Parsed Intent object or None
        """
        intent = self.parser.parse(text)

        if self.on_intent:
            self.on_intent(intent)

        if intent.intent_type != IntentType.UNKNOWN:
            confirmation = self._get_confirmation_message(intent)
            self.speak(confirmation)
        else:
            error_msg = f"Sorry, I didn't understand that. You said: {text}"
            self.speak(error_msg)
            if self.on_error:
                self.on_error(error_msg)

        return intent

    def _get_confirmation_message(self, intent: Intent) -> str:
        """Generate a natural confirmation message for an intent."""
        action = intent.action
        params = intent.params

        if action == "send_message":
            recipient = params.get("recipient", "")
            return f"Sending message to {recipient}"
        elif action == "whatsapp_message":
            recipient = params.get("recipient", "")
            return f"Sending WhatsApp message to {recipient}"
        elif action == "play_media":
            song = params.get("song", "unknown")
            return f"Playing {song}"
        elif action == "make_call":
            number = params.get("number", "unknown")
            return f"Calling {number}"
        else:
            return "Command understood"

    def listen_and_process(self, prompt: str = "What can I help you with?") -> Optional[Intent]:
        """
        Listen for a voice command and process it.

        Args:
            prompt: Prompt to speak before listening

        Returns:
            Parsed Intent or None
        """
        text = self.listen(prompt)
        if text:
            return self.process_command(text)
        return None

    def listen_with_retry(
        self, prompt: str = "What can I help you with?", max_retries: Optional[int] = None
    ) -> Optional[Intent]:
        """
        Listen for a voice command with retry logic.

        Args:
            prompt: Prompt to speak before listening
            max_retries: Maximum retries (uses self.max_retries if None)

        Returns:
            Parsed Intent or None after all retries exhausted
        """
        if max_retries is None:
            max_retries = self.max_retries

        for attempt in range(max_retries):
            text = self.listen(prompt)
            if text:
                return self.process_command(text)

            if attempt < max_retries - 1:
                retry_msg = f"Sorry, could you please repeat that? Attempt {attempt + 1} of {max_retries}"
                self.speak(retry_msg)

        error_msg = "I couldn't understand you after multiple attempts. Please try again."
        self.speak(error_msg)
        if self.on_error:
            self.on_error(error_msg)
        return None

    def start_loop(self, exit_phrase: str = "exit"):
        """
        Start an interactive listen/speak loop.

        Args:
            exit_phrase: Voice command to exit the loop
        """
        self.running = True
        self.speak("Voice handler started. Say 'exit' to quit.")

        while self.running:
            try:
                intent = self.listen_with_retry("Ready for your command")

                if intent and intent.intent_type != IntentType.UNKNOWN:
                    if exit_phrase.lower() in intent.raw_input.lower():
                        self.speak("Goodbye!")
                        self.running = False
                        break

            except KeyboardInterrupt:
                self.speak("Stopping voice handler.")
                self.running = False
                break
            except Exception as e:
                error_msg = f"Unexpected error: {e}"
                self.speak(error_msg)
                if self.on_error:
                    self.on_error(error_msg)


def main():
    """Run voice handler in interactive mode for manual testing."""
    handler = VoiceHandler(timeout=10, max_retries=2)

    def on_listening(msg: str):
        print(f"[LISTENING] {msg}")

    def on_error(msg: str):
        print(f"[ERROR] {msg}")

    def on_intent(intent: Intent):
        print(f"[INTENT] {intent.to_dict()}")

    handler.on_listening = on_listening
    handler.on_error = on_error
    handler.on_intent = on_intent

    print("Voice Handler - Manual Testing Mode")
    print("===================================")
    print("Commands:")
    print("  - Say 'Send WhatsApp message to John Doe saying hello'")
    print("  - Say 'Play Never Gonna Give You Up'")
    print("  - Say 'Call 555-1234'")
    print("  - Say 'exit' to quit")
    print()

    handler.start_loop(exit_phrase="exit")


if __name__ == "__main__":
    main()
