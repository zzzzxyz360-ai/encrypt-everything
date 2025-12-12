"""
Media handler for YouTube, Instagram, Facebook, and Google searches.
Builds search URLs, opens apps, and taps first result.
"""

import logging
import time
import urllib.parse
from typing import Tuple, Optional
from pathlib import Path
import json

logger = logging.getLogger(__name__)


def _load_config() -> dict:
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
        platform: 'youtube', 'instagram', 'facebook', 'google'
        action: 'first_result' or other action name
    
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


def _tap_coordinates(x: int, y: int) -> Tuple[bool, str]:
    """
    Tap at specific coordinates.
    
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
        return True, f"Tapped first result at ({x}, {y})"
    else:
        return False, f"Failed to tap: {error}"


def search_youtube(query: str, tap_first: bool = True, wait_delay: float = 2.0) -> Tuple[bool, str]:
    """
    Search YouTube for a query.
    
    Args:
        query: Search query
        tap_first: Whether to tap the first result (requires config coordinates)
        wait_delay: Time to wait after opening (seconds)
    
    Returns:
        (success, message) tuple
    """
    if not query:
        logger.error("No search query provided")
        return False, "No search query provided"
    
    # Build YouTube search URL
    encoded_query = urllib.parse.quote(query)
    search_url = f"https://www.youtube.com/results?search_query={encoded_query}"
    
    logger.info(f"Opening YouTube search: {query}")
    
    # Open YouTube with search
    open_cmd = f"am start -a android.intent.action.VIEW -d '{search_url}' com.google.android.youtube"
    success, _, error = _execute_adb_command(open_cmd)
    
    if not success:
        return False, f"Failed to open YouTube: {error}"
    
    logger.info(f"Opened YouTube search for: {query}")
    
    if wait_delay > 0:
        logger.info(f"Waiting {wait_delay}s for YouTube to load")
        time.sleep(wait_delay)
    
    if tap_first:
        x, y = _get_config_coordinates('youtube', 'first_result')
        if x is not None and y is not None:
            time.sleep(0.5)
            success, tap_msg = _tap_coordinates(x, y)
            if success:
                return True, f"Searched YouTube for '{query}' and tapped first result"
            else:
                logger.warning(f"Could not tap first result: {tap_msg}")
        else:
            logger.info("No YouTube first_result coordinates configured")
    
    return True, f"Searched YouTube for '{query}'"


def search_google(query: str, tap_first: bool = False, wait_delay: float = 2.0) -> Tuple[bool, str]:
    """
    Search Google for a query.
    
    Args:
        query: Search query
        tap_first: Whether to tap the first result (requires config coordinates)
        wait_delay: Time to wait after opening (seconds)
    
    Returns:
        (success, message) tuple
    """
    if not query:
        logger.error("No search query provided")
        return False, "No search query provided"
    
    # Build Google search URL
    encoded_query = urllib.parse.quote(query)
    search_url = f"https://www.google.com/search?q={encoded_query}"
    
    logger.info(f"Opening Google search: {query}")
    
    # Open Chrome/browser with search
    open_cmd = f"am start -a android.intent.action.VIEW -d '{search_url}'"
    success, _, error = _execute_adb_command(open_cmd)
    
    if not success:
        return False, f"Failed to open Google search: {error}"
    
    logger.info(f"Opened Google search for: {query}")
    
    if wait_delay > 0:
        logger.info(f"Waiting {wait_delay}s for search results to load")
        time.sleep(wait_delay)
    
    if tap_first:
        x, y = _get_config_coordinates('google', 'first_result')
        if x is not None and y is not None:
            time.sleep(0.5)
            success, tap_msg = _tap_coordinates(x, y)
            if success:
                return True, f"Searched Google for '{query}' and tapped first result"
            else:
                logger.warning(f"Could not tap first result: {tap_msg}")
        else:
            logger.info("No Google first_result coordinates configured")
    
    return True, f"Searched Google for '{query}'"


def search_instagram(query: str, tap_first: bool = True, wait_delay: float = 2.0) -> Tuple[bool, str]:
    """
    Search Instagram for a query (hashtag or account).
    
    Args:
        query: Search query (hashtag or username)
        tap_first: Whether to tap the first result (requires config coordinates)
        wait_delay: Time to wait after opening (seconds)
    
    Returns:
        (success, message) tuple
    """
    if not query:
        logger.error("No search query provided")
        return False, "No search query provided"
    
    # Build Instagram search URL
    search_url = f"https://instagram.com/explore/tags/{query.lstrip('#').replace(' ', '_')}"
    
    logger.info(f"Opening Instagram search: {query}")
    
    # Open Instagram with search
    open_cmd = f"am start -a android.intent.action.VIEW -d '{search_url}' com.instagram.android"
    success, _, error = _execute_adb_command(open_cmd)
    
    if not success:
        return False, f"Failed to open Instagram: {error}"
    
    logger.info(f"Opened Instagram search for: {query}")
    
    if wait_delay > 0:
        logger.info(f"Waiting {wait_delay}s for Instagram to load")
        time.sleep(wait_delay)
    
    if tap_first:
        x, y = _get_config_coordinates('instagram', 'first_result')
        if x is not None and y is not None:
            time.sleep(0.5)
            success, tap_msg = _tap_coordinates(x, y)
            if success:
                return True, f"Searched Instagram for '{query}' and tapped first result"
            else:
                logger.warning(f"Could not tap first result: {tap_msg}")
        else:
            logger.info("No Instagram first_result coordinates configured")
    
    return True, f"Searched Instagram for '{query}'"


def search_facebook(query: str, tap_first: bool = True, wait_delay: float = 2.0) -> Tuple[bool, str]:
    """
    Search Facebook for a query.
    
    Args:
        query: Search query
        tap_first: Whether to tap the first result (requires config coordinates)
        wait_delay: Time to wait after opening (seconds)
    
    Returns:
        (success, message) tuple
    """
    if not query:
        logger.error("No search query provided")
        return False, "No search query provided"
    
    # Build Facebook search URL
    encoded_query = urllib.parse.quote(query)
    search_url = f"https://facebook.com/search/top/?q={encoded_query}"
    
    logger.info(f"Opening Facebook search: {query}")
    
    # Open Facebook with search
    open_cmd = f"am start -a android.intent.action.VIEW -d '{search_url}' com.facebook.katana"
    success, _, error = _execute_adb_command(open_cmd)
    
    if not success:
        return False, f"Failed to open Facebook: {error}"
    
    logger.info(f"Opened Facebook search for: {query}")
    
    if wait_delay > 0:
        logger.info(f"Waiting {wait_delay}s for Facebook to load")
        time.sleep(wait_delay)
    
    if tap_first:
        x, y = _get_config_coordinates('facebook', 'first_result')
        if x is not None and y is not None:
            time.sleep(0.5)
            success, tap_msg = _tap_coordinates(x, y)
            if success:
                return True, f"Searched Facebook for '{query}' and tapped first result"
            else:
                logger.warning(f"Could not tap first result: {tap_msg}")
        else:
            logger.info("No Facebook first_result coordinates configured")
    
    return True, f"Searched Facebook for '{query}'"
