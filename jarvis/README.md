# JARVIS ADB Control Suite

The `jarvis` package provides a comprehensive suite for managing wireless ADB (Android Debug Bridge) sessions and launching apps on Android devices. It consists of two main modules:

1. **ADBController** - Wireless ADB session management
2. **AppLauncher** - App launching and management

## Installation

The modules are part of the jarvis package. Ensure you have the required dependencies:

```bash
pip install -r requirements.txt
```

## ADB Controller

The `ADBController` class manages wireless ADB connections and provides helpers for interacting with Android devices.

### Initialization

```python
from jarvis import ADBController

# Method 1: Direct IP and port
adb = ADBController(ip='192.168.1.100', port=5555)

# Method 2: Using configuration dictionary
config = {
    'adb_ip': '192.168.1.100',
    'adb_port': 5555,
    'screen_width': 1080,
    'screen_height': 2340,
    'adb_timeout': 10,
    'adb_max_retries': 3
}
adb = ADBController(config=config)
```

### Connection Management

```python
# Connect to device
try:
    adb.connect()
except ADBConnectionError as e:
    print(f"Connection failed: {e}")

# Check connection status
if adb.is_connected():
    print("Device is connected")

# Disconnect
adb.disconnect()
```

### Shell Commands

Execute arbitrary shell commands on the device:

```python
success, output, error = adb.run_shell("ls /sdcard")

if success:
    print(f"Output: {output}")
else:
    print(f"Error: {error}")
```

### Input Operations

#### Text Input
```python
# Input text into focused field
adb.input_text("Hello World")

# Special characters are automatically escaped
adb.input_text("Email: test@example.com")
```

#### Tap/Click
```python
# Tap at physical coordinates (pixels)
adb.input_tap(540, 1170)

# Tap using logical coordinates (0-1000 range)
# Useful for screen-size independent interactions
adb.input_tap(500, 500, logical=True)
```

#### Swipe/Drag
```python
# Swipe from point to point (physical coordinates)
adb.input_swipe(200, 500, 800, 500, duration=500)

# Swipe using logical coordinates
adb.input_swipe(200, 500, 800, 500, duration=500, logical=True)
```

#### Key Events
```python
# Send key events
adb.input_keyevent(3)   # Home
adb.input_keyevent(4)   # Back
adb.input_keyevent(24)  # Volume Up
adb.input_keyevent(25)  # Volume Down
adb.input_keyevent(26)  # Power
```

### URL Opening

```python
# Open a URL in the default browser
adb.open_url('https://www.google.com')
```

### Screen Management

```python
# Get current screen size
width = adb.screen_width
height = adb.screen_height

# Update screen size (useful for different devices/orientations)
adb.set_screen_size(2160, 3840)

# Get device information
info = adb.get_device_info()
# Returns: {'model': '...', 'android_version': '...', 'serial': '...'}
```

### Logical Coordinates

The ADBController supports "logical" coordinates for screen-size independent interactions. Logical coordinates are normalized to a 0-1000 range on both axes:

- (0, 0) = top-left corner
- (1000, 1000) = bottom-right corner
- (500, 500) = center of screen

These are automatically scaled to physical coordinates based on the device's screen size:

```python
# Set screen dimensions
adb.set_screen_size(1080, 2340)

# Tap at center using logical coordinates
adb.input_tap(500, 500, logical=True)
# Internally converts to (540, 1170) physical coordinates
```

### Error Handling

```python
from jarvis.adb_controller import ADBConnectionError, ADBCommandError

try:
    adb.connect()
except ADBConnectionError as e:
    print(f"Failed to connect: {e}")

try:
    success, output, error = adb.run_shell("command")
except ADBCommandError as e:
    print(f"Command failed: {e}")
```

## App Launcher

The `AppLauncher` class provides convenient methods for launching and managing Android applications.

### Initialization

```python
from jarvis import ADBController, AppLauncher

adb = ADBController(ip='192.168.1.100', port=5555)
launcher = AppLauncher(adb)
```

### Launching Apps

#### Built-in Apps

```python
# Direct methods for popular apps
launcher.launch_whatsapp()
launcher.launch_messenger()
launcher.launch_instagram()
launcher.launch_facebook()
launcher.launch_youtube()
launcher.launch_chrome()
launcher.launch_gmail()
launcher.launch_settings()
launcher.launch_contacts()
launcher.launch_maps()

# Generic launch method
launcher.launch_app('whatsapp')
launcher.launch_app('chrome')
```

#### Custom Apps

```python
# Register a custom app
launcher.register_app('myapp', 'com.example.myapp', 'com.example.myapp.MainActivity')

# Launch the registered app
launcher.launch_app('myapp')

# Launch by package name directly
launcher.launch_app('custom_app', package='com.custom.app', activity='com.custom.app.MainActivity')
```

### App Management

```python
# Bring an app to foreground (focus)
launcher.focus_app('whatsapp')

# Special helper for Termux (after interacting with other apps)
launcher.bring_termux_to_foreground()

# Kill an app (force stop)
launcher.kill_app('messenger')

# Check if app is running
if launcher.is_app_running('whatsapp'):
    print("WhatsApp is running")
```

### Launch History

```python
# Get all launched apps
history = launcher.get_launch_history()
print(f"Launched apps: {history}")

# Get the last launched app
last = launcher.get_last_launched()
print(f"Last app: {last}")

# Clear history
launcher.clear_launch_history()
```

### Error Handling

```python
from jarvis.app_launcher import AppLaunchError

try:
    success, message = launcher.launch_app('whatsapp')
    if not success:
        print(f"Launch failed: {message}")
except AppLaunchError as e:
    print(f"Error: {e}")
```

## Integration Example

Here's a complete example showing integrated usage:

```python
from jarvis import ADBController, AppLauncher
from jarvis.adb_controller import ADBConnectionError

# Initialize with configuration
config = {
    'adb_ip': '192.168.1.100',
    'adb_port': 5555,
    'screen_width': 1080,
    'screen_height': 2340,
}

adb = ADBController(config=config)
launcher = AppLauncher(adb)

try:
    # Connect to device
    adb.connect()
    
    # Launch an app
    launcher.launch_whatsapp()
    
    # Interact with the app
    adb.input_tap(500, 200, logical=True)  # Tap search bar
    adb.input_text("Hello World")
    
    # Return to Termux
    launcher.bring_termux_to_foreground()
    
    print("Interaction complete!")

except ADBConnectionError as e:
    print(f"Failed to connect: {e}")
except Exception as e:
    print(f"Error: {e}")
finally:
    adb.disconnect()
```

## Configuration

Both modules respect a configuration dictionary with the following keys:

- `adb_ip` (str): Device IP address
- `adb_port` (int): Device port (default: 5555)
- `screen_width` (int): Device screen width (default: 1080)
- `screen_height` (int): Device screen height (default: 2340)
- `adb_timeout` (int): Command timeout in seconds (default: 10)
- `adb_max_retries` (int): Number of retries for failed commands (default: 3)

## Logging

Both modules use Python's `logging` module. Configure logging to see detailed operation information:

```python
import logging

logging.basicConfig(level=logging.DEBUG)
```

Log levels:
- DEBUG: Detailed command execution information
- INFO: Connection status, app launches
- WARNING: Connection/command failures, retries
- ERROR: Critical failures

## Requirements

- Python 3.6+
- ADB installed on the host system
- Device with ADB debugging enabled and connected via network
- Flask (for the main app integration)

## Device Setup

Before using the ADB controller:

1. Enable ADB debugging on the Android device
2. Connect device to the same network as the host
3. Establish initial connection: `adb connect <ip>:<port>`
4. Accept any on-device prompts to allow debugging

## See Also

- `example_usage.py` - Usage examples and demonstrations
- `../app.py` - Main application using these modules
- `../test_jarvis.py` - Unit tests for the modules
