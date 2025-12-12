"""
Search handler for weather and generic search queries.
Launches Chrome with appropriate query strings.
"""

import logging
import time
import urllib.parse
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


def search_weather(location: str = None, wait_delay: float = 2.0) -> Tuple[bool, str]:
    """
    Search for weather information.
    
    Args:
        location: Location to search weather for (optional). If None, uses device location
        wait_delay: Time to wait after opening (seconds)
    
    Returns:
        (success, message) tuple
    """
    if location:
        query = f"weather in {location}"
        encoded_query = urllib.parse.quote(query)
        search_url = f"https://www.google.com/search?q={encoded_query}"
        logger.info(f"Searching weather for: {location}")
    else:
        # Google will use device location
        search_url = "https://www.google.com/search?q=weather"
        logger.info("Searching current location weather")
    
    # Open Chrome with weather search
    open_cmd = f"am start -a android.intent.action.VIEW -d '{search_url}'"
    success, _, error = _execute_adb_command(open_cmd)
    
    if not success:
        return False, f"Failed to search weather: {error}"
    
    if wait_delay > 0:
        logger.info(f"Waiting {wait_delay}s for weather search to load")
        time.sleep(wait_delay)
    
    if location:
        return True, f"Searched weather for {location}"
    else:
        return True, "Searched weather for current location"


def search_generic(query: str, wait_delay: float = 2.0) -> Tuple[bool, str]:
    """
    Perform a generic web search using Google.
    
    Args:
        query: Search query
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
    
    logger.info(f"Performing generic search: {query}")
    
    # Open Chrome/browser with search
    open_cmd = f"am start -a android.intent.action.VIEW -d '{search_url}'"
    success, _, error = _execute_adb_command(open_cmd)
    
    if not success:
        return False, f"Failed to search: {error}"
    
    if wait_delay > 0:
        logger.info(f"Waiting {wait_delay}s for search results to load")
        time.sleep(wait_delay)
    
    logger.info(f"Searched for: {query}")
    return True, f"Searched for {query}"


def search_news(query: str = None, wait_delay: float = 2.0) -> Tuple[bool, str]:
    """
    Search for news articles.
    
    Args:
        query: News query (optional). If None, uses general news
        wait_delay: Time to wait after opening (seconds)
    
    Returns:
        (success, message) tuple
    """
    if query:
        encoded_query = urllib.parse.quote(query)
        search_url = f"https://news.google.com/search?q={encoded_query}"
        logger.info(f"Searching news for: {query}")
    else:
        search_url = "https://news.google.com"
        logger.info("Opening Google News")
    
    # Open Chrome with news
    open_cmd = f"am start -a android.intent.action.VIEW -d '{search_url}'"
    success, _, error = _execute_adb_command(open_cmd)
    
    if not success:
        return False, f"Failed to open news: {error}"
    
    if wait_delay > 0:
        logger.info(f"Waiting {wait_delay}s for news to load")
        time.sleep(wait_delay)
    
    if query:
        return True, f"Searched news for {query}"
    else:
        return True, "Opened Google News"


def search_maps(location: str, wait_delay: float = 2.0) -> Tuple[bool, str]:
    """
    Search for a location on Google Maps.
    
    Args:
        location: Location to search for
        wait_delay: Time to wait after opening (seconds)
    
    Returns:
        (success, message) tuple
    """
    if not location:
        logger.error("No location provided")
        return False, "No location provided"
    
    # Build Google Maps URL
    encoded_location = urllib.parse.quote(location)
    search_url = f"https://maps.google.com/?q={encoded_location}"
    
    logger.info(f"Opening Maps for: {location}")
    
    # Open Maps or default browser
    open_cmd = f"am start -a android.intent.action.VIEW -d '{search_url}' com.google.android.apps.maps"
    success, _, error = _execute_adb_command(open_cmd)
    
    if not success:
        # Fallback to browser
        open_cmd = f"am start -a android.intent.action.VIEW -d '{search_url}'"
        success, _, error = _execute_adb_command(open_cmd)
        if not success:
            return False, f"Failed to open Maps: {error}"
    
    if wait_delay > 0:
        logger.info(f"Waiting {wait_delay}s for maps to load")
        time.sleep(wait_delay)
    
    logger.info(f"Searched Maps for: {location}")
    return True, f"Opened Maps for {location}"


def search_wikipedia(query: str, wait_delay: float = 2.0) -> Tuple[bool, str]:
    """
    Search Wikipedia for a topic.
    
    Args:
        query: Search query
        wait_delay: Time to wait after opening (seconds)
    
    Returns:
        (success, message) tuple
    """
    if not query:
        logger.error("No search query provided")
        return False, "No search query provided"
    
    # Build Wikipedia search URL
    encoded_query = urllib.parse.quote(query)
    search_url = f"https://en.wikipedia.org/w/api.php?action=query&list=search&srsearch={encoded_query}&format=json"
    
    logger.info(f"Searching Wikipedia for: {query}")
    
    # Open browser with search
    open_cmd = f"am start -a android.intent.action.VIEW -d 'https://en.wikipedia.org/wiki/Special:Search?search={encoded_query}'"
    success, _, error = _execute_adb_command(open_cmd)
    
    if not success:
        return False, f"Failed to search Wikipedia: {error}"
    
    if wait_delay > 0:
        logger.info(f"Waiting {wait_delay}s for Wikipedia to load")
        time.sleep(wait_delay)
    
    logger.info(f"Searched Wikipedia for: {query}")
    return True, f"Searched Wikipedia for {query}"
