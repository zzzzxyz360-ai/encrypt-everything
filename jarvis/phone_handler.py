"""
Phone handler for dialing numbers with SIM selection support.
Supports SIM1 (default) and SIM2 (via 'using SIM 2' instruction).
"""

import logging
import re
from typing import Tuple, Optional

logger = logging.getLogger(__name__)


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


def _parse_sim_instruction(instruction: str) -> int:
    """
    Parse instruction to determine which SIM to use.
    
    Args:
        instruction: String that may contain "using SIM 2" or similar
    
    Returns:
        1 (SIM1) or 2 (SIM2)
    """
    if not instruction:
        return 1
    
    instruction_lower = instruction.lower()
    
    # Check for SIM 2 indicators
    if re.search(r'using\s+sim\s*2', instruction_lower) or \
       re.search(r'sim\s*2', instruction_lower):
        logger.info("SIM 2 detected from instruction")
        return 2
    
    # Default to SIM 1
    return 1


def dial_number(
    phone_number: str,
    sim: Optional[int] = None,
    instruction: Optional[str] = None
) -> Tuple[bool, str]:
    """
    Dial a phone number with optional SIM selection.
    
    Args:
        phone_number: Phone number to dial (with or without country code)
        sim: SIM slot to use (1 or 2). If None, checks instruction parameter
        instruction: Optional instruction string (e.g., "using SIM 2")
    
    Returns:
        (success, message) tuple
    """
    if not phone_number:
        logger.error("No phone number provided")
        return False, "No phone number provided"
    
    # Determine which SIM to use
    if sim is None:
        sim = _parse_sim_instruction(instruction or "")
    else:
        sim = max(1, min(2, int(sim)))  # Clamp to 1 or 2
    
    # Normalize phone number
    phone_number = str(phone_number).strip()
    
    logger.info(f"Dialing {phone_number} using SIM {sim}")
    
    if sim == 1:
        # Default SIM 1 - use standard tel intent
        dial_cmd = f"am start -a android.intent.action.CALL -d 'tel:{phone_number}'"
    else:
        # SIM 2 - use service call to select SIM
        # First, use service call to switch to SIM 2
        service_cmd = f"service call phone {sim}"
        success, _, error = _execute_adb_command(service_cmd)
        if not success:
            logger.warning(f"Failed to set SIM via service call: {error}")
        
        # Then dial with extra that specifies SIM
        dial_cmd = f"am start -a android.intent.action.CALL -d 'tel:{phone_number}' --ei com.android.phone.extra.SIM {sim}"
    
    success, _, error = _execute_adb_command(dial_cmd)
    
    if success:
        logger.info(f"Successfully dialed {phone_number}")
        return True, f"Calling {phone_number} on SIM {sim}"
    else:
        return False, f"Failed to dial number: {error}"


def dial_from_contact(
    contact_name: str,
    contact_phone: str,
    sim: Optional[int] = None,
    instruction: Optional[str] = None
) -> Tuple[bool, str]:
    """
    Dial a contact by name.
    
    Args:
        contact_name: Name of the contact
        contact_phone: Phone number of the contact
        sim: SIM slot to use (1 or 2). If None, checks instruction parameter
        instruction: Optional instruction string (e.g., "using SIM 2")
    
    Returns:
        (success, message) tuple
    """
    if not contact_phone:
        logger.error(f"No phone number for contact {contact_name}")
        return False, f"No phone number for contact {contact_name}"
    
    logger.info(f"Dialing contact {contact_name} at {contact_phone}")
    success, msg = dial_number(contact_phone, sim=sim, instruction=instruction)
    
    if success:
        return True, f"Calling {contact_name}"
    return False, msg


def end_call() -> Tuple[bool, str]:
    """
    End the current phone call.
    
    Returns:
        (success, message) tuple
    """
    logger.info("Ending current call")
    
    # Use KEYCODE_ENDCALL (5)
    end_cmd = "input keyevent 5"
    success, _, error = _execute_adb_command(end_cmd)
    
    if success:
        logger.info("Call ended")
        return True, "Call ended"
    else:
        return False, f"Failed to end call: {error}"


def answer_call() -> Tuple[bool, str]:
    """
    Answer an incoming call.
    
    Returns:
        (success, message) tuple
    """
    logger.info("Answering incoming call")
    
    # Use KEYCODE_CALL (5) or DPAD_CENTER
    answer_cmd = "input keyevent 232"  # KEYCODE_CALL
    success, _, error = _execute_adb_command(answer_cmd)
    
    if success:
        logger.info("Call answered")
        return True, "Call answered"
    else:
        return False, f"Failed to answer call: {error}"
