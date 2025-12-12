#!/usr/bin/env python3
"""
ADB Controller - Wireless debugging session manager

Manages ADB wireless connections via IP:port, maintains connection state,
implements retry logic, and provides helpers for shell commands, input events,
and URL opening. Supports screen-size awareness for logical coordinate mapping.
"""

import subprocess
import time
import logging
import json
from pathlib import Path
from typing import Tuple, Optional, Dict, Any

logger = logging.getLogger(__name__)


class ADBConnectionError(Exception):
    """Raised when ADB connection fails or is unavailable"""
    pass


class ADBCommandError(Exception):
    """Raised when an ADB command fails"""
    pass


class ADBController:
    """
    Manages wireless ADB debugging sessions and provides helpers for
    interacting with Android devices via shell commands and input events.
    """

    def __init__(self, config: Optional[Dict[str, Any]] = None, ip: Optional[str] = None, port: int = 5555):
        """
        Initialize ADB controller with optional config or direct IP:port.

        Args:
            config: Optional configuration dictionary with 'adb_ip' and 'adb_port' keys
            ip: Device IP address (overrides config if provided)
            port: Device port number (default: 5555)

        Raises:
            ValueError: If neither config nor ip is provided
        """
        self.config = config or {}
        self.ip = ip or self.config.get('adb_ip')
        self.port = port or self.config.get('adb_port', 5555)

        # Validate that IP address is provided
        if not self.ip:
            raise ValueError("Device IP address required (provide 'ip' parameter or 'adb_ip' in config)")

        self.device_address = f"{self.ip}:{self.port}"

        # Screen size configuration for coordinate mapping
        self.screen_width = self.config.get('screen_width', 1080)
        self.screen_height = self.config.get('screen_height', 2340)

        # Connection state
        self._is_connected = False
        self._last_connect_attempt = None

        # Timeout and retry settings
        self.command_timeout = self.config.get('adb_timeout', 10)
        self.max_retries = self.config.get('adb_max_retries', 3)

        logger.info(f"ADBController initialized with device {self.device_address}")

    def connect(self, retry: bool = True) -> bool:
        """
        Establish ADB wireless connection to device.

        Args:
            retry: Whether to retry on failure (default: True)

        Returns:
            True if connected successfully, False otherwise

        Raises:
            ADBConnectionError: If connection fails after retries
        """
        if not self.device_address:
            raise ValueError("Device address not configured (adb_ip required)")

        logger.info(f"Attempting to connect to ADB device: {self.device_address}")

        for attempt in range(self.max_retries if retry else 1):
            try:
                cmd = f"adb connect {self.device_address}"
                result = subprocess.run(
                    cmd,
                    shell=True,
                    capture_output=True,
                    text=True,
                    timeout=self.command_timeout
                )

                if result.returncode == 0 and "connected" in result.stdout.lower():
                    self._is_connected = True
                    self._last_connect_attempt = time.time()
                    logger.info(f"Successfully connected to {self.device_address}")
                    return True
                else:
                    logger.warning(f"Connection attempt {attempt + 1} failed: {result.stderr or result.stdout}")

            except subprocess.TimeoutExpired:
                logger.error(f"Connection attempt {attempt + 1} timed out")
            except Exception as e:
                logger.error(f"Connection error on attempt {attempt + 1}: {e}")

            if attempt < self.max_retries - 1:
                time.sleep(1)

        self._is_connected = False
        msg = f"Failed to connect to {self.device_address} after {self.max_retries} attempts"
        logger.error(msg)
        if retry:
            raise ADBConnectionError(msg)
        return False

    def disconnect(self) -> bool:
        """
        Disconnect from ADB device.

        Returns:
            True if disconnected successfully
        """
        if not self.device_address:
            return False

        try:
            cmd = f"adb disconnect {self.device_address}"
            result = subprocess.run(
                cmd,
                shell=True,
                capture_output=True,
                text=True,
                timeout=self.command_timeout
            )
            self._is_connected = False
            logger.info(f"Disconnected from {self.device_address}")
            return True
        except Exception as e:
            logger.error(f"Error disconnecting: {e}")
            return False

    def is_connected(self) -> bool:
        """
        Check if device is currently connected.

        Returns:
            True if connected, False otherwise
        """
        return self._is_connected

    def run_shell(self, command: str, retry: bool = True) -> Tuple[bool, Optional[str], Optional[str]]:
        """
        Execute a shell command on the connected device.

        Args:
            command: Shell command to execute
            retry: Whether to retry on failure (default: True)

        Returns:
            Tuple of (success: bool, output: str, error: str)
        """
        if not self._is_connected:
            logger.warning("Not connected to device, attempting connection...")
            try:
                self.connect()
            except ADBConnectionError as e:
                logger.error(f"Cannot run shell command, device not connected: {e}")
                return False, None, str(e)

        max_attempts = self.max_retries if retry else 1
        for attempt in range(max_attempts):
            try:
                full_cmd = f"adb -s {self.device_address} shell {command}"
                logger.debug(f"Executing shell command (attempt {attempt + 1}/{max_attempts}): {full_cmd}")

                result = subprocess.run(
                    full_cmd,
                    shell=True,
                    capture_output=True,
                    text=True,
                    timeout=self.command_timeout
                )

                if result.returncode == 0:
                    logger.debug(f"Shell command succeeded: {command}")
                    return True, result.stdout.strip(), None
                else:
                    logger.warning(f"Shell command failed: {result.stderr}")
                    if attempt < max_attempts - 1:
                        time.sleep(0.5)
                        continue
                    return False, result.stdout.strip(), result.stderr

            except subprocess.TimeoutExpired:
                logger.error(f"Shell command timed out: {command}")
                if attempt < max_attempts - 1:
                    time.sleep(0.5)
                    continue
                return False, None, f"Command timed out after {self.command_timeout}s"
            except Exception as e:
                logger.error(f"Error executing shell command: {e}")
                if attempt < max_attempts - 1:
                    time.sleep(0.5)
                    continue
                return False, None, str(e)

        return False, None, "All retry attempts failed"

    def input_text(self, text: str) -> Tuple[bool, Optional[str], Optional[str]]:
        """
        Input text into the focused field on the device.

        Args:
            text: Text to input

        Returns:
            Tuple of (success: bool, output: str, error: str)
        """
        # Escape special characters for shell
        escaped_text = text.replace("'", "\\'").replace('"', '\\"')
        cmd = f"input text '{escaped_text}'"
        logger.info(f"Inputting text: {text[:50]}...")
        return self.run_shell(cmd, retry=False)

    def input_keyevent(self, keycode: int) -> Tuple[bool, Optional[str], Optional[str]]:
        """
        Send a key event to the device.

        Args:
            keycode: Android key event code

        Returns:
            Tuple of (success: bool, output: str, error: str)

        Examples:
            keycode 24: Volume Up
            keycode 25: Volume Down
            keycode 26: Power
            keycode 3: Home
            keycode 4: Back
        """
        cmd = f"input keyevent {keycode}"
        logger.info(f"Sending key event: {keycode}")
        return self.run_shell(cmd, retry=False)

    def input_tap(self, x: int, y: int, logical: bool = False) -> Tuple[bool, Optional[str], Optional[str]]:
        """
        Tap at the specified coordinates on the device screen.

        Args:
            x: X coordinate (pixels, or logical if logical=True)
            y: Y coordinate (pixels, or logical if logical=True)
            logical: If True, coordinates are logical (normalized 0-1000) and will be scaled

        Returns:
            Tuple of (success: bool, output: str, error: str)

        Raises:
            ValueError: If logical coordinates are out of range [0, 1000]
        """
        if logical:
            # Convert logical coordinates [0-1000] to physical coordinates
            if not (0 <= x <= 1000 and 0 <= y <= 1000):
                raise ValueError(f"Logical coordinates must be in range [0, 1000], got ({x}, {y})")
            physical_x = int((x / 1000) * self.screen_width)
            physical_y = int((y / 1000) * self.screen_height)
        else:
            physical_x, physical_y = x, y

        cmd = f"input tap {physical_x} {physical_y}"
        logger.info(f"Tapping at ({physical_x}, {physical_y})")
        return self.run_shell(cmd, retry=False)

    def input_swipe(self, x1: int, y1: int, x2: int, y2: int, duration: int = 500,
                   logical: bool = False) -> Tuple[bool, Optional[str], Optional[str]]:
        """
        Perform a swipe gesture on the device screen.

        Args:
            x1: Starting X coordinate
            y1: Starting Y coordinate
            x2: Ending X coordinate
            y2: Ending Y coordinate
            duration: Swipe duration in milliseconds (default: 500)
            logical: If True, coordinates are logical (normalized 0-1000)

        Returns:
            Tuple of (success: bool, output: str, error: str)

        Raises:
            ValueError: If logical coordinates are out of range [0, 1000]
        """
        if logical:
            if not all(0 <= c <= 1000 for c in [x1, y1, x2, y2]):
                raise ValueError(f"Logical coordinates must be in range [0, 1000]")
            physical_x1 = int((x1 / 1000) * self.screen_width)
            physical_y1 = int((y1 / 1000) * self.screen_height)
            physical_x2 = int((x2 / 1000) * self.screen_width)
            physical_y2 = int((y2 / 1000) * self.screen_height)
        else:
            physical_x1, physical_y1, physical_x2, physical_y2 = x1, y1, x2, y2

        cmd = f"input swipe {physical_x1} {physical_y1} {physical_x2} {physical_y2} {duration}"
        logger.info(f"Swiping from ({physical_x1}, {physical_y1}) to ({physical_x2}, {physical_y2})")
        return self.run_shell(cmd, retry=False)

    def open_url(self, url: str) -> Tuple[bool, Optional[str], Optional[str]]:
        """
        Open a URL on the device using the default browser.

        Args:
            url: URL to open

        Returns:
            Tuple of (success: bool, output: str, error: str)
        """
        cmd = f"am start -a android.intent.action.VIEW -d '{url}'"
        logger.info(f"Opening URL: {url}")
        return self.run_shell(cmd, retry=True)

    def set_screen_size(self, width: int, height: int) -> None:
        """
        Update screen size for coordinate mapping.

        Args:
            width: Screen width in pixels
            height: Screen height in pixels
        """
        self.screen_width = width
        self.screen_height = height
        logger.info(f"Screen size updated to {width}x{height}")

    def get_device_info(self) -> Dict[str, str]:
        """
        Get device information (model, Android version, etc.).

        Returns:
            Dictionary with device properties or empty dict if error
        """
        info = {}
        properties = {
            'ro.product.model': 'model',
            'ro.build.version.release': 'android_version',
            'ro.build.version.base_os': 'base_os',
            'ro.serialno': 'serial',
        }

        for prop, key in properties.items():
            success, output, _ = self.run_shell(f"getprop {prop}", retry=False)
            if success:
                info[key] = output.strip()

        return info
