"""
Media automation handler for Jarvis.

Handles playing music and media using various players and APIs.
"""

import logging
import subprocess
from typing import Dict, Any
from ..voice_handler import Intent


class MediaHandler:
    """Handler for media automation tasks."""
    
    def __init__(self, config: Dict[str, Any]):
        """Initialize media handler with configuration."""
        self.config = config
        self.logger = logging.getLogger(__name__)
        self.default_player = config.get("handlers", {}).get("media", {}).get("default_player", "spotify")
        
    def handle_intent(self, intent: Intent) -> bool:
        """
        Handle a media-related intent.
        
        Args:
            intent: Parsed intent from voice command
            
        Returns:
            True if media was played successfully, False otherwise
        """
        try:
            if intent.action == "play_media":
                return self._play_media(intent.params)
            else:
                self.logger.warning(f"Unknown media action: {intent.action}")
                return False
                
        except Exception as e:
            self.logger.error(f"Error handling media intent: {e}")
            return False
    
    def _play_media(self, params: Dict[str, Any]) -> bool:
        """
        Play media content.
        
        Args:
            params: Media parameters including song and artist
            
        Returns:
            True if successful, False otherwise
        """
        song = params.get("song", "").strip()
        artist = params.get("artist", "").strip()
        
        if not song:
            self.logger.error("No song provided for playback")
            return False
        
        # Determine search query
        if artist:
            search_query = f"{song} {artist}"
            self.logger.info(f"Playing {song} by {artist}")
        else:
            search_query = song
            self.logger.info(f"Playing {song}")
        
        # Try different playback methods
        return (self._play_with_spotify(search_query) or 
                self._play_with_youtube(search_query) or
                self._play_with_default_player(search_query))
    
    def _play_with_spotify(self, search_query: str) -> bool:
        """
        Play music using Spotify.
        
        Args:
            search_query: Search query for the music
            
        Returns:
            True if successful, False otherwise
        """
        try:
            # Try opening Spotify app directly
            result = subprocess.run(
                ["am", "start", "-a", "android.intent.action.VIEW",
                 "-d", f"spotify:search:{search_query}"],
                capture_output=True,
                timeout=5
            )
            
            if result.returncode == 0:
                self.logger.info(f"Opened Spotify for search: {search_query}")
                return True
            else:
                self.logger.debug(f"Spotify direct intent failed, trying web search")
                return self._play_spotify_web(search_query)
                
        except Exception as e:
            self.logger.debug(f"Spotify error: {e}")
            return False
    
    def _play_spotify_web(self, search_query: str) -> bool:
        """
        Play music using Spotify Web.
        
        Args:
            search_query: Search query for the music
            
        Returns:
            True if successful, False otherwise
        """
        try:
            # Open Spotify Web with search
            encoded_query = search_query.replace(" ", "%20")
            spotify_url = f"https://open.spotify.com/search/{encoded_query}"
            
            result = subprocess.run(
                ["am", "start", "-a", "android.intent.action.VIEW",
                 "-d", spotify_url],
                capture_output=True,
                timeout=5
            )
            
            if result.returncode == 0:
                self.logger.info(f"Opened Spotify Web for: {search_query}")
                return True
            else:
                self.logger.debug(f"Spotify Web failed: {result.stderr}")
                return False
                
        except Exception as e:
            self.logger.debug(f"Spotify Web error: {e}")
            return False
    
    def _play_with_youtube(self, search_query: str) -> bool:
        """
        Play music using YouTube.
        
        Args:
            search_query: Search query for the music
            
        Returns:
            True if successful, False otherwise
        """
        try:
            # Open YouTube with search
            encoded_query = search_query.replace(" ", "%20")
            youtube_url = f"https://www.youtube.com/results?search_query={encoded_query}"
            
            result = subprocess.run(
                ["am", "start", "-a", "android.intent.action.VIEW",
                 "-d", youtube_url],
                capture_output=True,
                timeout=5
            )
            
            if result.returncode == 0:
                self.logger.info(f"Opened YouTube for: {search_query}")
                return True
            else:
                self.logger.debug(f"YouTube failed: {result.stderr}")
                return False
                
        except Exception as e:
            self.logger.debug(f"YouTube error: {e}")
            return False
    
    def _play_with_default_player(self, search_query: str) -> bool:
        """
        Play music using default music player.
        
        Args:
            search_query: Search query for the music
            
        Returns:
            True if successful, False otherwise
        """
        try:
            # Try to open with Android's default media search
            intent_action = "android.intent.action.MEDIA_SEARCH"
            result = subprocess.run(
                ["am", "start", 
                 "-a", intent_action,
                 "--es", "query", search_query],
                capture_output=True,
                timeout=5
            )
            
            if result.returncode == 0:
                self.logger.info(f"Opened default player for: {search_query}")
                return True
            else:
                self.logger.debug(f"Default player failed: {result.stderr}")
                return self._fallback_browser_search(search_query)
                
        except Exception as e:
            self.logger.debug(f"Default player error: {e}")
            return self._fallback_browser_search(search_query)
    
    def _fallback_browser_search(self, search_query: str) -> bool:
        """
        Fallback to browser search.
        
        Args:
            search_query: Search query for the music
            
        Returns:
            True if successful, False otherwise
        """
        try:
            # Open browser with search
            encoded_query = search_query.replace(" ", "+")
            google_url = f"https://www.google.com/search?q={encoded_query}+music"
            
            result = subprocess.run(
                ["am", "start", "-a", "android.intent.action.VIEW",
                 "-d", google_url],
                capture_output=True,
                timeout=5
            )
            
            if result.returncode == 0:
                self.logger.info(f"Opened browser search for: {search_query}")
                return True
            else:
                self.logger.error(f"Browser search failed: {result.stderr}")
                return False
                
        except Exception as e:
            self.logger.error(f"Browser search error: {e}")
            return False


if __name__ == "__main__":
    # Test the media handler
    import sys
    sys.path.append("/home/engine/project")
    
    config = {"handlers": {"media": {"enabled": True, "default_player": "spotify"}}}
    handler = MediaHandler(config)
    
    # Test intent
    from jarvis.voice_handler import Intent, IntentType
    
    test_intent = Intent(
        intent_type=IntentType.PLAY_MEDIA,
        action="play_media",
        params={"song": "Never Gonna Give You Up", "artist": "Rick Astley"},
        confidence=0.9,
        raw_input="Play Never Gonna Give You Up by Rick Astley"
    )
    
    result = handler.handle_intent(test_intent)
    print(f"Media played: {result}")