#!/usr/bin/env python3
"""
Test suite for JARVIS automation handlers.
Tests messaging, phone, media, and search handlers in isolation.
"""

import unittest
import time
from unittest.mock import patch, MagicMock
from pathlib import Path
import sys

# Import handlers
sys.path.insert(0, str(Path(__file__).parent))

from jarvis import messaging, phone_handler, media_handler, search_handler


class TestMessagingHandler(unittest.TestCase):
    """Test messaging handler functions"""
    
    @patch('jarvis.messaging._execute_adb_command')
    def test_send_message_whatsapp(self, mock_adb):
        """Test sending WhatsApp message"""
        mock_adb.return_value = (True, "", None)
        
        success, msg = messaging.send_message(
            'whatsapp',
            '+8801712345678',
            'Hello world',
            delay_before_send=0.1
        )
        
        self.assertTrue(success)
        self.assertIn('Message sent', msg)
        # Should have calls for: open app, type message, send
        self.assertGreaterEqual(mock_adb.call_count, 2)
    
    @patch('jarvis.messaging._execute_adb_command')
    def test_send_message_messenger(self, mock_adb):
        """Test sending Messenger message"""
        mock_adb.return_value = (True, "", None)
        
        success, msg = messaging.send_message(
            'messenger',
            '100001234567890',
            'Test message',
            delay_before_send=0.1
        )
        
        self.assertTrue(success)
        self.assertIn('Message sent', msg)
        self.assertGreaterEqual(mock_adb.call_count, 2)
    
    @patch('jarvis.messaging._execute_adb_command')
    def test_send_message_no_params(self, mock_adb):
        """Test send_message with missing parameters"""
        success, msg = messaging.send_message('', '', '')
        self.assertFalse(success)
        self.assertIn('Missing required', msg)
    
    def test_send_message_scheduled(self):
        """Test scheduled message sending"""
        with patch('jarvis.messaging._execute_adb_command') as mock_adb:
            mock_adb.return_value = (True, "", None)
            
            # Schedule for 1 second from now
            future_time = time.time() + 1.0
            success, msg = messaging.send_message(
                'whatsapp',
                '+8801712345678',
                'Scheduled message',
                when=future_time,
                delay_before_send=0.1
            )
            
            self.assertTrue(success)
            self.assertIn('scheduled', msg.lower())
    
    @patch('jarvis.messaging._execute_adb_command')
    def test_open_whatsapp(self, mock_adb):
        """Test opening WhatsApp chat"""
        mock_adb.return_value = (True, "", None)
        
        success, msg = messaging.open_whatsapp(
            '+8801712345678',
            wait_delay=0.1
        )
        
        self.assertTrue(success)
        self.assertIn('WhatsApp', msg)
    
    @patch('jarvis.messaging._execute_adb_command')
    def test_open_messenger(self, mock_adb):
        """Test opening Messenger chat"""
        mock_adb.return_value = (True, "", None)
        
        success, msg = messaging.open_messenger(
            '100001234567890',
            wait_delay=0.1
        )
        
        self.assertTrue(success)
        self.assertIn('Messenger', msg)


class TestPhoneHandler(unittest.TestCase):
    """Test phone handler functions"""
    
    @patch('jarvis.phone_handler._execute_adb_command')
    def test_dial_number_sim1(self, mock_adb):
        """Test dialing with SIM 1 (default)"""
        mock_adb.return_value = (True, "", None)
        
        success, msg = phone_handler.dial_number('+8801712345678')
        
        self.assertTrue(success)
        self.assertIn('Calling', msg)
        self.assertIn('SIM 1', msg)
    
    @patch('jarvis.phone_handler._execute_adb_command')
    def test_dial_number_sim2(self, mock_adb):
        """Test dialing with SIM 2"""
        mock_adb.return_value = (True, "", None)
        
        success, msg = phone_handler.dial_number(
            '+8801712345678',
            sim=2
        )
        
        self.assertTrue(success)
        self.assertIn('SIM 2', msg)
    
    @patch('jarvis.phone_handler._execute_adb_command')
    def test_dial_with_sim_instruction(self, mock_adb):
        """Test dialing with SIM instruction string"""
        mock_adb.return_value = (True, "", None)
        
        success, msg = phone_handler.dial_number(
            '+8801712345678',
            instruction='using SIM 2'
        )
        
        self.assertTrue(success)
        self.assertIn('SIM 2', msg)
    
    @patch('jarvis.phone_handler._execute_adb_command')
    def test_dial_no_number(self, mock_adb):
        """Test dial_number with no number"""
        success, msg = phone_handler.dial_number('')
        self.assertFalse(success)
        self.assertIn('No phone number', msg)
    
    @patch('jarvis.phone_handler._execute_adb_command')
    def test_dial_from_contact(self, mock_adb):
        """Test dialing a contact"""
        mock_adb.return_value = (True, "", None)
        
        success, msg = phone_handler.dial_from_contact(
            'Ahmed',
            '+8801934567890'
        )
        
        self.assertTrue(success)
        self.assertIn('Ahmed', msg)
    
    @patch('jarvis.phone_handler._execute_adb_command')
    def test_end_call(self, mock_adb):
        """Test ending a call"""
        mock_adb.return_value = (True, "", None)
        
        success, msg = phone_handler.end_call()
        
        self.assertTrue(success)
        self.assertIn('ended', msg.lower())
    
    @patch('jarvis.phone_handler._execute_adb_command')
    def test_answer_call(self, mock_adb):
        """Test answering a call"""
        mock_adb.return_value = (True, "", None)
        
        success, msg = phone_handler.answer_call()
        
        self.assertTrue(success)
        self.assertIn('answered', msg.lower())


class TestMediaHandler(unittest.TestCase):
    """Test media handler functions"""
    
    @patch('jarvis.media_handler._execute_adb_command')
    def test_search_youtube(self, mock_adb):
        """Test YouTube search"""
        mock_adb.return_value = (True, "", None)
        
        success, msg = media_handler.search_youtube(
            'python tutorial',
            tap_first=False,
            wait_delay=0.1
        )
        
        self.assertTrue(success)
        self.assertIn('YouTube', msg)
        self.assertIn('python tutorial', msg)
    
    @patch('jarvis.media_handler._execute_adb_command')
    def test_search_google(self, mock_adb):
        """Test Google search"""
        mock_adb.return_value = (True, "", None)
        
        success, msg = media_handler.search_google(
            'machine learning',
            tap_first=False,
            wait_delay=0.1
        )
        
        self.assertTrue(success)
        self.assertIn('Google', msg)
        self.assertIn('machine learning', msg)
    
    @patch('jarvis.media_handler._execute_adb_command')
    def test_search_instagram(self, mock_adb):
        """Test Instagram search"""
        mock_adb.return_value = (True, "", None)
        
        success, msg = media_handler.search_instagram(
            'photography',
            tap_first=False,
            wait_delay=0.1
        )
        
        self.assertTrue(success)
        self.assertIn('Instagram', msg)
        self.assertIn('photography', msg)
    
    @patch('jarvis.media_handler._execute_adb_command')
    def test_search_facebook(self, mock_adb):
        """Test Facebook search"""
        mock_adb.return_value = (True, "", None)
        
        success, msg = media_handler.search_facebook(
            'technology news',
            tap_first=False,
            wait_delay=0.1
        )
        
        self.assertTrue(success)
        self.assertIn('Facebook', msg)
        self.assertIn('technology news', msg)
    
    @patch('jarvis.media_handler._execute_adb_command')
    def test_search_no_query(self, mock_adb):
        """Test search with no query"""
        success, msg = media_handler.search_youtube('')
        self.assertFalse(success)
        self.assertIn('No search query', msg)


class TestSearchHandler(unittest.TestCase):
    """Test search handler functions"""
    
    @patch('jarvis.search_handler._execute_adb_command')
    def test_search_weather_with_location(self, mock_adb):
        """Test weather search for specific location"""
        mock_adb.return_value = (True, "", None)
        
        success, msg = search_handler.search_weather(
            'New York',
            wait_delay=0.1
        )
        
        self.assertTrue(success)
        self.assertIn('New York', msg)
        self.assertIn('weather', msg.lower())
    
    @patch('jarvis.search_handler._execute_adb_command')
    def test_search_weather_current_location(self, mock_adb):
        """Test weather search for current location"""
        mock_adb.return_value = (True, "", None)
        
        success, msg = search_handler.search_weather(
            wait_delay=0.1
        )
        
        self.assertTrue(success)
        self.assertIn('weather', msg.lower())
    
    @patch('jarvis.search_handler._execute_adb_command')
    def test_search_generic(self, mock_adb):
        """Test generic search"""
        mock_adb.return_value = (True, "", None)
        
        success, msg = search_handler.search_generic(
            'artificial intelligence',
            wait_delay=0.1
        )
        
        self.assertTrue(success)
        self.assertIn('artificial intelligence', msg)
    
    @patch('jarvis.search_handler._execute_adb_command')
    def test_search_news(self, mock_adb):
        """Test news search"""
        mock_adb.return_value = (True, "", None)
        
        success, msg = search_handler.search_news(
            'technology',
            wait_delay=0.1
        )
        
        self.assertTrue(success)
        self.assertIn('news', msg.lower())
    
    @patch('jarvis.search_handler._execute_adb_command')
    def test_search_maps(self, mock_adb):
        """Test maps search"""
        mock_adb.return_value = (True, "", None)
        
        success, msg = search_handler.search_maps(
            'Times Square',
            wait_delay=0.1
        )
        
        self.assertTrue(success)
        self.assertIn('Times Square', msg)
    
    @patch('jarvis.search_handler._execute_adb_command')
    def test_search_wikipedia(self, mock_adb):
        """Test Wikipedia search"""
        mock_adb.return_value = (True, "", None)
        
        success, msg = search_handler.search_wikipedia(
            'Python programming',
            wait_delay=0.1
        )
        
        self.assertTrue(success)
        self.assertIn('Wikipedia', msg)
        self.assertIn('Python programming', msg)


class TestADBCommandExecution(unittest.TestCase):
    """Test ADB command execution across handlers"""
    
    @patch('subprocess.run')
    def test_command_success(self, mock_run):
        """Test successful command execution"""
        mock_run.return_value = MagicMock(
            returncode=0,
            stdout='output',
            stderr=None
        )
        
        success, output, error = messaging._execute_adb_command('test command')
        
        self.assertTrue(success)
        self.assertEqual(output, 'output')
        self.assertIsNone(error)
    
    @patch('subprocess.run')
    def test_command_failure(self, mock_run):
        """Test failed command execution"""
        mock_run.return_value = MagicMock(
            returncode=1,
            stdout='',
            stderr='error message'
        )
        
        success, output, error = phone_handler._execute_adb_command('failing command')
        
        self.assertFalse(success)
        self.assertIn('error message', error)
    
    @patch('subprocess.run')
    def test_command_timeout(self, mock_run):
        """Test command timeout"""
        mock_run.side_effect = TimeoutError('Command timed out')
        
        success, output, error = media_handler._execute_adb_command('slow command')
        
        self.assertFalse(success)


class TestIntegration(unittest.TestCase):
    """Integration tests for automation handlers"""
    
    @patch('jarvis.messaging._execute_adb_command')
    def test_whatsapp_workflow(self, mock_adb):
        """Test complete WhatsApp workflow"""
        mock_adb.return_value = (True, "", None)
        
        # Open chat
        success, msg = messaging.open_whatsapp('+8801712345678', wait_delay=0.1)
        self.assertTrue(success)
        
        # Send message
        success, msg = messaging.send_message(
            'whatsapp',
            '+8801712345678',
            'Test message',
            delay_before_send=0.1
        )
        self.assertTrue(success)
    
    @patch('jarvis.phone_handler._execute_adb_command')
    def test_phone_workflow(self, mock_adb):
        """Test complete phone call workflow"""
        mock_adb.return_value = (True, "", None)
        
        # Dial number
        success, msg = phone_handler.dial_number('+8801712345678')
        self.assertTrue(success)
        
        # End call
        success, msg = phone_handler.end_call()
        self.assertTrue(success)


if __name__ == '__main__':
    unittest.main()
