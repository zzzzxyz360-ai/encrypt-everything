#!/usr/bin/env python3
"""
Example usage of JARVIS ADB Controller and App Launcher modules

This script demonstrates how to use the ADBController and AppLauncher
modules to interact with Android devices via ADB wireless debugging.
"""

import logging
from jarvis import ADBController, AppLauncher

# Configure logging
logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(levelname)s - %(message)s')
logger = logging.getLogger(__name__)


def example_adb_controller():
    """Demonstrate ADB Controller usage"""
    print("\n" + "="*70)
    print("ADB CONTROLLER EXAMPLES")
    print("="*70)

    # Initialize with IP and port
    adb = ADBController(ip='192.168.1.100', port=5555)

    print(f"\n1. Device Address: {adb.device_address}")
    print(f"   Connected: {adb.is_connected()}")

    # Example of coordinate scaling
    print(f"\n2. Screen Size: {adb.screen_width}x{adb.screen_height}")
    print("   Logical coordinates are normalized to [0, 1000]")

    # Example: Tap at center (logical coordinates)
    print("\n3. Tap Example:")
    print("   input_tap(500, 500, logical=True)")
    print("   -> Converted to physical coordinates (540, 1170)")

    # Example: Swipe gesture
    print("\n4. Swipe Example:")
    print("   input_swipe(200, 500, 800, 500, duration=500, logical=True)")
    print("   -> Swipe from left to right across the middle of screen")

    # Example: Key events
    print("\n5. Key Event Example:")
    print("   input_keyevent(24)  # Volume Up")
    print("   input_keyevent(25)  # Volume Down")
    print("   input_keyevent(26)  # Power")

    # Example: Open URL
    print("\n6. URL Opening Example:")
    print("   open_url('https://www.google.com')")

    # Example: Device info
    print("\n7. Device Information:")
    print("   get_device_info() returns model, android_version, serial, etc.")


def example_app_launcher():
    """Demonstrate App Launcher usage"""
    print("\n" + "="*70)
    print("APP LAUNCHER EXAMPLES")
    print("="*70)

    # Initialize ADB controller
    adb = ADBController(ip='192.168.1.100', port=5555)

    # Initialize app launcher
    launcher = AppLauncher(adb)

    print("\n1. Available Apps (built-in):")
    sample_apps = ['whatsapp', 'messenger', 'youtube', 'chrome', 'settings', 'termux']
    for app in sample_apps:
        print(f"   - {app}: {launcher.APP_PACKAGES.get(app)}")

    print("\n2. Launch Examples:")
    print("   launcher.launch_whatsapp()      # Launch WhatsApp")
    print("   launcher.launch_messenger()     # Launch Messenger")
    print("   launcher.launch_youtube()       # Launch YouTube")
    print("   launcher.launch_chrome()        # Launch Chrome")
    print("   launcher.launch_settings()      # Launch Settings")

    print("\n3. Focus/Bring to Foreground:")
    print("   launcher.focus_app('whatsapp')              # Focus app")
    print("   launcher.bring_termux_to_foreground()       # Return to Termux")

    print("\n4. Kill App:")
    print("   launcher.kill_app('messenger')              # Force stop app")

    print("\n5. Custom App Registration:")
    print("   launcher.register_app('myapp', 'com.my.app', 'com.my.app.MainActivity')")
    print("   launcher.launch_app('myapp')")

    print("\n6. Launch History:")
    print("   launcher.get_launch_history()               # Get list of launched apps")
    print("   launcher.get_last_launched()                # Get most recent app")
    print("   launcher.clear_launch_history()             # Clear history")

    print("\n7. Check if App is Running:")
    print("   launcher.is_app_running('whatsapp')         # Returns True/False")


def example_integration():
    """Demonstrate integrated workflow"""
    print("\n" + "="*70)
    print("INTEGRATED WORKFLOW EXAMPLE")
    print("="*70)

    # Create ADB controller with config
    config = {
        'adb_ip': '192.168.1.100',
        'adb_port': 5555,
        'screen_width': 1080,
        'screen_height': 2340,
        'adb_timeout': 10,
        'adb_max_retries': 3
    }

    adb = ADBController(config=config)
    launcher = AppLauncher(adb, config=config)

    print("\n1. Workflow Steps:")
    print("   a) Launch WhatsApp")
    print("   b) Tap on search bar (500, 200) in logical coords")
    print("   c) Input text 'Hello World'")
    print("   d) Return to Termux")
    print("   e) Show launch history")

    print("\n2. Command Sequence (pseudo-code):")
    print("""
    # Connect to device
    adb.connect()
    
    # Launch WhatsApp
    success, msg = launcher.launch_whatsapp()
    
    # Interact with screen
    adb.input_tap(500, 200, logical=True)  # Tap search
    adb.input_text('Hello World')           # Type message
    
    # Return to Termux
    launcher.bring_termux_to_foreground()
    
    # View history
    history = launcher.get_launch_history()
    """)


if __name__ == '__main__':
    print("\nJARVIS ADB CONTROLLER AND APP LAUNCHER - USAGE EXAMPLES")

    example_adb_controller()
    example_app_launcher()
    example_integration()

    print("\n" + "="*70)
    print("For actual device interaction, ensure:")
    print("  1. ADB is installed on the device")
    print("  2. Device is connected via WiFi on the same network")
    print("  3. 'adb connect <ip>:<port>' succeeds")
    print("  4. ADBController and AppLauncher are properly initialized")
    print("="*70 + "\n")
