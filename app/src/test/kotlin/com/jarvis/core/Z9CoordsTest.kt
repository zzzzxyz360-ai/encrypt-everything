package com.jarvis.core

import org.junit.Test
import org.junit.Assert.*

class Z9CoordsTest {

    @Test
    fun testAllPointsAreWithinScreenBounds() {
        val screenWidth = 1080
        val screenHeight = 2400

        val points = listOf(
            Z9Coords.LOCK_SWIPE_START,
            Z9Coords.LOCK_SWIPE_END,
            Z9Coords.HOME_BTN,
            Z9Coords.BACK_BTN,
            Z9Coords.RECENT_BTN,
            Z9Coords.NOTIFICATION_START,
            Z9Coords.KEYBOARD_GBOARD,
            Z9Coords.KEYBOARD_RIDMIK,
            Z9Coords.KEYBOARD_SWIFTKEY,
            Z9Coords.WP_SEARCH_ICON,
            Z9Coords.WP_FIRST_RESULT,
            Z9Coords.WP_INPUT_BAR,
            Z9Coords.WP_VOICE_MIC,
            Z9Coords.WP_ATTACH_MENU,
            Z9Coords.MSG_COMPOSE,
            Z9Coords.MSG_SEARCH_BAR,
            Z9Coords.MSG_FIRST_RESULT,
            Z9Coords.MSG_INPUT_BAR,
            Z9Coords.IG_DM_LIST,
            Z9Coords.IG_FIRST_CHAT,
            Z9Coords.IG_CREATE_POST,
            Z9Coords.IG_SEARCH_TAB,
            Z9Coords.FB_CREATE_POST,
            Z9Coords.FB_POST_BTN,
            Z9Coords.FB_SEARCH,
            Z9Coords.TG_SEARCH,
            Z9Coords.TG_NEW_MSG,
            Z9Coords.TG_MENU,
            Z9Coords.DC_CHANNEL_LIST,
            Z9Coords.DC_SERVER_RAIL,
            Z9Coords.DC_INPUT,
            Z9Coords.X_NEW_TWEET,
            Z9Coords.X_SEARCH_TAB,
            Z9Coords.CHROME_ADDRESS,
            Z9Coords.PLAYSTORE_SEARCH,
            Z9Coords.TERMUX_ENTER
        )

        for (point in points) {
            assertTrue("X coordinate out of bounds: ${point.x}", point.x in 0..screenWidth)
            assertTrue("Y coordinate out of bounds: ${point.y}", point.y in 0..screenHeight)
        }
    }

    @Test
    fun testCoordinatesAreNotNull() {
        assertNotNull(Z9Coords.LOCK_SWIPE_START)
        assertNotNull(Z9Coords.HOME_BTN)
        assertNotNull(Z9Coords.WP_SEARCH_ICON)
    }

    @Test
    fun testLockSwipeCoordinatesValid() {
        val screenWidth = 1080
        val screenHeight = 2400

        assertTrue(Z9Coords.LOCK_SWIPE_START.x in 0..screenWidth)
        assertTrue(Z9Coords.LOCK_SWIPE_START.y in 0..screenHeight)
        assertTrue(Z9Coords.LOCK_SWIPE_END.x in 0..screenWidth)
        assertTrue(Z9Coords.LOCK_SWIPE_END.y in 0..screenHeight)

        // Lock swipe should move upward
        assertTrue(Z9Coords.LOCK_SWIPE_END.y < Z9Coords.LOCK_SWIPE_START.y)
    }
}
