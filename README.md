# Termux JARVIS (scaffold)

Initial scaffold for a Termux-based assistant that automates Android apps via **wireless ADB**.

## Termux setup

1. Install dependencies:

```bash
pkg update
pkg install -y python android-tools git
```

2. Install Python requirements:

```bash
python -m pip install --upgrade pip
pip install -r requirements.txt
```

3. Create your local config:

```bash
cp config/config.example.json config/config.json
```

Edit `config/config.json` to match your device IP/port and package names.

## Capturing tap coordinates

`setup_coordinates.py` listens to touch events via `adb shell getevent` and prints tap coordinates as `X Y` (pixels).

```bash
python setup_coordinates.py
```

- Make sure wireless ADB is enabled on the target device.
- Update `config/config.json` with the printed coordinates under `coordinate_profiles`.

### Notes

- On Android 11+ you may need **Wireless debugging** enabled and paired.
- If `adb connect` fails, verify the IP address and port in the config.
