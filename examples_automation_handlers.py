#!/usr/bin/env python3
"""
Examples of using JARVIS automation handlers.
These examples demonstrate the main use cases for each handler.
"""

from jarvis import (
    # Messaging
    send_message, open_whatsapp, open_messenger,
    # Phone
    dial_number, dial_from_contact, end_call, answer_call,
    # Media
    search_youtube, search_google, search_instagram, search_facebook,
    # Search
    search_weather, search_generic, search_news, search_maps, search_wikipedia
)
import time


def messaging_examples():
    """Examples of messaging handler usage."""
    print("\n=== Messaging Examples ===\n")
    
    # Example 1: Send WhatsApp message
    print("1. Sending WhatsApp message...")
    success, msg = send_message(
        'whatsapp',
        '+8801712345678',
        'Hello, this is a test message!'
    )
    print(f"   Result: {msg}\n")
    
    # Example 2: Send Messenger message
    print("2. Sending Messenger message...")
    success, msg = send_message(
        'messenger',
        '100001234567890',
        'Hi, how are you?'
    )
    print(f"   Result: {msg}\n")
    
    # Example 3: Open WhatsApp chat
    print("3. Opening WhatsApp chat...")
    success, msg = open_whatsapp('+8801823456789')
    print(f"   Result: {msg}\n")
    
    # Example 4: Open Messenger chat
    print("4. Opening Messenger chat...")
    success, msg = open_messenger('100009876543210')
    print(f"   Result: {msg}\n")
    
    # Example 5: Schedule message for later
    print("5. Scheduling message for 1 hour from now...")
    future_time = time.time() + 3600
    success, msg = send_message(
        'whatsapp',
        '+8801712345678',
        'Good morning! This was scheduled',
        when=future_time
    )
    print(f"   Result: {msg}\n")


def phone_examples():
    """Examples of phone handler usage."""
    print("\n=== Phone Handler Examples ===\n")
    
    # Example 1: Dial with SIM 1 (default)
    print("1. Dialing with SIM 1...")
    success, msg = dial_number('+8801712345678')
    print(f"   Result: {msg}\n")
    
    # Example 2: Dial with SIM 2
    print("2. Dialing with SIM 2...")
    success, msg = dial_number('+8801712345678', sim=2)
    print(f"   Result: {msg}\n")
    
    # Example 3: Dial from contact
    print("3. Dialing contact...")
    success, msg = dial_from_contact('Ahmed', '+8801934567890')
    print(f"   Result: {msg}\n")
    
    # Example 4: Parse SIM from instruction
    print("4. Dialing with instruction...")
    success, msg = dial_number(
        '+8801712345678',
        instruction='Call using SIM 2'
    )
    print(f"   Result: {msg}\n")
    
    # Example 5: End call
    print("5. Ending call...")
    success, msg = end_call()
    print(f"   Result: {msg}\n")
    
    # Example 6: Answer call
    print("6. Answering call...")
    success, msg = answer_call()
    print(f"   Result: {msg}\n")


def media_examples():
    """Examples of media handler usage."""
    print("\n=== Media Handler Examples ===\n")
    
    # Example 1: Search YouTube
    print("1. Searching YouTube...")
    success, msg = search_youtube('python tutorial', tap_first=False)
    print(f"   Result: {msg}\n")
    
    # Example 2: Search Google
    print("2. Searching Google...")
    success, msg = search_google('machine learning', tap_first=False)
    print(f"   Result: {msg}\n")
    
    # Example 3: Search Instagram
    print("3. Searching Instagram...")
    success, msg = search_instagram('#photography', tap_first=False)
    print(f"   Result: {msg}\n")
    
    # Example 4: Search Facebook
    print("4. Searching Facebook...")
    success, msg = search_facebook('technology news', tap_first=False)
    print(f"   Result: {msg}\n")


def search_examples():
    """Examples of search handler usage."""
    print("\n=== Search Handler Examples ===\n")
    
    # Example 1: Search weather for specific location
    print("1. Searching weather for New York...")
    success, msg = search_weather('New York')
    print(f"   Result: {msg}\n")
    
    # Example 2: Search weather for current location
    print("2. Searching weather for current location...")
    success, msg = search_weather()
    print(f"   Result: {msg}\n")
    
    # Example 3: Generic web search
    print("3. Generic web search...")
    success, msg = search_generic('artificial intelligence')
    print(f"   Result: {msg}\n")
    
    # Example 4: Search news
    print("4. Searching news...")
    success, msg = search_news('technology')
    print(f"   Result: {msg}\n")
    
    # Example 5: Search maps
    print("5. Searching maps...")
    success, msg = search_maps('Eiffel Tower')
    print(f"   Result: {msg}\n")
    
    # Example 6: Search Wikipedia
    print("6. Searching Wikipedia...")
    success, msg = search_wikipedia('Python programming language')
    print(f"   Result: {msg}\n")


def integration_example():
    """Example of combining multiple handlers."""
    print("\n=== Integration Example ===\n")
    
    print("Scenario: Morning routine automation")
    print("1. Check weather...")
    success, msg = search_weather('Home City')
    
    print("2. Open WhatsApp to message friend...")
    success, msg = open_whatsapp('+8801712345678')
    
    print("3. Search YouTube for morning workout...")
    success, msg = search_youtube('morning workout routine', tap_first=False)
    
    print("4. Check news...")
    success, msg = search_news()
    
    print("Morning routine completed!\n")


def error_handling_example():
    """Example of error handling."""
    print("\n=== Error Handling Example ===\n")
    
    # Check success flag
    success, msg = send_message('whatsapp', '', '')  # Invalid params
    
    if success:
        print(f"Success: {msg}")
    else:
        print(f"Error: {msg}")
        print("Handling error gracefully and retrying...\n")


def scheduled_messaging_example():
    """Example of scheduling multiple messages."""
    print("\n=== Scheduled Messaging Example ===\n")
    
    contacts = {
        '+8801712345678': 'Friend 1',
        '+8801823456789': 'Friend 2',
        '+8801934567890': 'Friend 3'
    }
    
    current_time = time.time()
    
    print("Scheduling messages at different times:")
    for i, (phone, name) in enumerate(contacts.items(), 1):
        scheduled_time = current_time + (i * 3600)  # 1 hour intervals
        success, msg = send_message(
            'whatsapp',
            phone,
            f'Hello {name}!',
            when=scheduled_time
        )
        print(f"   {i}. Message to {name}: {msg}")
    
    print("\nAll messages scheduled!\n")


def sim_selection_example():
    """Example of SIM selection during calls."""
    print("\n=== SIM Selection Example ===\n")
    
    # Different ways to select SIM
    print("Method 1: Using sim parameter")
    success, msg = dial_number('+8801712345678', sim=1)
    print(f"   {msg}\n")
    
    print("Method 2: Using instruction parameter")
    success, msg = dial_number(
        '+8801712345678',
        instruction='Please call using SIM 2'
    )
    print(f"   {msg}\n")
    
    print("Method 3: Default (SIM 1)")
    success, msg = dial_number('+8801712345678')
    print(f"   {msg}\n")


if __name__ == '__main__':
    print("=" * 60)
    print("JARVIS Automation Handlers - Usage Examples")
    print("=" * 60)
    
    # Note: These are examples. Uncomment to run (requires actual Android device)
    
    print("\nNote: These examples show function calls but don't execute them.")
    print("To use these examples with an actual device:")
    print("1. Ensure ADB is properly configured")
    print("2. Create a config.json with tap coordinates")
    print("3. Uncomment the function calls below\n")
    
    # Uncomment to run examples:
    # messaging_examples()
    # phone_examples()
    # media_examples()
    # search_examples()
    # integration_example()
    # error_handling_example()
    # scheduled_messaging_example()
    # sim_selection_example()
    
    print("Examples are ready to use!")
    print("See AUTOMATION_HANDLERS.md for detailed documentation.")
