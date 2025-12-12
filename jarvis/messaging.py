"""
Messaging handler for WhatsApp and Messenger automation.
Handles opening chats, waiting for delays, and sending messages.
"""

import logging
import threading
import time
from typing import Optional, Tuple, Dict, Any
from pathlib import Path
import json

logger = logging.getLogger(__name__)


def _load_config() -> Dict[str, Any]:
    """Load config from config.json if available, return empty dict otherwise."""
    try:
        config_path = Path(__file__).parent.parent / 'config.json'
        if config_path.exists():
            with open(config_path, 'r') as f:
                return json.load(f)
    except Exception as e:
        logger.warning(f"Could not load config.json: {e}")
    return {}


def _get_config_coordinates(platform: str, action: str) -> Tuple[Optional[int], Optional[int]]:
    """
    Get tap coordinates from config for a given platform and action.
    
    Args:
        platform: 'whatsapp' or 'messenger'
        action: 'send' or other action name
    
    Returns:
        (x, y) tuple or (None, None) if not configured
    """
    config = _load_config()
    coords = config.get('coordinates', {}).get(platform, {}).get(action)
    if coords and isinstance(coords, (list, tuple)) and len(coords) == 2:
        return int(coords[0]), int(coords[1])
    return None, None


def _execute_adb_command(command: str) -> Tuple[bool, str, Optional[str]]:
    """
    Execute an ADB command via shell.
    
    Args:
        command: Shell command to execute
    
    Returns:
        (success, stdout, stderr) tuple
    """
    import subprocess
    
    try:
        logger.info(f"Executing ADB command: {command}")
        result = subprocess.run(
            command,
            shell=True,
            capture_output=True,
            text=True,
            timeout=10
        )
        
        if result.returncode == 0:
            logger.info(f"Command succeeded: {command}")
            return True, result.stdout, None
        else:
            error = result.stderr or result.stdout
            logger.warning(f"Command failed: {error}")
            return False, result.stdout, error
    except subprocess.TimeoutExpired:
        logger.error(f"Command timed out: {command}")
        return False, "", "Command timed out"
    except Exception as e:
        logger.error(f"Error executing command: {e}")
        return False, "", str(e)


def _open_whatsapp_url(phone_number: str) -> Tuple[bool, str]:
    """
    Open WhatsApp chat using URL scheme.
    
    Args:
        phone_number: Phone number with country code (e.g., '+8801712345678')
    
    Returns:
        (success, message) tuple
    """
    clean_number = phone_number.replace('+', '').replace(' ', '')
    intent_cmd = f"am start -a android.intent.action.VIEW -d 'https://wa.me/{clean_number}' com.whatsapp"
    
    success, _, error = _execute_adb_command(intent_cmd)
    if success:
        return True, f"Opened WhatsApp chat with {phone_number}"
    else:
        return False, f"Failed to open WhatsApp: {error}"


def _open_messenger_url(messenger_id: str) -> Tuple[bool, str]:
    """
    Open Messenger chat using Facebook ID.
    
    Args:
        messenger_id: Facebook/Messenger user ID
    
    Returns:
        (success, message) tuple
    """
    intent_cmd = f"am start -a android.intent.action.VIEW -d 'fb-messenger://user/{messenger_id}' com.facebook.orca"
    
    success, _, error = _execute_adb_command(intent_cmd)
    if success:
        return True, f"Opened Messenger chat with {messenger_id}"
    else:
        return False, f"Failed to open Messenger: {error}"


def _tap_coordinates(x: int, y: int) -> Tuple[bool, str]:
    """
    Tap at specific coordinates using input command.
    
    Args:
        x: X coordinate
        y: Y coordinate
    
    Returns:
        (success, message) tuple
    """
    tap_cmd = f"input tap {x} {y}"
    success, _, error = _execute_adb_command(tap_cmd)
    if success:
        logger.info(f"Tapped at ({x}, {y})")
        return True, f"Tapped at coordinates ({x}, {y})"
    else:
        return False, f"Failed to tap: {error}"


def _type_text(text: str) -> Tuple[bool, str]:
    """
    Type text into the current input field.
    
    Args:
        text: Text to type
    
    Returns:
        (success, message) tuple
    """
    # Escape special characters for shell
    escaped_text = text.replace('"', '\\"').replace('$', '\\$')
    type_cmd = f"input text '{escaped_text}'"
    
    success, _, error = _execute_adb_command(type_cmd)
    if success:
        logger.info(f"Typed text: {text}")
        return True, f"Typed message"
    else:
        return False, f"Failed to type text: {error}"


def send_message(
    platform: str,
    contact: str,
    text: str,
    when: Optional[float] = None,
    delay_before_send: float = 1.0
) -> Tuple[bool, str]:
    """
    Send a message via WhatsApp or Messenger.
    
    Args:
        platform: 'whatsapp' or 'messenger'
        contact: Contact identifier (phone number for WhatsApp, messenger_id for Messenger)
        text: Message text to send
        when: Unix timestamp for delayed sending (optional). If provided, uses threading.Timer
        delay_before_send: Time to wait after opening app before sending (seconds)
    
    Returns:
        (success, message) tuple
    """
    if not platform or not contact or not text:
        logger.error("Missing required parameters for send_message")
        return False, "Missing required parameters"
    
    platform = platform.lower()
    
    if when is not None:
        # Schedule for later
        delay_seconds = when - time.time()
        if delay_seconds <= 0:
            logger.warning(f"Scheduled time is in the past: {when}")
            return False, "Scheduled time is in the past"
        
        logger.info(f"Scheduling message for {delay_seconds} seconds from now")
        timer = threading.Timer(
            delay_seconds,
            send_message,
            args=(platform, contact, text, None, delay_before_send)
        )
        timer.daemon = True
        timer.start()
        return True, f"Message scheduled for {delay_seconds} seconds from now"
    
    # Open the appropriate app
    if platform == 'whatsapp':
        success, msg = _open_whatsapp_url(contact)
    elif platform == 'messenger':
        success, msg = _open_messenger_url(contact)
    else:
        return False, f"Unsupported platform: {platform}"
    
    if not success:
        return False, msg
    
    # Wait for app to load
    logger.info(f"Waiting {delay_before_send}s for {platform} to load")
    time.sleep(delay_before_send)
    
    # Type the message
    success, type_msg = _type_text(text)
    if not success:
        return False, type_msg
    
    # Get send button coordinates from config
    x, y = _get_config_coordinates(platform, 'send')
    
    if x is not None and y is not None:
        # Tap send button at configured coordinates
        time.sleep(0.5)  # Brief pause before sending
        success, tap_msg = _tap_coordinates(x, y)
        if not success:
            logger.warning(f"Could not tap send button: {tap_msg}")
            # Try sending via key event as fallback
            send_cmd = "input keyevent 66"  # KEYCODE_ENTER
            success, _, error = _execute_adb_command(send_cmd)
            if success:
                logger.info("Sent message via ENTER key")
            else:
                return False, f"Failed to send message: {error}"
    else:
        # Fallback: send via ENTER key
        logger.info("No send coordinates configured, using ENTER key")
        time.sleep(0.5)
        send_cmd = "input keyevent 66"  # KEYCODE_ENTER
        success, _, error = _execute_adb_command(send_cmd)
        if not success:
            return False, f"Failed to send message: {error}"
    
    logger.info(f"Successfully sent message to {contact} via {platform}")
    return True, f"Message sent to {contact} via {platform}"


def open_whatsapp(contact: str, wait_delay: float = 2.0) -> Tuple[bool, str]:
    """
    Open a WhatsApp chat without sending a message.
    
    Args:
        contact: Phone number with country code
        wait_delay: Time to wait after opening (seconds)
    
    Returns:
        (success, message) tuple
    """
    success, msg = _open_whatsapp_url(contact)
    if success and wait_delay > 0:
        logger.info(f"Waiting {wait_delay}s for WhatsApp to load")
        time.sleep(wait_delay)
    return success, msg


def open_messenger(contact: str, wait_delay: float = 2.0) -> Tuple[bool, str]:
    """
    Open a Messenger chat without sending a message.
    
    Args:
        contact: Messenger ID
        wait_delay: Time to wait after opening (seconds)
    
    Returns:
        (success, message) tuple
    """
    success, msg = _open_messenger_url(contact)
    if success and wait_delay > 0:
        logger.info(f"Waiting {wait_delay}s for Messenger to load")
        time.sleep(wait_delay)
    return success, msg
