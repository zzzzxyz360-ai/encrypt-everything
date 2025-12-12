#!/data/data/com.termux/files/usr/bin/bash

# JARVIS V55 Startup Script for Termux
# This script starts the JARVIS Flask application

echo "================================"
echo "  JARVIS V55 - Voice Assistant  "
echo "================================"
echo ""

# Check if Python is installed
if ! command -v python &> /dev/null; then
    echo "❌ Python not found. Installing..."
    pkg install python -y
fi

# Check if Flask is installed
if ! python -c "import flask" &> /dev/null; then
    echo "❌ Flask not found. Installing..."
    pip install flask
fi

# Check if Termux:API is available
if ! command -v termux-battery-status &> /dev/null; then
    echo "⚠️  Warning: Termux:API not found."
    echo "   Install 'Termux:API' app from F-Droid or Play Store"
    echo "   Then run: pkg install termux-api"
    echo ""
fi

# Get the script directory
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

# Check if contacts.json exists
if [ ! -f "contacts.json" ]; then
    echo "⚠️  Warning: contacts.json not found"
    echo "   Creating sample contacts.json..."
    cat > contacts.json << 'EOF'
{
  "Example": {
    "phone": "+8801712345678",
    "whatsapp": "+8801712345678",
    "messenger": "100001234567890",
    "instagram": "example.handle"
  }
}
EOF
    echo "   ✓ Sample contacts.json created. Edit it with your contacts."
    echo ""
fi

# Kill any existing JARVIS instances
pkill -f "python.*app.py" 2>/dev/null

# Display startup info
echo "📱 Starting JARVIS V55..."
echo ""
echo "🌐 Access the web interface at:"
echo "   http://localhost:5000"
echo ""
echo "💡 Tips:"
echo "   - Use Chrome or Edge for best voice recognition"
echo "   - Grant microphone permissions when prompted"
echo "   - Edit contacts.json to add your contacts"
echo ""
echo "🛑 Press Ctrl+C to stop JARVIS"
echo ""
echo "================================"
echo ""

# Start the Flask app
python app.py
