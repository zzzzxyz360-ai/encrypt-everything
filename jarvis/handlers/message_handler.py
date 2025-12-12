"""
Message automation handler for Jarvis.

Handles sending messages via various platforms (WhatsApp, SMS, etc.).
"""

import logging
import subprocess
from typing import Dict, Any, Optional
from ..voice_handler import Intent


class MessageHandler:
    """Handler for message automation tasks."""
    
    def __init__(self, config: Dict[str, Any]):
        """Initialize message handler with configuration."""
        self.config = config
        self.logger = logging.getLogger(__name__)
        
    def handle_intent(self, intent: Intent) -> bool:
        """
        Handle a message-related intent.
        
        Args:
            intent: Parsed intent from voice command
            
        Returns:
            True if message was sent successfully, False otherwise
        """
        try:
            if intent.action == "send_message":
                return self._send_message(intent.params)
            elif intent.action == "whatsapp_message":
                return self._send_whatsapp_message(intent.params)
            else:
                self.logger.warning(f"Unknown message action: {intent.action}")
                return False
                
        except Exception as e:
            self.logger.error(f"Error handling message intent: {e}")
            return False
    
    def _send_message(self, params: Dict[str, Any]) -> bool:
        """
        Send a general message.
        
        Args:
            params: Message parameters including recipient and message
            
        Returns:
            True if successful, False otherwise
        """
        recipient = params.get("recipient", "").strip()
        message = params.get("message", "").strip()
        
        if not recipient or not message:
            self.logger.error("Missing recipient or message")
            return False
        
        self.logger.info(f"Sending message to {recipient}: {message}")
        
        # Default to WhatsApp if not specified
        return self._send_whatsapp_message({"recipient": recipient, "message": message})
    
    def _send_whatsapp_message(self, params: Dict[str, Any]) -> bool:
        """
        Send a WhatsApp message using termux-api.
        
        Args:
            params: Message parameters
            
        Returns:
            True if successful, False otherwise
        """
        recipient = params.get("recipient", "").strip()
        message = params.get("message", "").strip()
        
        if not recipient or not message:
            self.logger.error("Missing recipient or message for WhatsApp")
            return False
        
        try:
            # Try termux-api WhatsApp contact lookup
            contact_result = subprocess.run(
                ["termux-contact-list"],
                capture_output=True,
                text=True,
                timeout=10
            )
            
            if contact_result.returncode == 0:
                import json
                contacts = json.loads(contact_result.stdout)
                phone_number = self._find_contact_phone(contacts, recipient)
                
                if phone_number:
                    self.logger.info(f"Found contact {recipient} with phone {phone_number}")
                    return self._open_whatsapp_chat(phone_number, message)
                else:
                    self.logger.warning(f"Contact {recipient} not found, trying direct chat")
                    # Try opening WhatsApp with contact name directly
                    return self._open_whatsapp_contact(recipient, message)
            else:
                self.logger.warning("Could not access contacts, trying direct approach")
                return self._open_whatsapp_contact(recipient, message)
                
        except FileNotFoundError:
            self.logger.warning("termux-api not available for contact lookup")
            return self._open_whatsapp_contact(recipient, message)
        except Exception as e:
            self.logger.error(f"Error in WhatsApp messaging: {e}")
            return False
    
    def _find_contact_phone(self, contacts: list, recipient: str) -> Optional[str]:
        """
        Find phone number for a contact name.
        
        Args:
            contacts: List of contacts from termux-contact-list
            recipient: Contact name to find
            
        Returns:
            Phone number if found, None otherwise
        """
        recipient_lower = recipient.lower()
        
        for contact in contacts:
            name = contact.get("name", "").lower()
            if recipient_lower in name or name in recipient_lower:
                phones = contact.get("phone", [])
                if phones:
                    return phones[0].get("phone", "")
        
        return None
    
    def _open_whatsapp_chat(self, phone_number: str, message: str) -> bool:
        """
        Open WhatsApp chat with pre-filled message.
        
        Args:
            phone_number: Phone number to message
            message: Message to send
            
        Returns:
            True if successful, False otherwise
        """
        try:
            # Open WhatsApp with specific phone number and message
            result = subprocess.run(
                ["am", "start", 
                 "-a", "android.intent.action.VIEW",
                 "-d", f"whatsapp://send?phone={phone_number}&text={message}"],
                capture_output=True,
                timeout=5
            )
            
            if result.returncode == 0:
                self.logger.info(f"Opened WhatsApp chat with {phone_number}")
                return True
            else:
                self.logger.error(f"Failed to open WhatsApp chat: {result.stderr}")
                return False
                
        except Exception as e:
            self.logger.error(f"Error opening WhatsApp chat: {e}")
            return False
    
    def _open_whatsapp_contact(self, contact_name: str, message: str) -> bool:
        """
        Open WhatsApp with contact name (less reliable but fallback).
        
        Args:
            contact_name: Contact name to message
            message: Message to send
            
        Returns:
            True if successful, False otherwise
        """
        try:
            # Try to open WhatsApp with contact name search
            result = subprocess.run(
                ["am", "start", 
                 "-a", "android.intent.action.VIEW",
                 "-d", f"whatsapp://send?text={message}"],
                capture_output=True,
                timeout=5
            )
            
            if result.returncode == 0:
                self.logger.info(f"Opened WhatsApp for contact {contact_name}")
                return True
            else:
                self.logger.error(f"Failed to open WhatsApp: {result.stderr}")
                return False
                
        except Exception as e:
            self.logger.error(f"Error opening WhatsApp contact: {e}")
            return False


if __name__ == "__main__":
    # Test the message handler
    import sys
    sys.path.append("/home/engine/project")
    
    config = {"handlers": {"message": {"enabled": True, "default_app": "whatsapp"}}}
    handler = MessageHandler(config)
    
    # Test intent
    from jarvis.voice_handler import Intent, IntentType
    
    test_intent = Intent(
        intent_type=IntentType.SEND_MESSAGE,
        action="whatsapp_message",
        params={"recipient": "John Doe", "message": "Hello from Jarvis!"},
        confidence=0.9,
        raw_input="Send WhatsApp message to John Doe saying Hello from Jarvis!"
    )
    
    result = handler.handle_intent(test_intent)
    print(f"Message sent: {result}")