# JARVIS V55 - Quick Reference Guide

## 📱 Contact Commands

| Command | Example | Requirement |
|---------|---------|-------------|
| **WhatsApp** | `"whatsapp nafis"` | `whatsapp` or `phone` field |
| **Messenger** | `"messenger sara"` | `messenger` field (FB ID) |
| **Instagram** | `"instagram jamal"` | `instagram` field (handle) |
| **Call** | `"call ahmed"` | `phone` field |

## 🔧 System Commands

| Command | Example | Requirement |
|---------|---------|-------------|
| **Time** | `"what time is it"` | None |
| **Date** | `"what's the date"` | None |
| **Battery** | `"check battery"` | termux-api |
| **Volume Up** | `"volume up"` | None |
| **Volume Down** | `"volume down"` | None |
| **Mute** | `"mute"` | None |
| **Brightness Up** | `"increase brightness"` | None |
| **Brightness Down** | `"decrease brightness"` | None |

## 📲 App Control

| Command | App |
|---------|-----|
| `"open whatsapp"` | WhatsApp |
| `"open messenger"` | Messenger |
| `"open instagram"` | Instagram |
| `"open browser"` | Chrome/Browser |

## 🔍 Search

| Command | Action |
|---------|--------|
| `"search for X"` | Google search for X |
| `"google X"` | Google search for X |

## 📝 contacts.json Structure

```json
{
  "Name": {
    "phone": "+8801712345678",      // For calls & WhatsApp fallback
    "whatsapp": "+8801712345678",   // For WhatsApp (optional)
    "messenger": "100001234567890", // Facebook ID (optional)
    "instagram": "handle"           // Without @ (optional)
  }
}
```

## 🎯 Pattern Variations

### WhatsApp
- `"open [name] chat in whatsapp"`
- `"whatsapp [name]"`
- `"wa [name]"`
- `"send message to [name] on whatsapp"`

### Messenger  
- `"send message to [name] on messenger"`
- `"messenger [name]"`
- `"fb [name]"`

### Instagram
- `"open [name] profile on instagram"`
- `"instagram [name]"`
- `"ig [name]"`

### Phone
- `"call [name]"`
- `"phone [name]"`
- `"dial [name]"`

## 🚀 Quick Start

1. **Install:** `pip install flask`
2. **Configure:** Edit `contacts.json`
3. **Run:** `python app.py` or `./start_jarvis.sh`
4. **Access:** `http://localhost:5000`
5. **Use:** Click 🎤 Voice or type command

## 🔍 Finding IDs

### Facebook/Messenger ID
1. Visit profile: `facebook.com/username`
2. Check page source for `"userID":"XXXXX"`
3. Use numeric ID in contacts.json

### Instagram Handle
- Just the username without `@`
- Example: `@john.doe` → `"john.doe"`

## ⚙️ Configuration

| File | Purpose |
|------|---------|
| `app.py` | Main application |
| `contacts.json` | Your contacts |
| `templates/index.html` | Web UI |
| `requirements.txt` | Dependencies |

## 🐛 Troubleshooting

| Issue | Solution |
|-------|----------|
| Voice not working | Use Chrome/Edge, grant mic permission |
| Contact not found | Check spelling in contacts.json |
| WhatsApp won't open | Verify phone number format (+CountryCode) |
| Messenger won't open | Check Facebook ID is numeric |
| Commands timeout | Install termux-api, check permissions |

## 📊 API Endpoints

| Method | Endpoint | Purpose |
|--------|----------|---------|
| POST | `/api/command` | Send command |
| GET | `/api/contacts` | List all contacts |
| GET | `/api/contacts/search?name=X` | Search contact |
| POST | `/api/reload-contacts` | Reload contacts.json |

## 🎯 Command Flow

```
Voice/Text Input
    ↓
Intent Extraction
    ↓
Contact Search (if needed)
    ↓
Execute Android Intent
    ↓
Return Success/Error
```

## 💡 Pro Tips

1. **Fuzzy Matching:** "sara" matches "Sara" or "Sarah"
2. **Reload:** Click "Reload Contacts" after editing contacts.json
3. **Testing:** Use text input to test before voice
4. **Logs:** Check terminal for detailed command execution
5. **Country Codes:** Always use `+CountryCode` format

## 🔒 Security

- Runs locally on device
- No external servers (except web speech API)
- Contact data stays on device
- Personal use only

## 📚 More Info

- Full documentation: [README.md](README.md)
- Detailed examples: [USAGE_EXAMPLES.md](USAGE_EXAMPLES.md)
- Source code: `app.py`

---

**JARVIS V55** - Optimized for Termux | Voice-Controlled | Direct App Integration
