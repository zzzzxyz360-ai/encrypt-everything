"""
Call automation handler for Jarvis.

Handles making phone calls using termux-api.
"""

import logging
import re
import subprocess
from typing import Dict, Any, Optional
from ..voice_handler import Intent


class CallHandler:
    """Handler for call automation tasks."""
    
    def __init__(self, config: Dict[str, Any]):
        """Initialize call handler with configuration."""
        self.config = config
        self.logger = logging.getLogger(__name__)
        
    def handle_intent(self, intent: Intent) -> bool:
        """
        Handle a call-related intent.
        
        Args:
            intent: Parsed intent from voice command
            
        Returns:
            True if call was initiated successfully, False otherwise
        """
        try:
            if intent.action == "make_call":
                return self._make_call(intent.params)
            else:
                self.logger.warning(f"Unknown call action: {intent.action}")
                return False
                
        except Exception as e:
            self.logger.error(f"Error handling call intent: {e}")
            return False
    
    def _make_call(self, params: Dict[str, Any]) -> bool:
        """
        Make a phone call.
        
        Args:
            params: Call parameters including number and SIM
            
        Returns:
            True if successful, False otherwise
        """
        number = self._clean_phone_number(params.get("number", ""))
        sim = params.get("sim")
        
        if not number:
            self.logger.error("No phone number provided")
            return False
        
        self.logger.info(f"Initiating call to {number}" + (f" using SIM {sim}" if sim else ""))
        
        try:
            if sim:
                # Use termux-telephony-call with specific SIM
                result = subprocess.run(
                    ["termux-telephony-call", "-d", str(sim), number],
                    capture_output=True,
                    text=True,
                    timeout=10
                )
            else:
                # Use termux-telephony-call
                result = subprocess.run(
                    ["termux-telephony-call", number],
                    capture_output=True,
                    text=True,
                    timeout=10
                )
            
            if result.returncode == 0:
                self.logger.info(f"Successfully initiated call to {number}")
                return True
            else:
                self.logger.error(f"Call failed: {result.stderr}")
                return self._fallback_call_method(number, sim)
                
        except FileNotFoundError:
            self.logger.warning("termux-telephony-call not available, trying fallback")
            return self._fallback_call_method(number, sim)
        except Exception as e:
            self.logger.error(f"Error making call: {e}")
            return self._fallback_call_method(number, sim)
    
    def _fallback_call_method(self, number: str, sim: Optional[str] = None) -> bool:
        """
        Fallback method to initiate call using Android intent.
        
        Args:
            number: Phone number to call
            sim: SIM slot (1 or 2)
            
        Returns:
            True if successful, False otherwise
        """
        try:
            # Use Android Intent to initiate call
            intent_action = "android.intent.action.CALL"
            
            if sim == "1" or sim == 1:
                # For SIM 1, we can specify the subscription
                result = subprocess.run(
                    ["am", "start", 
                     "-a", intent_action,
                     "-d", f"tel:{number}",
                     "--ei", "android.telecom.extra.PHONE_ACCOUNT_HANDLE", "1"],
                    capture_output=True,
                    timeout=5
                )
            elif sim == "2" or sim == 2:
                # For SIM 2, try to specify second subscription
                result = subprocess.run(
                    ["am", "start", 
                     "-a", intent_action,
                     "-d", f"tel:{number}",
                     "--ei", "android.telecom.extra.PHONE_ACCOUNT_HANDLE", "2"],
                    capture_output=True,
                    timeout=5
                )
            else:
                # Default call without SIM specification
                result = subprocess.run(
                    ["am", "start", 
                     "-a", intent_action,
                     "-d", f"tel:{number}"],
                    capture_output=True,
                    timeout=5
                )
            
            if result.returncode == 0:
                self.logger.info(f"Fallback call initiated to {number}")
                return True
            else:
                self.logger.error(f"Fallback call failed: {result.stderr}")
                return False
                
        except Exception as e:
            self.logger.error(f"Fallback call method error: {e}")
            return False
    
    def _clean_phone_number(self, number: str) -> str:
        """
        Clean and format phone number.
        
        Args:
            number: Raw phone number
            
        Returns:
            Cleaned phone number
        """
        # Remove common formatting characters
        cleaned = re.sub(r'[\s\-\(\)]', '', number.strip())
        
        # Ensure it starts with + or digits
        if not re.match(r'^[\+\d]', cleaned):
            self.logger.warning(f"Invalid phone number format: {number}")
            return ""
        
        return cleaned


if __name__ == "__main__":
    # Test the call handler
    import sys
    sys.path.append("/home/engine/project")
    
    config = {"handlers": {"call": {"enabled": True, "sim_default": 1}}}
    handler = CallHandler(config)
    
    # Test intent
    from jarvis.voice_handler import Intent, IntentType
    
    test_intent = Intent(
        intent_type=IntentType.MAKE_CALL,
        action="make_call",
        params={"number": "+1234567890"},
        confidence=0.9,
        raw_input="Call +1234567890"
    )
    
    result = handler.handle_intent(test_intent)
    print(f"Call initiated: {result}")