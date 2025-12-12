"""
Examples and demonstrations of using the VoiceHandler module.
"""

from jarvis.voice_handler import VoiceHandler, Intent


def example_basic_usage():
    """Basic usage example."""
    print("=== Basic Usage Example ===\n")

    handler = VoiceHandler(timeout=10)

    # Process a text command directly
    intent = handler.process_command("Send message to John saying hello world")

    if intent:
        print(f"Parsed Intent:")
        print(f"  Type: {intent.intent_type.value}")
        print(f"  Action: {intent.action}")
        print(f"  Params: {intent.params}")
        print(f"  Confidence: {intent.confidence}")


def example_with_callbacks():
    """Example using callbacks."""
    print("\n=== Callbacks Example ===\n")

    def on_listening(msg):
        print(f"[LISTENING] {msg}")

    def on_error(msg):
        print(f"[ERROR] {msg}")

    def on_intent(intent):
        print(f"[INTENT PARSED] {intent.to_dict()}")

    handler = VoiceHandler(
        timeout=10,
        max_retries=2,
        on_listening=on_listening,
        on_error=on_error,
        on_intent=on_intent,
    )

    # Process commands
    test_commands = [
        "Play Never Gonna Give You Up",
        "Call mom",
        "WhatsApp Alice test message",
        "Do something weird",
    ]

    for cmd in test_commands:
        print(f"\nProcessing: {cmd}")
        handler.process_command(cmd)


def example_intent_parser():
    """Example showing intent parser patterns."""
    print("\n=== Intent Parser Example ===\n")

    from jarvis.voice_handler import IntentParser

    parser = IntentParser()

    test_phrases = [
        "Send message to John saying hello",
        "Send SMS to 555-1234 saying emergency",
        "Send WhatsApp to Mom containing check in",
        "WhatsApp Alice nice work",
        "Play Bohemian Rhapsody by Queen",
        "Play Thriller",
        "Listen to music",
        "Call 555-1234",
        "Call mom using SIM 1",
        "Phone emergency using SIM 2",
        "Tell me a joke",
    ]

    for phrase in test_phrases:
        intent = parser.parse(phrase)
        print(f"\nPhrase: {phrase}")
        print(f"  Type: {intent.intent_type.value}")
        print(f"  Params: {intent.params}")
        print(f"  Confidence: {intent.confidence}")


def example_intent_handling():
    """Example showing how to handle different intents."""
    print("\n=== Intent Handling Example ===\n")

    handler = VoiceHandler()

    def handle_intent(intent: Intent):
        """Handle different intent types."""
        if intent.intent_type.value == "send_message":
            action = intent.action
            recipient = intent.params.get("recipient", "unknown")
            message = intent.params.get("message", "")

            if action == "whatsapp_message":
                print(f"Opening WhatsApp to send message to {recipient}")
            else:
                print(f"Sending message to {recipient}: {message}")

        elif intent.intent_type.value == "play_media":
            song = intent.params.get("song", "unknown")
            artist = intent.params.get("artist", "")
            if artist:
                print(f"Playing {song} by {artist}")
            else:
                print(f"Playing {song}")

        elif intent.intent_type.value == "make_call":
            number = intent.params.get("number", "unknown")
            sim = intent.params.get("sim", "1")
            print(f"Calling {number} using SIM {sim}")

        else:
            raw = intent.params.get("input", "")
            print(f"Unknown command: {raw}")

    # Process test commands
    test_commands = [
        "Send message to John saying hello world",
        "WhatsApp Sarah happy birthday",
        "Play Imagine by John Lennon",
        "Call 555-1234",
    ]

    for cmd in test_commands:
        print(f"\nCommand: {cmd}")
        intent = handler.process_command(cmd)
        if intent:
            handle_intent(intent)


def example_retry_logic():
    """Example showing retry logic."""
    print("\n=== Retry Logic Example ===\n")

    handler = VoiceHandler(timeout=5, max_retries=3)

    # In a real scenario, this would listen to actual voice input
    # For demo purposes, we'll use direct commands
    print("Retry logic would attempt to listen up to 3 times on failure")
    print("Configuration:")
    print(f"  - Timeout per attempt: {handler.timeout}s")
    print(f"  - Max retries: {handler.max_retries}")
    print("  - On failure: User gets spoken feedback and retry prompt")


if __name__ == "__main__":
    example_basic_usage()
    example_with_callbacks()
    example_intent_parser()
    example_intent_handling()
    example_retry_logic()
