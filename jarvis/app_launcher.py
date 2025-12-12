#!/usr/bin/env python3
"""
App Launcher - Android app launching and management

Provides helpers for launching apps by package name and component,
managing popular apps (WhatsApp, Messenger, YouTube, Chrome, Settings),
and bringing specific apps (like Termux) back to foreground.
"""

import subprocess
import logging
import time
from typing import Tuple, Optional, Dict, Any

from jarvis.adb_controller import ADBController

logger = logging.getLogger(__name__)


class AppLaunchError(Exception):
    """Raised when app launch fails"""
    pass


class AppLauncher:
    """
    Manages launching and focusing Android apps via ADB.
    Supports launching by package, component, or predefined app shortcuts.
    """

    # Common app packages
    APP_PACKAGES = {
        'whatsapp': 'com.whatsapp',
        'messenger': 'com.facebook.orca',
        'facebook': 'com.facebook.katana',
        'instagram': 'com.instagram.android',
        'youtube': 'com.google.android.youtube',
        'chrome': 'com.android.chrome',
        'firefox': 'org.mozilla.firefox',
        'settings': 'com.android.settings',
        'terminal': 'com.termux',
        'termux': 'com.termux',
        'phone': 'com.android.dialer',
        'sms': 'com.android.mms',
        'contacts': 'com.android.contacts',
        'gallery': 'com.android.gallery',
        'camera': 'com.android.camera',
        'maps': 'com.google.android.apps.maps',
        'gmail': 'com.google.android.gm',
    }

    # Default launch activities per app
    APP_ACTIVITIES = {
        'whatsapp': 'com.whatsapp.HomeActivity',
        'messenger': 'com.facebook.orca.auth.StartScreenActivity',
        'facebook': 'com.facebook.katana.MainActivity',
        'instagram': 'com.instagram.android.activity.MainTabActivity',
        'youtube': 'com.google.android.youtube.MainActivity',
        'chrome': 'com.android.chrome.MainActivity',
        'firefox': 'org.mozilla.firefox.BrowserApp',
        'settings': 'com.android.settings.Settings',
        'terminal': 'com.termux.app.TermuxActivity',
        'termux': 'com.termux.app.TermuxActivity',
        'phone': 'com.android.dialer.DialtactsActivity',
        'sms': 'com.android.mms.ui.ConversationList',
        'contacts': 'com.android.contacts.activities.PeopleActivity',
        'gallery': 'com.android.gallery.activity.Gallery',
        'camera': 'com.android.camera.Camera',
        'maps': 'com.google.android.maps.MapsActivity',
        'gmail': 'com.google.android.gm.ConversationListActivity',
    }

    def __init__(self, adb_controller: ADBController, config: Optional[Dict[str, Any]] = None):
        """
        Initialize app launcher with ADB controller.

        Args:
            adb_controller: Initialized ADBController instance
            config: Optional configuration dictionary

        Raises:
            ValueError: If adb_controller is not provided
        """
        if not adb_controller:
            raise ValueError("ADBController instance is required")

        self.adb = adb_controller
        self.config = config or {}

        # Cache for recently launched apps
        self._last_launched = None
        self._launch_history = []

        logger.info("AppLauncher initialized")

    def launch_app(self, app_name: str, package: Optional[str] = None,
                  activity: Optional[str] = None) -> Tuple[bool, str]:
        """
        Launch an app by name, package, or component.

        Args:
            app_name: Name of the app (e.g., 'whatsapp', 'chrome')
            package: Optional explicit package name (overrides lookup)
            activity: Optional explicit activity name (overrides lookup)

        Returns:
            Tuple of (success: bool, message: str)

        Examples:
            >>> launcher.launch_app('whatsapp')
            (True, "Launched WhatsApp")
            >>> launcher.launch_app('custom_app', package='com.custom.app', activity='com.custom.app.MainActivity')
            (True, "Launched custom_app")
        """
        try:
            # Determine package and activity
            target_package = package or self.APP_PACKAGES.get(app_name.lower())
            target_activity = activity or self.APP_ACTIVITIES.get(app_name.lower())

            if not target_package:
                msg = f"Unknown app: {app_name}. No package configured."
                logger.error(msg)
                return False, msg

            logger.info(f"Launching {app_name} (package: {target_package})")

            # If we have an activity, use the component syntax
            if target_activity:
                cmd = f"am start -n {target_package}/{target_activity}"
            else:
                # Otherwise just start the package
                cmd = f"am start {target_package}"

            success, output, error = self.adb.run_shell(cmd, retry=True)

            if success:
                self._last_launched = app_name
                self._launch_history.append(app_name)
                msg = f"Launched {app_name}"
                logger.info(msg)
                return True, msg
            else:
                msg = f"Failed to launch {app_name}: {error or output}"
                logger.error(msg)
                return False, msg

        except Exception as e:
            msg = f"Error launching {app_name}: {str(e)}"
            logger.error(msg)
            return False, msg

    def launch_whatsapp(self) -> Tuple[bool, str]:
        """
        Launch WhatsApp application.

        Returns:
            Tuple of (success: bool, message: str)
        """
        return self.launch_app('whatsapp')

    def launch_messenger(self) -> Tuple[bool, str]:
        """
        Launch Facebook Messenger application.

        Returns:
            Tuple of (success: bool, message: str)
        """
        return self.launch_app('messenger')

    def launch_youtube(self) -> Tuple[bool, str]:
        """
        Launch YouTube application.

        Returns:
            Tuple of (success: bool, message: str)
        """
        return self.launch_app('youtube')

    def launch_chrome(self) -> Tuple[bool, str]:
        """
        Launch Google Chrome browser.

        Returns:
            Tuple of (success: bool, message: str)
        """
        return self.launch_app('chrome')

    def launch_settings(self) -> Tuple[bool, str]:
        """
        Launch Android Settings.

        Returns:
            Tuple of (success: bool, message: str)
        """
        return self.launch_app('settings')

    def launch_instagram(self) -> Tuple[bool, str]:
        """
        Launch Instagram application.

        Returns:
            Tuple of (success: bool, message: str)
        """
        return self.launch_app('instagram')

    def launch_facebook(self) -> Tuple[bool, str]:
        """
        Launch Facebook application.

        Returns:
            Tuple of (success: bool, message: str)
        """
        return self.launch_app('facebook')

    def launch_gmail(self) -> Tuple[bool, str]:
        """
        Launch Gmail application.

        Returns:
            Tuple of (success: bool, message: str)
        """
        return self.launch_app('gmail')

    def launch_contacts(self) -> Tuple[bool, str]:
        """
        Launch Contacts application.

        Returns:
            Tuple of (success: bool, message: str)
        """
        return self.launch_app('contacts')

    def launch_maps(self) -> Tuple[bool, str]:
        """
        Launch Google Maps application.

        Returns:
            Tuple of (success: bool, message: str)
        """
        return self.launch_app('maps')

    def bring_termux_to_foreground(self) -> Tuple[bool, str]:
        """
        Bring Termux application to the foreground.

        This is useful when Termux is running in the background and you
        want to return to it after interacting with other apps.

        Returns:
            Tuple of (success: bool, message: str)
        """
        try:
            logger.info("Attempting to bring Termux to foreground")

            # Method 1: Use monkey to focus Termux
            cmd = "monkey -p com.termux 1"
            success, output, error = self.adb.run_shell(cmd, retry=True)

            if success:
                msg = "Brought Termux to foreground"
                logger.info(msg)
                return True, msg

            # Method 2: Fallback to am start
            logger.warning("Monkey focus failed, attempting am start fallback")
            success2, output2, error2 = self.launch_app('termux')

            return success2, output2 if success2 else f"Failed to bring Termux to foreground: {error2 or error}"

        except Exception as e:
            msg = f"Error bringing Termux to foreground: {str(e)}"
            logger.error(msg)
            return False, msg

    def focus_app(self, app_name: str, package: Optional[str] = None) -> Tuple[bool, str]:
        """
        Bring an app to the foreground using monkey.

        Args:
            app_name: Name of the app to focus
            package: Optional explicit package name (overrides lookup)

        Returns:
            Tuple of (success: bool, message: str)
        """
        try:
            target_package = package or self.APP_PACKAGES.get(app_name.lower())

            if not target_package:
                msg = f"Unknown app: {app_name}"
                logger.error(msg)
                return False, msg

            logger.info(f"Focusing {app_name} (package: {target_package})")

            cmd = f"monkey -p {target_package} 1"
            success, output, error = self.adb.run_shell(cmd, retry=True)

            if success:
                msg = f"Focused {app_name}"
                logger.info(msg)
                return True, msg
            else:
                msg = f"Failed to focus {app_name}: {error or output}"
                logger.error(msg)
                return False, msg

        except Exception as e:
            msg = f"Error focusing {app_name}: {str(e)}"
            logger.error(msg)
            return False, msg

    def kill_app(self, app_name: str, package: Optional[str] = None) -> Tuple[bool, str]:
        """
        Kill an app process.

        Args:
            app_name: Name of the app to kill
            package: Optional explicit package name (overrides lookup)

        Returns:
            Tuple of (success: bool, message: str)
        """
        try:
            target_package = package or self.APP_PACKAGES.get(app_name.lower())

            if not target_package:
                msg = f"Unknown app: {app_name}"
                logger.error(msg)
                return False, msg

            logger.info(f"Killing {app_name} (package: {target_package})")

            cmd = f"am force-stop {target_package}"
            success, output, error = self.adb.run_shell(cmd, retry=True)

            if success:
                msg = f"Killed {app_name}"
                logger.info(msg)
                return True, msg
            else:
                msg = f"Failed to kill {app_name}: {error or output}"
                logger.error(msg)
                return False, msg

        except Exception as e:
            msg = f"Error killing {app_name}: {str(e)}"
            logger.error(msg)
            return False, msg

    def get_last_launched(self) -> Optional[str]:
        """
        Get the name of the last launched app.

        Returns:
            App name or None if no app has been launched yet
        """
        return self._last_launched

    def get_launch_history(self) -> list:
        """
        Get list of apps that have been launched.

        Returns:
            List of app names in launch order
        """
        return self._launch_history.copy()

    def clear_launch_history(self) -> None:
        """Clear the launch history"""
        self._launch_history.clear()
        self._last_launched = None
        logger.info("Launch history cleared")

    def is_app_running(self, app_name: str, package: Optional[str] = None) -> bool:
        """
        Check if an app is currently running.

        Args:
            app_name: Name of the app
            package: Optional explicit package name (overrides lookup)

        Returns:
            True if app is running, False otherwise
        """
        try:
            target_package = package or self.APP_PACKAGES.get(app_name.lower())

            if not target_package:
                return False

            cmd = f"pidof {target_package}"
            success, output, _ = self.adb.run_shell(cmd, retry=False)

            return success and output.strip() != ""

        except Exception as e:
            logger.error(f"Error checking if {app_name} is running: {e}")
            return False

    def register_app(self, name: str, package: str, activity: Optional[str] = None) -> None:
        """
        Register a custom app for launching.

        Args:
            name: Friendly name for the app
            package: Package name
            activity: Optional activity name (will use monkey focus if not provided)
        """
        self.APP_PACKAGES[name.lower()] = package
        if activity:
            self.APP_ACTIVITIES[name.lower()] = activity
        logger.info(f"Registered app: {name} ({package})")
