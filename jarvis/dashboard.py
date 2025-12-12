"""
Rich-based dashboard for Jarvis voice assistant.

Provides a live TUI with sections for listening animation, action log, and system status.
"""

import asyncio
import json
import logging
import os
import subprocess
import sys
from datetime import datetime
from threading import Event, Thread
from typing import Dict, List, Optional, Any
from dataclasses import dataclass, asdict

from rich.console import Console
from rich.live import Live
from rich.panel import Panel
from rich.layout import Layout
from rich.text import Text
from rich.align import Align
from rich.table import Table
from rich.columns import Columns
from rich.status import Status
from rich.progress import Progress, SpinnerColumn, TextColumn
from rich import box


@dataclass
class LogEntry:
    """Represents a log entry for the action log."""
    timestamp: str
    level: str
    message: str
    category: str = "info"
    
    def to_rich(self) -> Text:
        """Convert to Rich Text object."""
        color_map = {
            "info": "cyan",
            "success": "green", 
            "warning": "yellow",
            "error": "red",
            "action": "blue"
        }
        color = color_map.get(self.category, "white")
        
        text = Text()
        text.append(f"[{self.timestamp}] ", style="dim")
        text.append(f"{self.level.upper()}: ", style=color)
        text.append(self.message, style="white")
        return text


@dataclass
class SystemStatus:
    """System status information."""
    battery_percentage: Optional[int] = None
    current_time: str = ""
    is_charging: Optional[bool] = None
    temperature: Optional[str] = None


class Dashboard:
    """
    Rich-based TUI dashboard for Jarvis voice assistant.
    
    Displays:
    - Listening animation section
    - Recent action log
    - System status (battery, time)
    """
    
    def __init__(self, config: Dict[str, Any]):
        """Initialize dashboard with configuration."""
        self.config = config
        self.console = Console()
        
        # Dashboard state
        self.listening = False
        self.system_status = SystemStatus()
        self.action_log: List[LogEntry] = []
        self.running = False
        
        # Threading events
        self.stop_event = Event()
        self.update_event = Event()
        
        # Logging
        self.logger = logging.getLogger(__name__)
        
        # Layout
        self.layout = Layout()
        self._setup_layout()
        
    def _setup_layout(self):
        """Setup the dashboard layout."""
        self.layout.split(
            Layout(name="header", size=3),
            Layout(name="main"),
            Layout(name="footer", size=3)
        )
        
        self.layout["main"].split_row(
            Layout(name="left"),
            Layout(name="right")
        )
        
        self.layout["left"].split(
            Layout(name="listening", size=8),
            Layout(name="action_log")
        )
        
        self.layout["right"].split(
            Layout(name="system_status", size=8),
            Layout(name="commands")
        )
    
    def add_log_entry(self, message: str, level: str = "info", category: str = "info"):
        """Add a new entry to the action log."""
        timestamp = datetime.now().strftime("%H:%M:%S")
        entry = LogEntry(timestamp=timestamp, level=level, message=message, category=category)
        
        self.action_log.append(entry)
        
        # Keep log to max size
        max_entries = self.config.get("dashboard", {}).get("max_log_entries", 50)
        if len(self.action_log) > max_entries:
            self.action_log.pop(0)
        
        # Update display
        self.update_event.set()
    
    def set_listening(self, listening: bool):
        """Update listening state."""
        self.listening = listening
        self.update_event.set()
    
    def update_system_status(self, battery_percentage: Optional[int] = None, 
                           current_time: Optional[str] = None,
                           is_charging: Optional[bool] = None,
                           temperature: Optional[str] = None):
        """Update system status information."""
        if battery_percentage is not None:
            self.system_status.battery_percentage = battery_percentage
        if current_time is not None:
            self.system_status.current_time = current_time
        if is_charging is not None:
            self.system_status.is_charging = is_charging
        if temperature is not None:
            self.system_status.temperature = temperature
            
        self.update_event.set()
    
    def _render_header(self) -> Panel:
        """Render header section."""
        title = Text()
        title.append("🤖 ", style="bold blue")
        title.append("JARVIS Voice Assistant", style="bold white")
        title.append(" 🤖", style="bold blue")
        
        header_content = Align.center(title)
        return Panel(header_content, style="bold white", box=box.DOUBLE)
    
    def _render_listening(self) -> Panel:
        """Render listening section."""
        if self.listening:
            status = Status("🎤 Listening for voice commands...", console=self.console)
            content = Align.center(status)
        else:
            content = Align.center(Text("Ready for voice commands", style="dim"))
        
        return Panel(
            content,
            title="🎤 Voice Input",
            border_style="green" if self.listening else "blue",
            box=box.ROUNDED
        )
    
    def _render_action_log(self) -> Panel:
        """Render action log section."""
        if not self.action_log:
            content = Text("No actions yet", style="dim italic")
        else:
            content = Text()
            for entry in self.action_log[-8:]:  # Show last 8 entries
                content.append(entry.to_rich())
                content.append("\n")
        
        return Panel(
            content,
            title="📋 Action Log",
            border_style="cyan",
            box=box.ROUNDED
        )
    
    def _render_system_status(self) -> Panel:
        """Render system status section."""
        table = Table(show_header=False, box=None, padding=(0, 1))
        table.add_column("Key", style="bold cyan", width=12)
        table.add_column("Value", style="white")
        
        # Current time
        current_time = self.system_status.current_time or datetime.now().strftime(
            self.config.get("system", {}).get("time_format", "%Y-%m-%d %H:%M:%S")
        )
        table.add_row("🕐 Time:", current_time)
        
        # Battery status
        if self.system_status.battery_percentage is not None:
            battery = self.system_status.battery_percentage
            if battery > 50:
                battery_icon = "🔋"
                battery_style = "green"
            elif battery > 20:
                battery_icon = "🔋"
                battery_style = "yellow"
            else:
                battery_icon = "🪫"
                battery_style = "red"
                
            if self.system_status.is_charging:
                battery_icon = "⚡"
                
            table.add_row(
                "🔋 Battery:", 
                f"[{battery_style}]{battery}%[/ {battery_style}]{battery_icon}"
            )
        else:
            table.add_row("🔋 Battery:", "N/A")
        
        # Temperature if available
        if self.system_status.temperature:
            table.add_row("🌡️ Temperature:", self.system_status.temperature)
        
        return Panel(
            table,
            title="⚙️ System Status",
            border_style="magenta",
            box=box.ROUNDED
        )
    
    def _render_commands(self) -> Panel:
        """Render commands help section."""
        commands = [
            ("Voice Commands:", "bold cyan"),
            ("• Send message to [name] saying [message]", "dim"),
            ("• Call [number] or [contact name]", "dim"), 
            ("• Play [song/artist]", "dim"),
            ("• WhatsApp [name] [message]", "dim"),
            ("", ""),
            ("System Commands:", "bold cyan"),
            ("• Exit: Say 'exit' or Ctrl+C", "dim"),
            ("• Reload config: Ctrl+R", "dim")
        ]
        
        content = Text()
        for cmd, style in commands:
            if cmd and style:
                content.append(cmd, style=style)
            content.append("\n")
        
        return Panel(
            content,
            title="📖 Commands",
            border_style="yellow",
            box=box.ROUNDED
        )
    
    def _render_footer(self) -> Panel:
        """Render footer section."""
        footer_text = Text()
        footer_text.append("Press ", style="dim")
        footer_text.append("Ctrl+C", style="bold red")
        footer_text.append(" to exit • ", style="dim")
        footer_text.append("Press ", style="dim") 
        footer_text.append("Ctrl+R", style="bold yellow")
        footer_text.append(" to reload config", style="dim")
        
        content = Align.center(footer_text)
        return Panel(content, style="dim", box=box.SIMPLE)
    
    def _render_dashboard(self) -> Layout:
        """Render the complete dashboard."""
        # Update layout sections
        self.layout["header"] = self._render_header()
        self.layout["listening"] = self._render_listening()
        self.layout["action_log"] = self._render_action_log()
        self.layout["system_status"] = self._render_system_status()
        self.layout["commands"] = self._render_commands()
        self.layout["footer"] = self._render_footer()
        
        return self.layout
    
    def get_battery_status(self) -> Dict[str, Any]:
        """Get battery status using termux-battery-status."""
        try:
            result = subprocess.run(
                ["termux-battery-status"],
                capture_output=True,
                text=True,
                timeout=5
            )
            if result.returncode == 0:
                return json.loads(result.stdout)
        except (FileNotFoundError, subprocess.TimeoutExpired, json.JSONDecodeError):
            pass
        return {}
    
    def update_battery_info(self):
        """Update battery information in background."""
        battery_info = self.get_battery_status()
        
        percentage = battery_info.get("percentage")
        status = battery_info.get("status", "").lower()
        temperature = battery_info.get("temperature")
        
        is_charging = "charging" in status if status else None
        
        self.update_system_status(
            battery_percentage=percentage,
            is_charging=is_charging,
            temperature=f"{temperature}°C" if temperature else None
        )
    
    def start_background_tasks(self):
        """Start background tasks for status updates."""
        def battery_worker():
            """Background worker for battery updates."""
            interval = self.config.get("system", {}).get("battery_check_interval", 30)
            while not self.stop_event.is_set():
                try:
                    self.update_battery_info()
                    self.stop_event.wait(interval)
                except Exception as e:
                    self.logger.error(f"Battery update error: {e}")
                    self.stop_event.wait(interval)
        
        def time_worker():
            """Background worker for time updates."""
            while not self.stop_event.is_set():
                try:
                    current_time = datetime.now().strftime(
                        self.config.get("system", {}).get("time_format", "%Y-%m-%d %H:%M:%S")
                    )
                    self.update_system_status(current_time=current_time)
                    self.stop_event.wait(5)  # Update every 5 seconds
                except Exception as e:
                    self.logger.error(f"Time update error: {e}")
                    self.stop_event.wait(5)
        
        # Start background threads
        battery_thread = Thread(target=battery_worker, daemon=True)
        time_thread = Thread(target=time_worker, daemon=True)
        
        battery_thread.start()
        time_thread.start()
    
    def run(self):
        """Start the dashboard."""
        self.running = True
        self.add_log_entry("Dashboard started", level="info", category="success")
        
        # Start background tasks
        self.start_background_tasks()
        
        try:
            with Live(self._render_dashboard(), console=self.console, refresh_per_second=4) as live:
                while self.running:
                    if self.update_event.is_set():
                        live.update(self._render_dashboard())
                        self.update_event.clear()
                    
                    # Small sleep to prevent busy waiting
                    import time
                    time.sleep(0.1)
                    
        except KeyboardInterrupt:
            self.add_log_entry("Dashboard interrupted", level="warning", category="warning")
        except Exception as e:
            self.logger.error(f"Dashboard error: {e}")
            self.add_log_entry(f"Dashboard error: {e}", level="error", category="error")
        finally:
            self.stop()
    
    def stop(self):
        """Stop the dashboard."""
        self.running = False
        self.stop_event.set()
        self.add_log_entry("Dashboard stopped", level="info", category="info")


def create_dashboard(config_path: str = "config.json") -> Dashboard:
    """Create a dashboard instance with configuration."""
    try:
        with open(config_path, 'r') as f:
            config = json.load(f)
    except FileNotFoundError:
        config = {
            "dashboard": {"max_log_entries": 50},
            "system": {"time_format": "%Y-%m-%d %H:%M:%S", "battery_check_interval": 30},
            "voice": {"timeout": 10, "max_retries": 3, "prompt": "What can I help you with?"}
        }
    
    return Dashboard(config)


if __name__ == "__main__":
    # Test the dashboard
    config = {
        "dashboard": {"max_log_entries": 50},
        "system": {"time_format": "%Y-%m-%d %H:%M:%S", "battery_check_interval": 30}
    }
    
    dashboard = Dashboard(config)
    
    # Add some test entries
    dashboard.add_log_entry("System initialized", category="success")
    dashboard.add_log_entry("Ready for voice commands", category="info")
    dashboard.set_listening(True)
    
    dashboard.run()
