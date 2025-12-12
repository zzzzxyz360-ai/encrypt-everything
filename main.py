"""
Main entry point for Jarvis Voice Assistant.

Orchestrates voice handling, dashboard display, and automation handlers.
"""

import asyncio
import json
import logging
import os
import signal
import sys
import threading
import time
from typing import Dict, Any, Optional
from pathlib import Path

# Add the project root to Python path
sys.path.insert(0, str(Path(__file__).parent))

from jarvis.voice_handler import VoiceHandler, Intent, IntentType
from jarvis.dashboard import Dashboard
from jarvis.handlers import MessageHandler, CallHandler, MediaHandler


class JarvisMain:
    """
    Main orchestration class for Jarvis Voice Assistant.
    
    Coordinates:
    - Voice recognition and processing
    - Dashboard display and updates
    - Intent dispatch to handlers
    - Background task management
    - Error handling and logging
    """
    
    def __init__(self, config_path: str = "config.json"):
        """Initialize Jarvis with configuration."""
        self.config_path = config_path
        self.config = self._load_config()
        
        # Setup logging
        self._setup_logging()
        self.logger = logging.getLogger(__name__)
        
        # Components
        self.dashboard: Optional[Dashboard] = None
        self.voice_handler: Optional[VoiceHandler] = None
        self.handlers = {}
        
        # State
        self.running = False
        self.reload_config_event = threading.Event()
        
        # Register signal handlers
        signal.signal(signal.SIGINT, self._signal_handler)
        signal.signal(signal.SIGTERM, self._signal_handler)
        
        self.logger.info("Jarvis main initialization complete")
    
    def _load_config(self) -> Dict[str, Any]:
        """Load configuration from file."""
        try:
            with open(self.config_path, 'r') as f:
                return json.load(f)
        except FileNotFoundError:
            self.logger.warning(f"Config file {self.config_path} not found, using defaults")
            return self._get_default_config()
        except json.JSONDecodeError as e:
            self.logger.error(f"Invalid JSON in config file: {e}")
            return self._get_default_config()
    
    def _get_default_config(self) -> Dict[str, Any]:
        """Get default configuration."""
        return {
            "voice": {
                "timeout": 10,
                "max_retries": 3,
                "prompt": "What can I help you with?"
            },
            "dashboard": {
                "update_interval": 5,
                "max_log_entries": 50,
                "theme": "default"
            },
            "system": {
                "battery_check_interval": 30,
                "time_format": "%Y-%m-%d %H:%M:%S"
            },
            "handlers": {
                "message": {"enabled": True, "default_app": "whatsapp"},
                "call": {"enabled": True, "sim_default": 1},
                "media": {"enabled": True, "default_player": "spotify"}
            },
            "logging": {
                "level": "INFO",
                "format": "%(asctime)s - %(name)s - %(levelname)s - %(message)s"
            }
        }
    
    def _setup_logging(self):
        """Setup logging configuration."""
        log_config = self.config.get("logging", {})
        log_level = getattr(logging, log_config.get("level", "INFO").upper())
        log_format = log_config.get("format", "%(asctime)s - %(name)s - %(levelname)s - %(message)s")
        
        # Configure logging
        logging.basicConfig(
            level=log_level,
            format=log_format,
            handlers=[
                logging.StreamHandler(sys.stdout),
                logging.FileHandler("jarvis.log")
            ]
        )
    
    def _signal_handler(self, signum, frame):
        """Handle system signals for graceful shutdown."""
        self.logger.info(f"Received signal {signum}, initiating graceful shutdown...")
        self.running = False
    
    def _signal_handler_reload(self, signum, frame):
        """Handle signal for configuration reload."""
        self.logger.info("Configuration reload requested")
        self.reload_config_event.set()
    
    def _initialize_components(self):
        """Initialize all components."""
        try:
            # Initialize dashboard
            self.logger.info("Initializing dashboard...")
            self.dashboard = Dashboard(self.config)
            
            # Initialize voice handler
            voice_config = self.config.get("voice", {})
            self.voice_handler = VoiceHandler(
                timeout=voice_config.get("timeout", 10),
                max_retries=voice_config.get("max_retries", 3),
                on_listening=self._on_voice_listening,
                on_error=self._on_voice_error,
                on_intent=self._on_voice_intent
            )
            
            # Initialize handlers
            self._initialize_handlers()
            
            self.logger.info("All components initialized successfully")
            
        except Exception as e:
            self.logger.error(f"Error initializing components: {e}")
            raise
    
    def _initialize_handlers(self):
        """Initialize automation handlers."""
        handlers_config = self.config.get("handlers", {})
        
        if handlers_config.get("message", {}).get("enabled", True):
            self.handlers["message"] = MessageHandler(self.config)
            self.logger.info("Message handler initialized")
        
        if handlers_config.get("call", {}).get("enabled", True):
            self.handlers["call"] = CallHandler(self.config)
            self.logger.info("Call handler initialized")
        
        if handlers_config.get("media", {}).get("enabled", True):
            self.handlers["media"] = MediaHandler(self.config)
            self.logger.info("Media handler initialized")
    
    def _on_voice_listening(self, message: str):
        """Callback when voice listening starts."""
        if self.dashboard:
            self.dashboard.set_listening(True)
            self.dashboard.add_log_entry(message, category="info")
    
    def _on_voice_error(self, error: str):
        """Callback when voice error occurs."""
        if self.dashboard:
            self.dashboard.add_log_entry(error, level="error", category="error")
    
    def _on_voice_intent(self, intent: Intent):
        """Callback when intent is parsed."""
        if self.dashboard:
            category = "action"
            level = "info"
            
            if intent.intent_type == IntentType.UNKNOWN:
                category = "warning"
                level = "warning"
            elif intent.intent_type in [IntentType.SEND_MESSAGE, IntentType.MAKE_CALL, IntentType.PLAY_MEDIA]:
                category = "success"
                level = "info"
            
            self.dashboard.add_log_entry(
                f"Intent: {intent.action} - {intent.params}",
                level=level,
                category=category
            )
    
    def _dispatch_intent(self, intent: Intent) -> bool:
        """
        Dispatch intent to appropriate handler.
        
        Args:
            intent: Parsed intent to dispatch
            
        Returns:
            True if handled successfully, False otherwise
        """
        try:
            # Map intent types to handlers
            handler_map = {
                IntentType.SEND_MESSAGE: "message",
                IntentType.MAKE_CALL: "call", 
                IntentType.PLAY_MEDIA: "media"
            }
            
            handler_name = handler_map.get(intent.intent_type)
            
            if not handler_name:
                self.logger.warning(f"No handler for intent type: {intent.intent_type}")
                if self.dashboard:
                    self.dashboard.add_log_entry(
                        f"No handler for {intent.intent_type.value}",
                        level="warning",
                        category="warning"
                    )
                return False
            
            handler = self.handlers.get(handler_name)
            if not handler:
                self.logger.error(f"Handler {handler_name} not available")
                return False
            
            self.logger.info(f"Dispatching intent to {handler_name} handler")
            
            # Handle the intent
            success = handler.handle_intent(intent)
            
            if success:
                self.logger.info(f"Intent handled successfully by {handler_name}")
                if self.dashboard:
                    self.dashboard.add_log_entry(
                        f"Successfully executed: {intent.action}",
                        level="info",
                        category="success"
                    )
            else:
                self.logger.error(f"Intent handling failed by {handler_name}")
                if self.dashboard:
                    self.dashboard.add_log_entry(
                        f"Failed to execute: {intent.action}",
                        level="error",
                        category="error"
                    )
            
            return success
            
        except Exception as e:
            self.logger.error(f"Error dispatching intent: {e}")
            if self.dashboard:
                self.dashboard.add_log_entry(
                    f"Error dispatching intent: {e}",
                    level="error",
                    category="error"
                )
            return False
    
    def _reload_configuration(self):
        """Reload configuration and update components."""
        try:
            self.logger.info("Reloading configuration...")
            
            # Reload config
            old_config = self.config
            self.config = self._load_config()
            
            # Update handlers with new config
            for handler in self.handlers.values():
                handler.config = self.config
            
            if self.dashboard:
                self.dashboard.config = self.config
            
            self.logger.info("Configuration reloaded successfully")
            
            if self.dashboard:
                self.dashboard.add_log_entry("Configuration reloaded", category="success")
                
        except Exception as e:
            self.logger.error(f"Error reloading configuration: {e}")
            # Revert to old config on failure
            self.config = old_config
            if self.dashboard:
                self.dashboard.add_log_entry(
                    f"Configuration reload failed: {e}",
                    level="error",
                    category="error"
                )
    
    def _handle_system_commands(self, intent: Intent) -> bool:
        """
        Handle system-level commands.
        
        Args:
            intent: Intent to check
            
        Returns:
            True if system command was handled, False otherwise
        """
        # Handle exit command
        if intent.action == "exit" or "exit" in intent.raw_input.lower():
            self.logger.info("Exit command received")
            if self.dashboard:
                self.dashboard.add_log_entry("Exit command received", category="warning")
            self.running = False
            return True
        
        # Handle config reload command
        if "reload" in intent.raw_input.lower() and "config" in intent.raw_input.lower():
            self.logger.info("Config reload command received")
            self._reload_configuration()
            return True
        
        return False
    
    def _conversation_loop(self):
        """Main conversation loop."""
        self.logger.info("Starting conversation loop")
        
        voice_config = self.config.get("voice", {})
        prompt = voice_config.get("prompt", "What can I help you with?")
        
        while self.running:
            try:
                # Check for config reload signal
                if self.reload_config_event.is_set():
                    self.reload_config_event.clear()
                    continue  # Restart loop with new config
                
                # Listen and process voice command
                intent = self.voice_handler.listen_with_retry(prompt)
                
                if not intent:
                    # No speech recognized, continue listening
                    continue
                
                # Stop listening animation
                if self.dashboard:
                    self.dashboard.set_listening(False)
                
                # Check for system commands first
                if self._handle_system_commands(intent):
                    break
                
                # Dispatch to appropriate handler
                if intent.intent_type != IntentType.UNKNOWN:
                    success = self._dispatch_intent(intent)
                    
                    # Provide voice feedback
                    if success:
                        self.voice_handler.speak("Command completed successfully")
                    else:
                        self.voice_handler.speak("Sorry, I couldn't complete that command")
                
            except KeyboardInterrupt:
                self.logger.info("Conversation loop interrupted by user")
                break
            except Exception as e:
                self.logger.error(f"Error in conversation loop: {e}")
                if self.dashboard:
                    self.dashboard.add_log_entry(
                        f"Conversation loop error: {e}",
                        level="error",
                        category="error"
                    )
                
                # Brief pause before continuing
                time.sleep(1)
        
        self.logger.info("Conversation loop ended")
    
    def run(self):
        """Main entry point to run Jarvis."""
        try:
            self.logger.info("Starting Jarvis Voice Assistant...")
            
            # Initialize components
            self._initialize_components()
            
            # Start dashboard in separate thread
            dashboard_thread = threading.Thread(target=self._run_dashboard, daemon=True)
            dashboard_thread.start()
            
            # Wait a moment for dashboard to initialize
            time.sleep(2)
            
            # Add startup log entry
            if self.dashboard:
                self.dashboard.add_log_entry("Jarvis is ready!", category="success")
            
            # Start conversation loop
            self.running = True
            self._conversation_loop()
            
        except Exception as e:
            self.logger.error(f"Fatal error in main loop: {e}")
            if self.dashboard:
                self.dashboard.add_log_entry(f"Fatal error: {e}", level="error", category="error")
        finally:
            self.cleanup()
    
    def _run_dashboard(self):
        """Run the dashboard in a separate thread."""
        try:
            if self.dashboard:
                self.dashboard.run()
        except Exception as e:
            self.logger.error(f"Dashboard error: {e}")
    
    def cleanup(self):
        """Cleanup resources."""
        self.logger.info("Cleaning up resources...")
        
        self.running = False
        
        if self.dashboard:
            self.dashboard.stop()
        
        if self.dashboard:
            self.dashboard.add_log_entry("Jarvis shutting down", category="warning")
        
        self.logger.info("Cleanup complete")


def main():
    """Main entry point."""
    # Check if running in Termux environment
    if "TERMUX_VERSION" not in os.environ:
        print("Warning: This application is designed for Termux environment")
        print("Some features may not work properly outside of Termux")
    
    # Get config file path from command line args
    config_path = "config.json"
    if len(sys.argv) > 1:
        config_path = sys.argv[1]
    
    # Create and run Jarvis
    jarvis = JarvisMain(config_path)
    
    try:
        jarvis.run()
    except KeyboardInterrupt:
        print("\\nJarvis interrupted by user")
    except Exception as e:
        print(f"Jarvis failed with error: {e}")
        sys.exit(1)


if __name__ == "__main__":
    main()