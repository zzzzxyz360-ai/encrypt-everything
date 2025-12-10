#!/usr/bin/env python3
import os
import json
import subprocess
import re
import time
import logging
from pathlib import Path
from difflib import SequenceMatcher
from flask import Flask, render_template, request, jsonify

app = Flask(__name__)
logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(levelname)s - %(message)s')
logger = logging.getLogger(__name__)

CONTACTS_FILE = Path(__file__).parent / 'contacts.json'
COMMAND_TIMEOUT = 10
MAX_RETRIES = 3

contacts_data = {}

def load_contacts():
    """Load and validate contacts.json with fallback support"""
    global contacts_data
    try:
        if CONTACTS_FILE.exists():
            with open(CONTACTS_FILE, 'r') as f:
                contacts_data = json.load(f)
                logger.info(f"Loaded {len(contacts_data)} contacts from {CONTACTS_FILE}")
                return True
        else:
            logger.warning(f"Contacts file not found: {CONTACTS_FILE}")
            contacts_data = {}
            return False
    except json.JSONDecodeError as e:
        logger.error(f"Invalid JSON in contacts file: {e}")
        contacts_data = {}
        return False
    except Exception as e:
        logger.error(f"Error loading contacts: {e}")
        contacts_data = {}
        return False

def validate_phone_number(phone):
    """Validate and normalize phone number with country code"""
    if not phone:
        return None
    phone = re.sub(r'\s+', '', phone)
    if phone.startswith('+'):
        return phone
    elif phone.startswith('00'):
        return '+' + phone[2:]
    elif phone.startswith('880'):
        return '+' + phone
    else:
        return phone

def similarity_score(a, b):
    """Calculate similarity score between two strings"""
    a_lower = a.lower().strip()
    b_lower = b.lower().strip()
    return SequenceMatcher(None, a_lower, b_lower).ratio()

def contact_search(name, field=None):
    """
    Search for contact with fuzzy matching support.
    Returns (contact_name, contact_data, field_value) or (None, None, None)
    
    Args:
        name: Name to search for
        field: Optional specific field to retrieve (phone, whatsapp, messenger, instagram)
    """
    if not contacts_data:
        logger.warning("No contacts loaded")
        return None, None, None
    
    name_lower = name.lower().strip()
    
    # First pass: exact match (case insensitive)
    for contact_name, contact_info in contacts_data.items():
        if contact_name.lower() == name_lower:
            if field:
                field_value = contact_info.get(field)
                return contact_name, contact_info, field_value
            return contact_name, contact_info, None
    
    # Second pass: partial match (name contains or is contained)
    for contact_name, contact_info in contacts_data.items():
        contact_lower = contact_name.lower()
        if name_lower in contact_lower or contact_lower in name_lower:
            if field:
                field_value = contact_info.get(field)
                return contact_name, contact_info, field_value
            return contact_name, contact_info, None
    
    # Third pass: fuzzy match (similarity > 0.7)
    best_match = None
    best_score = 0.7
    
    for contact_name, contact_info in contacts_data.items():
        score = similarity_score(name, contact_name)
        if score > best_score:
            best_score = score
            best_match = (contact_name, contact_info)
    
    if best_match:
        contact_name, contact_info = best_match
        if field:
            field_value = contact_info.get(field)
            return contact_name, contact_info, field_value
        return contact_name, contact_info, None
    
    return None, None, None

def execute_shell_command(command, timeout=COMMAND_TIMEOUT, retries=MAX_RETRIES):
    """
    Execute shell command with timeout and retry logic.
    Returns (success, output, error)
    """
    for attempt in range(retries):
        try:
            logger.info(f"Executing command (attempt {attempt + 1}/{retries}): {command}")
            result = subprocess.run(
                command,
                shell=True,
                capture_output=True,
                text=True,
                timeout=timeout
            )
            
            if result.returncode == 0:
                logger.info(f"Command succeeded: {command}")
                return True, result.stdout, None
            else:
                logger.warning(f"Command failed with code {result.returncode}: {result.stderr}")
                if attempt < retries - 1:
                    time.sleep(0.5)
                    continue
                return False, result.stdout, result.stderr
                
        except subprocess.TimeoutExpired:
            logger.error(f"Command timed out after {timeout}s: {command}")
            if attempt < retries - 1:
                time.sleep(0.5)
                continue
            return False, None, f"Command timed out after {timeout}s"
            
        except Exception as e:
            logger.error(f"Error executing command: {e}")
            if attempt < retries - 1:
                time.sleep(0.5)
                continue
            return False, None, str(e)
    
    return False, None, "All retry attempts failed"

def kill_process(process_name):
    """Kill a process by name (e.g., mpv, tts)"""
    logger.info(f"Attempting to kill process: {process_name}")
    success, _, _ = execute_shell_command(f"pkill -f {process_name}", retries=1)
    return success

def open_whatsapp_chat(contact_name=None, phone_number=None):
    """
    Open WhatsApp chat directly using native Android intent.
    Supports both contact name and direct phone number.
    
    Args:
        contact_name: Name of contact to open chat with
        phone_number: Direct phone number (with country code)
    
    Returns:
        (success, message)
    """
    try:
        target_number = None
        
        if contact_name:
            # Search for contact and get WhatsApp number
            found_name, contact_info, whatsapp_num = contact_search(contact_name, field='whatsapp')
            
            if not found_name:
                return False, f"Contact '{contact_name}' not found in contacts"
            
            if not whatsapp_num:
                # Fallback to regular phone if WhatsApp not specified
                whatsapp_num = contact_info.get('phone')
                if not whatsapp_num:
                    return False, f"No WhatsApp or phone number for '{found_name}'"
            
            target_number = validate_phone_number(whatsapp_num)
            display_name = found_name
            
        elif phone_number:
            target_number = validate_phone_number(phone_number)
            display_name = phone_number
        else:
            return False, "No contact name or phone number provided"
        
        if not target_number:
            return False, "Invalid phone number format"
        
        # Remove '+' and spaces for WhatsApp intent
        clean_number = target_number.replace('+', '').replace(' ', '')
        
        # Method 1: Direct WhatsApp chat intent
        intent_cmd = f"am start -a android.intent.action.VIEW -d 'https://wa.me/{clean_number}' com.whatsapp"
        logger.info(f"Opening WhatsApp chat for {display_name}: {intent_cmd}")
        
        success, output, error = execute_shell_command(intent_cmd, retries=2)
        
        if success:
            return True, f"Opened WhatsApp chat with {display_name}"
        else:
            # Method 2: Try alternative intent
            alt_cmd = f"am start -n com.whatsapp/.Conversation -d 'whatsapp://send?phone={clean_number}'"
            success2, _, _ = execute_shell_command(alt_cmd, retries=1)
            
            if success2:
                return True, f"Opened WhatsApp chat with {display_name}"
            else:
                return False, f"Failed to open WhatsApp chat: {error}"
    
    except Exception as e:
        logger.error(f"Error opening WhatsApp chat: {e}")
        return False, f"Error opening WhatsApp: {str(e)}"

def open_messenger_chat(contact_name=None, fb_id=None):
    """
    Open Messenger chat directly using Facebook ID.
    
    Args:
        contact_name: Name of contact to open chat with
        fb_id: Direct Facebook/Messenger ID
    
    Returns:
        (success, message)
    """
    try:
        target_id = None
        
        if contact_name:
            # Search for contact and get Messenger ID
            found_name, contact_info, messenger_id = contact_search(contact_name, field='messenger')
            
            if not found_name:
                return False, f"Contact '{contact_name}' not found in contacts"
            
            if not messenger_id:
                return False, f"No Messenger ID for '{found_name}'"
            
            target_id = messenger_id
            display_name = found_name
            
        elif fb_id:
            target_id = fb_id
            display_name = fb_id
        else:
            return False, "No contact name or Facebook ID provided"
        
        # Method 1: Direct Messenger intent with user ID
        intent_cmd = f"am start -a android.intent.action.VIEW -d 'fb-messenger://user/{target_id}' com.facebook.orca"
        logger.info(f"Opening Messenger chat for {display_name}: {intent_cmd}")
        
        success, output, error = execute_shell_command(intent_cmd, retries=2)
        
        if success:
            return True, f"Opened Messenger chat with {display_name}"
        else:
            # Method 2: Try alternative intent
            alt_cmd = f"am start -n com.facebook.orca/.auth.StartScreenActivity -d 'fb-messenger://user/{target_id}'"
            success2, _, _ = execute_shell_command(alt_cmd, retries=1)
            
            if success2:
                return True, f"Opened Messenger chat with {display_name}"
            else:
                return False, f"Failed to open Messenger chat: {error}"
    
    except Exception as e:
        logger.error(f"Error opening Messenger chat: {e}")
        return False, f"Error opening Messenger: {str(e)}"

def open_instagram_profile(contact_name=None, handle=None):
    """
    Open Instagram profile using handle.
    
    Args:
        contact_name: Name of contact
        handle: Instagram handle
    
    Returns:
        (success, message)
    """
    try:
        target_handle = None
        
        if contact_name:
            found_name, contact_info, ig_handle = contact_search(contact_name, field='instagram')
            
            if not found_name:
                return False, f"Contact '{contact_name}' not found in contacts"
            
            if not ig_handle:
                return False, f"No Instagram handle for '{found_name}'"
            
            target_handle = ig_handle
            display_name = found_name
            
        elif handle:
            target_handle = handle
            display_name = handle
        else:
            return False, "No contact name or Instagram handle provided"
        
        # Remove @ if present
        target_handle = target_handle.lstrip('@')
        
        # Open Instagram profile
        intent_cmd = f"am start -a android.intent.action.VIEW -d 'https://instagram.com/{target_handle}' com.instagram.android"
        logger.info(f"Opening Instagram profile for {display_name}: {intent_cmd}")
        
        success, output, error = execute_shell_command(intent_cmd, retries=2)
        
        if success:
            return True, f"Opened Instagram profile for {display_name}"
        else:
            return False, f"Failed to open Instagram: {error}"
    
    except Exception as e:
        logger.error(f"Error opening Instagram: {e}")
        return False, f"Error opening Instagram: {str(e)}"

def make_phone_call(contact_name=None, phone_number=None):
    """
    Initiate a phone call using Android intent.
    
    Args:
        contact_name: Name of contact to call
        phone_number: Direct phone number
    
    Returns:
        (success, message)
    """
    try:
        target_number = None
        
        if contact_name:
            found_name, contact_info, phone_num = contact_search(contact_name, field='phone')
            
            if not found_name:
                return False, f"Contact '{contact_name}' not found in contacts"
            
            if not phone_num:
                return False, f"No phone number for '{found_name}'"
            
            target_number = validate_phone_number(phone_num)
            display_name = found_name
            
        elif phone_number:
            target_number = validate_phone_number(phone_number)
            display_name = phone_number
        else:
            return False, "No contact name or phone number provided"
        
        if not target_number:
            return False, "Invalid phone number format"
        
        # Make phone call
        intent_cmd = f"am start -a android.intent.action.CALL -d 'tel:{target_number}'"
        logger.info(f"Initiating call to {display_name}: {intent_cmd}")
        
        success, output, error = execute_shell_command(intent_cmd, retries=2)
        
        if success:
            return True, f"Calling {display_name}"
        else:
            return False, f"Failed to initiate call: {error}"
    
    except Exception as e:
        logger.error(f"Error making phone call: {e}")
        return False, f"Error making call: {str(e)}"

def extract_intent_and_target(command):
    """
    Extract intent (action) and target (contact/number) from command.
    
    Returns:
        (intent, target, platform) tuple
        
    Examples:
        "open nafis chat in whatsapp" -> ("open_chat", "nafis", "whatsapp")
        "send message to sara on messenger" -> ("send_message", "sara", "messenger")
        "call ahmed" -> ("call", "ahmed", "phone")
        "whatsapp jamal" -> ("open_chat", "jamal", "whatsapp")
    """
    command = command.lower().strip()
    
    # WhatsApp patterns
    whatsapp_patterns = [
        r'open\s+(.+?)\s+(?:chat\s+)?(?:in\s+|on\s+)?(?:whatsapp|wp|whats\s*app)',
        r'(?:whatsapp|wp)\s+(?:chat\s+)?(?:with\s+)?(.+)',
        r'(?:send\s+)?(?:message|msg)\s+(?:to\s+)?(.+?)\s+(?:on\s+|in\s+)?(?:whatsapp|wp)',
        r'wa\s+(.+)',
    ]
    
    for pattern in whatsapp_patterns:
        match = re.search(pattern, command)
        if match:
            target = match.group(1).strip()
            return "open_chat", target, "whatsapp"
    
    # Messenger patterns
    messenger_patterns = [
        r'open\s+(.+?)\s+(?:chat\s+)?(?:in\s+|on\s+)?(?:messenger|fb|facebook)',
        r'(?:messenger|fb)\s+(?:chat\s+)?(?:with\s+)?(.+)',
        r'(?:send\s+)?(?:message|msg)\s+(?:to\s+)?(.+?)\s+(?:on\s+|in\s+)?(?:messenger|fb|facebook)',
    ]
    
    for pattern in messenger_patterns:
        match = re.search(pattern, command)
        if match:
            target = match.group(1).strip()
            return "send_message", target, "messenger"
    
    # Instagram patterns
    instagram_patterns = [
        r'open\s+(.+?)\s+(?:profile\s+)?(?:on\s+|in\s+)?(?:instagram|ig|insta)',
        r'(?:instagram|ig|insta)\s+(?:profile\s+)?(?:of\s+)?(.+)',
        r'(?:follow|check)\s+(.+?)\s+(?:on\s+)?(?:instagram|ig)',
    ]
    
    for pattern in instagram_patterns:
        match = re.search(pattern, command)
        if match:
            target = match.group(1).strip()
            return "open_profile", target, "instagram"
    
    # Phone call patterns
    call_patterns = [
        r'call\s+(.+)',
        r'phone\s+(.+)',
        r'dial\s+(.+)',
    ]
    
    for pattern in call_patterns:
        match = re.search(pattern, command)
        if match:
            target = match.group(1).strip()
            return "call", target, "phone"
    
    return None, None, None

def process_contact_command(command):
    """
    Process contact-related commands (WhatsApp, Messenger, calls, etc.)
    
    Returns:
        (success, message) tuple
    """
    intent, target, platform = extract_intent_and_target(command)
    
    if not intent or not target:
        return False, "Could not understand the contact command"
    
    logger.info(f"Processing contact command - Intent: {intent}, Target: {target}, Platform: {platform}")
    
    # WhatsApp
    if platform == "whatsapp":
        return open_whatsapp_chat(contact_name=target)
    
    # Messenger
    elif platform == "messenger":
        return open_messenger_chat(contact_name=target)
    
    # Instagram
    elif platform == "instagram":
        return open_instagram_profile(contact_name=target)
    
    # Phone call
    elif platform == "phone":
        return make_phone_call(contact_name=target)
    
    else:
        return False, f"Unsupported platform: {platform}"

def process_general_command(command):
    """
    Process general commands (non-contact related).
    
    Returns:
        (success, message) tuple
    """
    command_lower = command.lower().strip()
    
    # Time query
    if any(word in command_lower for word in ['time', 'clock']):
        success, output, error = execute_shell_command("date '+%I:%M %p'")
        if success:
            return True, f"Current time is {output.strip()}"
        else:
            return False, "Could not get current time"
    
    # Date query
    if any(word in command_lower for word in ['date', 'today']):
        success, output, error = execute_shell_command("date '+%B %d, %Y'")
        if success:
            return True, f"Today is {output.strip()}"
        else:
            return False, "Could not get current date"
    
    # Battery status
    if 'battery' in command_lower:
        success, output, error = execute_shell_command("termux-battery-status")
        if success:
            try:
                battery_info = json.loads(output)
                level = battery_info.get('percentage', 'unknown')
                status = battery_info.get('status', 'unknown')
                return True, f"Battery level is {level}% and {status}"
            except:
                return False, "Could not parse battery information"
        else:
            return False, "Could not get battery status"
    
    # Volume control
    if 'volume' in command_lower:
        if 'up' in command_lower:
            success, _, _ = execute_shell_command("input keyevent 24")
            return success, "Volume increased" if success else "Failed to increase volume"
        elif 'down' in command_lower:
            success, _, _ = execute_shell_command("input keyevent 25")
            return success, "Volume decreased" if success else "Failed to decrease volume"
        elif 'mute' in command_lower or 'silent' in command_lower:
            success, _, _ = execute_shell_command("input keyevent 164")
            return success, "Volume muted" if success else "Failed to mute volume"
    
    # Screen brightness
    if 'brightness' in command_lower:
        if 'increase' in command_lower or 'up' in command_lower:
            success, _, _ = execute_shell_command("input keyevent 221")
            return success, "Brightness increased" if success else "Failed to increase brightness"
        elif 'decrease' in command_lower or 'down' in command_lower:
            success, _, _ = execute_shell_command("input keyevent 220")
            return success, "Brightness decreased" if success else "Failed to decrease brightness"
    
    # Open apps
    if 'open' in command_lower:
        if 'whatsapp' in command_lower:
            success, _, _ = execute_shell_command("am start -n com.whatsapp/.HomeActivity")
            return success, "Opening WhatsApp" if success else "Failed to open WhatsApp"
        elif 'messenger' in command_lower:
            success, _, _ = execute_shell_command("am start -n com.facebook.orca/.auth.StartScreenActivity")
            return success, "Opening Messenger" if success else "Failed to open Messenger"
        elif 'instagram' in command_lower:
            success, _, _ = execute_shell_command("am start -n com.instagram.android/.activity.MainTabActivity")
            return success, "Opening Instagram" if success else "Failed to open Instagram"
        elif 'browser' in command_lower or 'chrome' in command_lower:
            success, _, _ = execute_shell_command("am start -a android.intent.action.VIEW -d 'https://www.google.com'")
            return success, "Opening browser" if success else "Failed to open browser"
    
    # Search
    if 'search' in command_lower or 'google' in command_lower:
        match = re.search(r'(?:search|google)\s+(?:for\s+)?(.+)', command_lower)
        if match:
            query = match.group(1).strip()
            encoded_query = query.replace(' ', '+')
            success, _, _ = execute_shell_command(f"am start -a android.intent.action.VIEW -d 'https://www.google.com/search?q={encoded_query}'")
            return success, f"Searching for {query}" if success else "Failed to perform search"
    
    return False, "Command not recognized"

def process_command(command):
    """
    Main command processing function with refactored logic.
    
    Returns:
        (success, message) tuple
    """
    if not command or not command.strip():
        return False, "Empty command"
    
    command = command.strip()
    logger.info(f"Processing command: {command}")
    
    # Check if it's a contact-related command
    intent, target, platform = extract_intent_and_target(command)
    
    if intent and target and platform:
        return process_contact_command(command)
    else:
        return process_general_command(command)

@app.route('/')
def index():
    """Render the main UI"""
    return render_template('index.html')

@app.route('/api/command', methods=['POST'])
def handle_command():
    """Handle voice command from UI"""
    try:
        data = request.get_json()
        command = data.get('command', '').strip()
        
        if not command:
            return jsonify({
                'success': False,
                'message': 'No command provided'
            })
        
        success, message = process_command(command)
        
        return jsonify({
            'success': success,
            'message': message
        })
    
    except Exception as e:
        logger.error(f"Error handling command: {e}")
        return jsonify({
            'success': False,
            'message': f'Error processing command: {str(e)}'
        })

@app.route('/api/contacts', methods=['GET'])
def get_contacts():
    """Get all contacts"""
    return jsonify({
        'success': True,
        'contacts': contacts_data
    })

@app.route('/api/contacts/search', methods=['GET'])
def search_contact():
    """Search for a specific contact"""
    name = request.args.get('name', '')
    
    if not name:
        return jsonify({
            'success': False,
            'message': 'No name provided'
        })
    
    found_name, contact_info, _ = contact_search(name)
    
    if found_name:
        return jsonify({
            'success': True,
            'contact': {
                'name': found_name,
                'info': contact_info
            }
        })
    else:
        return jsonify({
            'success': False,
            'message': f'Contact "{name}" not found'
        })

@app.route('/api/reload-contacts', methods=['POST'])
def reload_contacts():
    """Reload contacts from file"""
    success = load_contacts()
    return jsonify({
        'success': success,
        'message': f'Loaded {len(contacts_data)} contacts' if success else 'Failed to load contacts',
        'count': len(contacts_data)
    })

if __name__ == '__main__':
    logger.info("Starting JARVIS V55 Flask Application")
    
    # Load contacts on startup
    load_contacts()
    
    # Run Flask app
    port = int(os.environ.get('PORT', 5000))
    app.run(host='0.0.0.0', port=port, debug=False)
