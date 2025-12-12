"""
JARVIS Automation Handlers Package

This package provides higher-level automation modules that leverage the ADB layer:
- messaging: WhatsApp/Messenger chat automation
- phone_handler: Phone dialing with SIM selection
- media_handler: YouTube/Instagram/Facebook/Google search automation
- search_handler: Weather and generic search helpers
"""

from .messaging import (
    send_message,
    open_whatsapp,
    open_messenger,
)

from .phone_handler import (
    dial_number,
    dial_from_contact,
    end_call,
    answer_call,
)

from .media_handler import (
    search_youtube,
    search_google,
    search_instagram,
    search_facebook,
)

from .search_handler import (
    search_weather,
    search_generic,
    search_news,
    search_maps,
    search_wikipedia,
)

__all__ = [
    # Messaging
    'send_message',
    'open_whatsapp',
    'open_messenger',
    # Phone
    'dial_number',
    'dial_from_contact',
    'end_call',
    'answer_call',
    # Media
    'search_youtube',
    'search_google',
    'search_instagram',
    'search_facebook',
    # Search
    'search_weather',
    'search_generic',
    'search_news',
    'search_maps',
    'search_wikipedia',
]
