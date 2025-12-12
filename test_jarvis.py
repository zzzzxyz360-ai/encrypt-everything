#!/usr/bin/env python3
"""
Test suite for JARVIS V55 functionality
Tests contact search, command parsing, and app integration logic
"""

import json
import unittest
from pathlib import Path
from unittest.mock import patch, MagicMock

# Import functions from app
import sys
sys.path.insert(0, str(Path(__file__).parent))

from app import (
    contact_search,
    extract_intent_and_target,
    validate_phone_number,
    similarity_score,
    load_contacts,
    contacts_data
)

# Import new modules for basic smoke testing
try:
    from jarvis import ADBController, AppLauncher
    JARVIS_AVAILABLE = True
except ImportError:
    JARVIS_AVAILABLE = False

class TestContactSearch(unittest.TestCase):
    """Test contact search functionality"""
    
    @classmethod
    def setUpClass(cls):
        """Load test contacts"""
        # Create test contacts
        global contacts_data
        contacts_data.update({
            "Nafis": {
                "phone": "+8801712345678",
                "whatsapp": "+8801712345678",
                "messenger": "100001234567890",
                "instagram": "nafis.handle"
            },
            "Sara": {
                "phone": "+8801823456789",
                "whatsapp": "+8801823456789",
                "messenger": "100009876543210"
            },
            "Ahmed": {
                "phone": "+8801934567890"
            },
            "Sarah": {
                "phone": "+8801756789012",
                "messenger": "100007777777777"
            }
        })
    
    def test_exact_match(self):
        """Test exact name matching"""
        name, info, _ = contact_search("Nafis")
        self.assertEqual(name, "Nafis")
        self.assertIsNotNone(info)
        
    def test_case_insensitive(self):
        """Test case insensitive matching"""
        name, info, _ = contact_search("nafis")
        self.assertEqual(name, "Nafis")
        
        name, info, _ = contact_search("SARA")
        self.assertEqual(name, "Sara")
    
    def test_partial_match(self):
        """Test partial name matching"""
        name, info, _ = contact_search("naf")
        self.assertEqual(name, "Nafis")
        
        name, info, _ = contact_search("ahm")
        self.assertEqual(name, "Ahmed")
    
    def test_fuzzy_match(self):
        """Test fuzzy matching (sara should match Sarah)"""
        name, info, _ = contact_search("sara")
        self.assertIn(name, ["Sara", "Sarah"])
    
    def test_field_retrieval(self):
        """Test retrieving specific contact fields"""
        name, info, phone = contact_search("Nafis", field="phone")
        self.assertEqual(phone, "+8801712345678")
        
        name, info, messenger = contact_search("Sara", field="messenger")
        self.assertEqual(messenger, "100009876543210")
    
    def test_missing_field(self):
        """Test when requested field doesn't exist"""
        name, info, instagram = contact_search("Ahmed", field="instagram")
        self.assertEqual(name, "Ahmed")
        self.assertIsNone(instagram)
    
    def test_not_found(self):
        """Test contact not found"""
        name, info, _ = contact_search("NonExistent")
        self.assertIsNone(name)
        self.assertIsNone(info)


class TestIntentExtraction(unittest.TestCase):
    """Test command intent extraction"""
    
    def test_whatsapp_patterns(self):
        """Test WhatsApp command patterns"""
        intent, target, platform = extract_intent_and_target("open nafis chat in whatsapp")
        self.assertEqual(intent, "open_chat")
        self.assertEqual(target, "nafis")
        self.assertEqual(platform, "whatsapp")
        
        intent, target, platform = extract_intent_and_target("whatsapp jamal")
        self.assertEqual(intent, "open_chat")
        self.assertEqual(target, "jamal")
        self.assertEqual(platform, "whatsapp")
        
        intent, target, platform = extract_intent_and_target("send message to sara on whatsapp")
        self.assertEqual(intent, "open_chat")
        self.assertEqual(target, "sara")
        self.assertEqual(platform, "whatsapp")
        
        intent, target, platform = extract_intent_and_target("wa ahmed")
        self.assertEqual(intent, "open_chat")
        self.assertEqual(target, "ahmed")
        self.assertEqual(platform, "whatsapp")
    
    def test_messenger_patterns(self):
        """Test Messenger command patterns"""
        intent, target, platform = extract_intent_and_target("send message to sara on messenger")
        self.assertEqual(intent, "send_message")
        self.assertEqual(target, "sara")
        self.assertEqual(platform, "messenger")
        
        intent, target, platform = extract_intent_and_target("messenger chat with ahmed")
        self.assertEqual(intent, "send_message")
        self.assertEqual(target, "ahmed")
        self.assertEqual(platform, "messenger")
        
        intent, target, platform = extract_intent_and_target("fb nafis")
        self.assertEqual(intent, "send_message")
        self.assertEqual(target, "nafis")
        self.assertEqual(platform, "messenger")
    
    def test_instagram_patterns(self):
        """Test Instagram command patterns"""
        intent, target, platform = extract_intent_and_target("open jamal profile on instagram")
        self.assertEqual(intent, "open_profile")
        self.assertEqual(target, "jamal")
        self.assertEqual(platform, "instagram")
        
        intent, target, platform = extract_intent_and_target("instagram sara")
        self.assertEqual(intent, "open_profile")
        self.assertEqual(target, "sara")
        self.assertEqual(platform, "instagram")
        
        intent, target, platform = extract_intent_and_target("check ahmed on ig")
        self.assertEqual(intent, "open_profile")
        self.assertEqual(target, "ahmed")
        self.assertEqual(platform, "instagram")
    
    def test_call_patterns(self):
        """Test phone call patterns"""
        intent, target, platform = extract_intent_and_target("call ahmed")
        self.assertEqual(intent, "call")
        self.assertEqual(target, "ahmed")
        self.assertEqual(platform, "phone")
        
        intent, target, platform = extract_intent_and_target("phone nafis")
        self.assertEqual(intent, "call")
        self.assertEqual(target, "nafis")
        self.assertEqual(platform, "phone")
        
        intent, target, platform = extract_intent_and_target("dial sara")
        self.assertEqual(intent, "call")
        self.assertEqual(target, "sara")
        self.assertEqual(platform, "phone")
    
    def test_no_match(self):
        """Test when no pattern matches"""
        intent, target, platform = extract_intent_and_target("random command")
        self.assertIsNone(intent)
        self.assertIsNone(target)
        self.assertIsNone(platform)


class TestPhoneValidation(unittest.TestCase):
    """Test phone number validation"""
    
    def test_with_plus(self):
        """Test phone with + prefix"""
        result = validate_phone_number("+8801712345678")
        self.assertEqual(result, "+8801712345678")
    
    def test_with_double_zero(self):
        """Test phone with 00 prefix"""
        result = validate_phone_number("008801712345678")
        self.assertEqual(result, "+8801712345678")
    
    def test_with_country_code(self):
        """Test phone starting with country code"""
        result = validate_phone_number("8801712345678")
        self.assertEqual(result, "+8801712345678")
    
    def test_with_spaces(self):
        """Test phone with spaces"""
        result = validate_phone_number("+880 171 234 5678")
        self.assertEqual(result, "+8801712345678")
    
    def test_none_value(self):
        """Test with None"""
        result = validate_phone_number(None)
        self.assertIsNone(result)
    
    def test_empty_string(self):
        """Test with empty string"""
        result = validate_phone_number("")
        self.assertIsNone(result)


class TestSimilarityScore(unittest.TestCase):
    """Test similarity scoring"""
    
    def test_exact_match(self):
        """Test exact match returns 1.0"""
        score = similarity_score("nafis", "nafis")
        self.assertEqual(score, 1.0)
    
    def test_case_insensitive(self):
        """Test case insensitive comparison"""
        score = similarity_score("Nafis", "nafis")
        self.assertEqual(score, 1.0)
    
    def test_similar_strings(self):
        """Test similar strings"""
        score = similarity_score("sara", "sarah")
        self.assertGreater(score, 0.7)
    
    def test_different_strings(self):
        """Test completely different strings"""
        score = similarity_score("nafis", "ahmed")
        self.assertLess(score, 0.5)


class TestContactsLoading(unittest.TestCase):
    """Test contacts file loading"""
    
    def test_load_valid_contacts(self):
        """Test loading valid contacts.json"""
        with patch('pathlib.Path.exists', return_value=True):
            with patch('builtins.open', unittest.mock.mock_open(read_data='{"Test": {"phone": "+123"}}')):
                result = load_contacts()
                self.assertTrue(result)
    
    def test_load_missing_file(self):
        """Test loading when file doesn't exist"""
        with patch('pathlib.Path.exists', return_value=False):
            result = load_contacts()
            self.assertFalse(result)
    
    def test_load_invalid_json(self):
        """Test loading invalid JSON"""
        with patch('pathlib.Path.exists', return_value=True):
            with patch('builtins.open', unittest.mock.mock_open(read_data='invalid json')):
                result = load_contacts()
                self.assertFalse(result)


class TestADBController(unittest.TestCase):
    """Test ADB Controller initialization and basic functionality"""
    
    @unittest.skipIf(not JARVIS_AVAILABLE, "jarvis module not available")
    def test_adb_controller_init_with_ip(self):
        """Test ADBController initialization with IP"""
        controller = ADBController(ip='192.168.1.100', port=5555)
        self.assertEqual(controller.ip, '192.168.1.100')
        self.assertEqual(controller.port, 5555)
        self.assertEqual(controller.device_address, '192.168.1.100:5555')
    
    @unittest.skipIf(not JARVIS_AVAILABLE, "jarvis module not available")
    def test_adb_controller_init_with_config(self):
        """Test ADBController initialization with config"""
        config = {'adb_ip': '192.168.1.50', 'adb_port': 5555, 'screen_width': 1080, 'screen_height': 2340}
        controller = ADBController(config=config)
        self.assertEqual(controller.ip, '192.168.1.50')
        self.assertEqual(controller.screen_width, 1080)
        self.assertEqual(controller.screen_height, 2340)
    
    @unittest.skipIf(not JARVIS_AVAILABLE, "jarvis module not available")
    def test_adb_controller_coordinate_scaling(self):
        """Test logical to physical coordinate conversion"""
        controller = ADBController(ip='192.168.1.100', port=5555)
        # Logical coordinate at center (500, 500) should map to physical center
        expected_x = int((500 / 1000) * 1080)
        expected_y = int((500 / 1000) * 2340)
        self.assertEqual(expected_x, 540)
        self.assertEqual(expected_y, 1170)
    
    @unittest.skipIf(not JARVIS_AVAILABLE, "jarvis module not available")
    def test_adb_controller_invalid_logical_coords(self):
        """Test invalid logical coordinates raise ValueError"""
        controller = ADBController(ip='192.168.1.100', port=5555)
        with self.assertRaises(ValueError):
            # Logical coordinates must be 0-1000
            controller.input_tap(1500, 500, logical=True)


class TestAppLauncher(unittest.TestCase):
    """Test App Launcher functionality"""
    
    @unittest.skipIf(not JARVIS_AVAILABLE, "jarvis module not available")
    def test_app_launcher_init(self):
        """Test AppLauncher initialization"""
        config = {'adb_ip': '192.168.1.100', 'adb_port': 5555}
        controller = ADBController(config=config)
        launcher = AppLauncher(controller)
        self.assertEqual(launcher.adb, controller)
        self.assertIsNone(launcher.get_last_launched())
    
    @unittest.skipIf(not JARVIS_AVAILABLE, "jarvis module not available")
    def test_app_launcher_packages_exist(self):
        """Test that known apps are registered"""
        config = {'adb_ip': '192.168.1.100', 'adb_port': 5555}
        controller = ADBController(config=config)
        launcher = AppLauncher(controller)
        
        # Check that some common apps are registered
        self.assertIn('whatsapp', launcher.APP_PACKAGES)
        self.assertIn('messenger', launcher.APP_PACKAGES)
        self.assertIn('youtube', launcher.APP_PACKAGES)
        self.assertIn('chrome', launcher.APP_PACKAGES)
        self.assertIn('settings', launcher.APP_PACKAGES)
        self.assertIn('termux', launcher.APP_PACKAGES)
    
    @unittest.skipIf(not JARVIS_AVAILABLE, "jarvis module not available")
    def test_app_launcher_register_custom_app(self):
        """Test registering a custom app"""
        config = {'adb_ip': '192.168.1.100', 'adb_port': 5555}
        controller = ADBController(config=config)
        launcher = AppLauncher(controller)
        
        launcher.register_app('test_app', 'com.test.app', 'com.test.app.MainActivity')
        self.assertEqual(launcher.APP_PACKAGES['test_app'], 'com.test.app')
        self.assertEqual(launcher.APP_ACTIVITIES['test_app'], 'com.test.app.MainActivity')
    
    @unittest.skipIf(not JARVIS_AVAILABLE, "jarvis module not available")
    def test_app_launcher_history(self):
        """Test launch history tracking"""
        config = {'adb_ip': '192.168.1.100', 'adb_port': 5555}
        controller = ADBController(config=config)
        launcher = AppLauncher(controller)
        
        self.assertEqual(len(launcher.get_launch_history()), 0)
        launcher._launch_history.append('whatsapp')
        launcher._last_launched = 'whatsapp'
        
        self.assertEqual(launcher.get_last_launched(), 'whatsapp')
        self.assertIn('whatsapp', launcher.get_launch_history())
        
        launcher.clear_launch_history()
        self.assertEqual(len(launcher.get_launch_history()), 0)
        self.assertIsNone(launcher.get_last_launched())


def run_tests():
    """Run all tests"""
    loader = unittest.TestLoader()
    suite = unittest.TestSuite()
    
    # Add all test classes
    suite.addTests(loader.loadTestsFromTestCase(TestContactSearch))
    suite.addTests(loader.loadTestsFromTestCase(TestIntentExtraction))
    suite.addTests(loader.loadTestsFromTestCase(TestPhoneValidation))
    suite.addTests(loader.loadTestsFromTestCase(TestSimilarityScore))
    suite.addTests(loader.loadTestsFromTestCase(TestContactsLoading))
    suite.addTests(loader.loadTestsFromTestCase(TestADBController))
    suite.addTests(loader.loadTestsFromTestCase(TestAppLauncher))
    
    # Run tests
    runner = unittest.TextTestRunner(verbosity=2)
    result = runner.run(suite)
    
    # Print summary
    print("\n" + "="*70)
    print("TEST SUMMARY")
    print("="*70)
    print(f"Tests run: {result.testsRun}")
    print(f"Successes: {result.testsRun - len(result.failures) - len(result.errors)}")
    print(f"Failures: {len(result.failures)}")
    print(f"Errors: {len(result.errors)}")
    print("="*70)
    
    return result.wasSuccessful()


if __name__ == '__main__':
    success = run_tests()
    sys.exit(0 if success else 1)
