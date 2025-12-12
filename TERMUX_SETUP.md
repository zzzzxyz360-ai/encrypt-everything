# JARVIS V55 - Termux Setup Guide

Complete guide for setting up and running JARVIS V55 on Termux.

## 📱 Prerequisites

### 1. Install Termux
- Download from **F-Droid** (recommended) or Google Play Store
- URL: https://f-droid.org/packages/com.termux/

### 2. Install Termux:API
- Required for battery status and system commands
- Download from F-Droid or Google Play Store
- URL: https://f-droid.org/packages/com.termux.api/

### 3. Required Apps (for integrations)
- WhatsApp (for WhatsApp commands)
- Messenger (for Messenger commands)
- Instagram (for Instagram commands)

## 🚀 Installation Steps

### Step 1: Update Termux Packages
```bash
pkg update && pkg upgrade
```
Press `Y` when prompted.

### Step 2: Install Required Packages
```bash
pkg install python git termux-api
```

### Step 3: Clone or Download Repository
If using git:
```bash
cd ~
git clone <repository-url>
cd <repository-name>
```

Or if you have the files already:
```bash
cd ~/jarvis-v55
```

### Step 4: Install Python Dependencies
```bash
pip install flask
```

Or using requirements.txt:
```bash
pip install -r requirements.txt
```

### Step 5: Configure Contacts
Edit the contacts.json file:
```bash
nano contacts.json
```

Add your contacts in this format:
```json
{
  "YourFriend": {
    "phone": "+8801712345678",
    "whatsapp": "+8801712345678",
    "messenger": "100001234567890",
    "instagram": "friend_handle"
  }
}
```

Save with `Ctrl+O`, then `Enter`, then exit with `Ctrl+X`.

### Step 6: Grant Termux Permissions
When prompted, grant the following permissions:
- Storage access
- Phone calls
- Contacts (optional)

To grant storage manually:
```bash
termux-setup-storage
```

### Step 7: Test Installation
Run the test suite:
```bash
python test_jarvis.py
```

All tests should pass.

## ▶️ Running JARVIS

### Method 1: Using the Startup Script (Recommended)
```bash
./start_jarvis.sh
```

### Method 2: Direct Python
```bash
python app.py
```

### Method 3: Background Mode
```bash
python app.py > jarvis.log 2>&1 &
```

To stop background process:
```bash
pkill -f "python.*app.py"
```

## 🌐 Accessing the Interface

### On the Same Device
1. Open Chrome or another browser on your Android device
2. Navigate to: `http://localhost:5000`
3. Grant microphone permissions when prompted

### On Another Device (Same Network)
1. Find your device's IP address:
```bash
ifconfig | grep "inet "
```

2. Open browser on another device
3. Navigate to: `http://YOUR_DEVICE_IP:5000`

## 🎤 Using Voice Commands

### First Time Setup
1. Open JARVIS in Chrome browser
2. Click the "🎤 Voice" button
3. Allow microphone access when prompted
4. Say a command (e.g., "what time is it")
5. Wait for response in status box

### Tips for Better Recognition
- Speak clearly and naturally
- Use Chrome or Edge for best results
- Ensure microphone is working
- Try typing commands first to test

## 📝 Configuring Contacts

### Finding Facebook/Messenger ID

#### Method 1: Desktop Browser
1. Go to facebook.com
2. Visit your friend's profile
3. Right-click → "View Page Source"
4. Search for `"userID":"` or `"entity_id":"`
5. Copy the numeric ID (e.g., 100001234567890)

#### Method 2: Mobile Browser
1. Open Facebook in mobile browser (not app)
2. Go to friend's profile
3. Look at URL: `facebook.com/profile.php?id=XXXXXXXXX`
4. The number is the user ID

#### Method 3: Graph API
1. Visit: `https://graph.facebook.com/USERNAME`
2. Look for `"id"` field in JSON response

### Instagram Handle
- Just the username without `@`
- Example: For `@john.doe`, use `"john.doe"`
- Find on Instagram profile URL: `instagram.com/username`

### Phone Number Format
Always use international format:
- Bangladesh: `+8801712345678`
- USA: `+11234567890`
- UK: `+441234567890`
- India: `+919876543210`

Format: `+[Country Code][Number]` (no spaces)

## 🔧 Troubleshooting

### "ModuleNotFoundError: No module named 'flask'"
**Solution:**
```bash
pip install flask
```

### "termux-battery-status: command not found"
**Solution:**
1. Install Termux:API app from F-Droid
2. Install package: `pkg install termux-api`
3. Restart Termux

### "Permission Denied" when running script
**Solution:**
```bash
chmod +x start_jarvis.sh
chmod +x app.py
```

### Voice Recognition Not Working
**Solutions:**
- Use Chrome or Edge browser (better support)
- Grant microphone permissions in browser
- Check microphone is working with other apps
- Try typing commands as fallback

### WhatsApp/Messenger Not Opening
**Solutions:**
- Verify app is installed
- Check phone number format in contacts.json
- Verify Facebook ID is correct (numeric only)
- Grant necessary permissions to Termux

### "Contact not found"
**Solutions:**
- Check spelling in contacts.json
- Reload contacts: Click "Reload Contacts" button
- Verify JSON syntax is valid
- Try exact name from contacts.json

### App Won't Start
**Solutions:**
```bash
# Check if port 5000 is already in use
lsof -i :5000

# Kill existing process
pkill -f "python.*app.py"

# Try different port
PORT=8080 python app.py
```

### Commands Timeout
**Solutions:**
- Increase timeout in app.py:
  ```python
  COMMAND_TIMEOUT = 20  # Increase from 10
  ```
- Check Termux:API is installed
- Verify Android permissions
- Test commands manually in terminal

## 🔒 Permissions Required

### Termux Permissions
- Storage (for reading contacts.json)
- Display over other apps (optional, for notifications)

### Android App Permissions
Grant these when prompted:
- Phone (for making calls)
- Contacts (optional)
- Microphone (for voice recognition in browser)

### Browser Permissions
- Microphone (for voice recognition)

## 🎯 Performance Optimization

### For Better Battery Life
1. Use text commands instead of voice when possible
2. Close browser when not using
3. Stop JARVIS when not needed: `pkill -f "python.*app.py"`

### For Faster Response
1. Use typed commands instead of voice
2. Keep contacts.json small (remove unused contacts)
3. Close other apps to free memory

### For Reliability
1. Keep Termux and apps updated
2. Use stable WiFi connection
3. Don't close Termux while JARVIS is running
4. Use wake lock if running in background:
   ```bash
   termux-wake-lock
   ```

## 🔄 Updating JARVIS

### If Using Git
```bash
cd ~/jarvis-v55
git pull
pip install -r requirements.txt
```

### Manual Update
1. Backup your contacts.json
2. Download new version
3. Replace files (except contacts.json)
4. Restart JARVIS

## 🧪 Testing Your Setup

### Test 1: Basic Functionality
```bash
python test_jarvis.py
```
Expected: All tests pass

### Test 2: Flask Server
```bash
python app.py
```
Expected: "Running on http://0.0.0.0:5000"

### Test 3: Web Interface
1. Open browser to `http://localhost:5000`
2. Expected: JARVIS interface loads

### Test 4: Text Command
1. Type: "what time is it"
2. Click "Send Command"
3. Expected: Current time displayed

### Test 5: Voice Command (if supported)
1. Click "🎤 Voice" button
2. Say: "what time is it"
3. Expected: Time displayed

### Test 6: Contact Command
1. Type: "call [contact name]"
2. Expected: Dialer opens with number

## 📱 Running on Startup (Advanced)

### Using Termux:Boot
1. Install Termux:Boot from F-Droid
2. Create startup script:
```bash
mkdir -p ~/.termux/boot
nano ~/.termux/boot/start-jarvis.sh
```

3. Add content:
```bash
#!/data/data/com.termux/files/usr/bin/bash
cd ~/jarvis-v55
python app.py > ~/jarvis.log 2>&1 &
```

4. Make executable:
```bash
chmod +x ~/.termux/boot/start-jarvis.sh
```

5. Reboot device to test

## 🛠️ Customization

### Change Port
Edit app.py:
```python
port = int(os.environ.get('PORT', 8080))  # Changed from 5000
```

Or use environment variable:
```bash
PORT=8080 python app.py
```

### Change Timeout
Edit app.py:
```python
COMMAND_TIMEOUT = 20  # Changed from 10
MAX_RETRIES = 5       # Changed from 3
```

### Add Custom Commands
Edit app.py `process_general_command()` function:
```python
if 'custom' in command_lower:
    # Your custom logic here
    return True, "Custom command executed"
```

## 📊 Monitoring

### View Logs
If running in background:
```bash
tail -f ~/jarvis.log
```

### Check Process
```bash
ps aux | grep python
```

### Resource Usage
```bash
top
```
Press `q` to exit.

## 🆘 Getting Help

### Check Logs
JARVIS logs all commands and errors to console/log file.

### Test Individual Commands
```bash
python -c "from app import process_command; print(process_command('what time is it'))"
```

### Verify Contacts Loading
```bash
python -c "from app import load_contacts, contacts_data; load_contacts(); print(contacts_data)"
```

### Test Shell Commands
```bash
# Test time command
date '+%I:%M %p'

# Test battery (requires termux-api)
termux-battery-status

# Test intent
am start -n com.whatsapp/.HomeActivity
```

## 📚 Additional Resources

- [Termux Wiki](https://wiki.termux.com/)
- [Android Intents Reference](https://developer.android.com/guide/components/intents-filters)
- [Flask Documentation](https://flask.palletsprojects.com/)
- [Web Speech API](https://developer.mozilla.org/en-US/docs/Web/API/Web_Speech_API)

## 🎓 Learning More

### Understanding the Code
1. Start with `app.py` - main application
2. Read function docstrings
3. Check `test_jarvis.py` for examples
4. Review `USAGE_EXAMPLES.md` for patterns

### Extending JARVIS
1. Add new patterns to `extract_intent_and_target()`
2. Create handler functions (e.g., `open_telegram_chat()`)
3. Add to `process_contact_command()` or `process_general_command()`
4. Test with `test_jarvis.py`

## ✅ Setup Checklist

- [ ] Termux installed
- [ ] Termux:API installed and working
- [ ] Python installed (`python --version`)
- [ ] Flask installed (`pip show flask`)
- [ ] Repository cloned/downloaded
- [ ] contacts.json configured
- [ ] Test suite passes (`python test_jarvis.py`)
- [ ] JARVIS starts (`python app.py`)
- [ ] Web interface accessible (`http://localhost:5000`)
- [ ] Voice recognition works (in Chrome)
- [ ] Test command works ("what time is it")
- [ ] WhatsApp/Messenger/Instagram apps installed
- [ ] Phone permissions granted

---

**Congratulations!** 🎉 Your JARVIS V55 setup is complete!

For daily use, just run:
```bash
./start_jarvis.sh
```

Then open `http://localhost:5000` in your browser and start using voice commands!
