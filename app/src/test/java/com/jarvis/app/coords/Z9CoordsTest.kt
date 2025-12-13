package com.jarvis.app.coords

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

/**
 * Unit tests for Z9Coords coordinate validation
 */
class Z9CoordsTest {

    @Test
    fun `test valid coordinate creation`() {
        val coords = Z9Coords(100, 200)
        assertEquals(100, coords.x)
        assertEquals(200, coords.y)
        assertTrue(coords.precision > 0.0)
    }

    @Test
    fun `test coordinate creation with custom precision`() {
        val coords = Z9Coords(150, 250, 0.8)
        assertEquals(150, coords.x)
        assertEquals(250, coords.y)
        assertEquals(0.8, coords.precision, 0.001)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `test negative coordinate rejection`() {
        Z9Coords(-10, 200)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `test negative Y coordinate rejection`() {
        Z9Coords(100, -200)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `test exceeding max coordinate value`() {
        val maxValue = Z9Coords.MAX_COORDINATE_VALUE
        Z9Coords(maxValue + 1, 200)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `test exceeding max Y coordinate value`() {
        val maxValue = Z9Coords.MAX_COORDINATE_VALUE
        Z9Coords(100, maxValue + 1)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `test invalid precision too low`() {
        Z9Coords(100, 200, 0.0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `test invalid precision too high`() {
        Z9Coords(100, 200, 1.1)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `test negative precision`() {
        Z9Coords(100, 200, -0.5)
    }

    @Test
    fun `test distance calculation`() {
        val coords1 = Z9Coords(0, 0)
        val coords2 = Z9Coords(3, 4)
        val expectedDistance = 5.0
        
        val actualDistance = coords1.distanceTo(coords2)
        assertEquals(expectedDistance, actualDistance, 0.001)
    }

    @Test
    fun `test distance calculation with larger coordinates`() {
        val coords1 = Z9Coords(100, 100)
        val coords2 = Z9Coords(300, 400)
        
        val distance = coords1.distanceTo(coords2)
        assertTrue(distance > 0)
        assertTrue(distance < 1000) // Reasonable upper bound
    }

    @Test
    fun `test normalize to screen bounds`() {
        val coords = Z9Coords(1500, 2500)
        val screenWidth = 1000
        val screenHeight = 2000
        
        val normalized = coords.normalizeToScreen(screenWidth, screenHeight)
        
        assertEquals(screenWidth - 1, normalized.x) // Should be clipped to screen width - 1
        assertEquals(screenHeight - 1, normalized.y) // Should be clipped to screen height - 1
    }

    @Test
    fun `test normalize to screen bounds within bounds`() {
        val coords = Z9Coords(500, 800)
        val screenWidth = 1000
        val screenHeight = 2000
        
        val normalized = coords.normalizeToScreen(screenWidth, screenHeight)
        
        assertEquals(500, normalized.x)
        assertEquals(800, normalized.y)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `test normalize with invalid screen width`() {
        val coords = Z9Coords(100, 200)
        coords.normalizeToScreen(0, 1000)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `test normalize with invalid screen height`() {
        val coords = Z9Coords(100, 200)
        coords.normalizeToScreen(1000, -1)
    }

    @Test
    fun `test offset calculation`() {
        val coords = Z9Coords(100, 200)
        val offset = coords.offset(50, 100)
        
        assertEquals(150, offset.x)
        assertEquals(300, offset.y)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `test offset with negative result`() {
        val coords = Z9Coords(50, 100)
        coords.offset(-100, 0) // Would result in negative x coordinate
    }

    @Test
    fun `test offset with zero offset`() {
        val coords = Z9Coords(100, 200)
        val offset = coords.offset(0, 0)
        
        assertEquals(coords, offset)
    }

    @Test
    fun `test bounding box creation`() {
        val coords1 = Z9Coords(100, 200)
        val coords2 = Z9Coords(300, 400)
        
        val bbox = coords1.boundingBoxWith(coords2)
        
        assertEquals(100, bbox.left)
        assertEquals(200, bbox.top)
        assertEquals(300, bbox.right)
        assertEquals(400, bbox.bottom)
    }

    @Test
    fun `test bounding box creation with reversed coordinates`() {
        val coords1 = Z9Coords(300, 400)
        val coords2 = Z9Coords(100, 200)
        
        val bbox = coords1.boundingBoxWith(coords2)
        
        assertEquals(100, bbox.left)
        assertEquals(200, bbox.top)
        assertEquals(300, bbox.right)
        assertEquals(400, bbox.bottom)
    }

    @Test
    fun `test bounding box properties`() {
        val coords1 = Z9Coords(100, 200)
        val coords2 = Z9Coords(300, 400)
        
        val bbox = coords1.boundingBoxWith(coords2)
        
        assertEquals(201, bbox.width)  // right - left + 1
        assertEquals(201, bbox.height) // bottom - top + 1
        assertEquals(Z9Coords(200, 300), bbox.center)
    }

    @Test
    fun `test radius check within radius`() {
        val coords1 = Z9Coords(0, 0)
        val coords2 = Z9Coords(3, 4) // Distance = 5
        val radius = 5.0
        
        assertTrue(coords1.isWithinRadius(coords2, radius))
    }

    @Test
    fun `test radius check outside radius`() {
        val coords1 = Z9Coords(0, 0)
        val coords2 = Z9Coords(10, 0) // Distance = 10
        val radius = 5.0
        
        assertFalse(coords1.isWithinRadius(coords2, radius))
    }

    @Test
    fun `test radius check at exact radius`() {
        val coords1 = Z9Coords(0, 0)
        val coords2 = Z9Coords(5, 0) // Distance = 5
        val radius = 5.0
        
        assertTrue(coords1.isWithinRadius(coords2, radius))
    }

    @Test
    fun `test interpolation at midpoint`() {
        val coords1 = Z9Coords(0, 0)
        val coords2 = Z9Coords(200, 400)
        
        val interpolated = coords1.interpolate(coords2, 0.5)
        
        assertEquals(100, interpolated.x)
        assertEquals(200, interpolated.y)
        assertTrue(abs(interpolated.precision - 0.7) < 0.2) // Should be between precisions
    }

    @Test
    fun `test interpolation at start`() {
        val coords1 = Z9Coords(100, 200)
        val coords2 = Z9Coords(300, 400)
        
        val interpolated = coords1.interpolate(coords2, 0.0)
        
        assertEquals(coords1, interpolated)
    }

    @Test
    fun `test interpolation at end`() {
        val coords1 = Z9Coords(100, 200)
        val coords2 = Z9Coords(300, 400)
        
        val interpolated = coords1.interpolate(coords2, 1.0)
        
        assertEquals(coords2, interpolated)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `test interpolation with negative factor`() {
        val coords1 = Z9Coords(0, 0)
        val coords2 = Z9Coords(100, 100)
        
        coords1.interpolate(coords2, -0.5)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `test interpolation with factor greater than 1`() {
        val coords1 = Z9Coords(0, 0)
        val coords2 = Z9Coords(100, 100)
        
        coords1.interpolate(coords2, 1.5)
    }

    @Test
    fun `test coordinate equality`() {
        val coords1 = Z9Coords(100, 200, 0.7)
        val coords2 = Z9Coords(100, 200, 0.7)
        
        assertEquals(coords1, coords2)
    }

    @Test
    fun `test coordinate inequality`() {
        val coords1 = Z9Coords(100, 200)
        val coords2 = Z9Coords(101, 200)
        
        assertNotEquals(coords1, coords2)
    }

    @Test
    fun `test coordinate equality with different precision within tolerance`() {
        val coords1 = Z9Coords(100, 200, 0.7)
        val coords2 = Z9Coords(100, 200, 0.701) // Very close precision
        
        assertEquals(coords1, coords2)
    }

    @Test
    fun `test coordinate hash code consistency`() {
        val coords1 = Z9Coords(100, 200, 0.7)
        val coords2 = Z9Coords(100, 200, 0.7)
        
        assertEquals(coords1.hashCode(), coords2.hashCode())
    }

    @Test
    fun `test toString representation`() {
        val coords = Z9Coords(123, 456, 0.8)
        val string = coords.toString()
        
        assertTrue(string.contains("123"))
        assertTrue(string.contains("456"))
        assertTrue(string.contains("precision="))
    }

    @Test
    fun `test fromPercentage with valid values`() {
        val screenWidth = 1000
        val screenHeight = 2000
        
        val coords = Z9Coords.fromPercentage(50.0, 30.0, screenWidth, screenHeight)
        
        assertEquals(499, coords.x) // 50% of 1000 - 1
        assertEquals(599, coords.y) // 30% of 2000 - 1
    }

    @Test
    fun `test fromPercentage at 0,0`() {
        val coords = Z9Coords.fromPercentage(0.0, 0.0, 1000, 2000)
        assertEquals(0, coords.x)
        assertEquals(0, coords.y)
    }

    @Test
    fun `test fromPercentage at 100,100`() {
        val coords = Z9Coords.fromPercentage(100.0, 100.0, 1000, 2000)
        assertEquals(999, coords.x)  // 100% of 1000 - 1
        assertEquals(1999, coords.y) // 100% of 2000 - 1
    }

    @Test(expected = IllegalArgumentException::class)
    fun `test fromPercentage with negative X`() {
        Z9Coords.fromPercentage(-10.0, 50.0, 1000, 2000)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `test fromPercentage with X over 100`() {
        Z9Coords.fromPercentage(150.0, 50.0, 1000, 2000)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `test fromPercentage with negative Y`() {
        Z9Coords.fromPercentage(50.0, -10.0, 1000, 2000)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `test fromPercentage with Y over 100`() {
        Z9Coords.fromPercentage(50.0, 150.0, 1000, 2000)
    }

    @Test
    fun `test parseCoordinateString with valid format`() {
        val coords = Z9Coords.parseCoordinateString("123,456")
        assertEquals(123, coords.x)
        assertEquals(456, coords.y)
    }

    @Test
    fun `test parseCoordinateString with spaces`() {
        val coords = Z9Coords.parseCoordinateString(" 123 , 456 ")
        assertEquals(123, coords.x)
        assertEquals(456, coords.y)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `test parseCoordinateString with invalid format`() {
        Z9Coords.parseCoordinateString("123")
    }

    @Test(expected = IllegalArgumentException::class)
    fun `test parseCoordinateString with too many parts`() {
        Z9Coords.parseCoordinateString("123,456,789")
    }

    @Test(expected = IllegalArgumentException::class)
    fun `test parseCoordinateString with non-numeric values`() {
        Z9Coords.parseCoordinateString("abc,def")
    }

    @Test
    fun `test areWithinScreen with valid coordinates`() {
        val isWithin = Z9Coords.areWithinScreen(500, 800, 1000, 2000)
        assertTrue(isWithin)
    }

    @Test
    fun `test areWithinScreen with coordinates at edge`() {
        val isWithin = Z9Coords.areWithinScreen(999, 1999, 1000, 2000)
        assertTrue(isWithin)
    }

    @Test
    fun `test areWithinScreen with coordinates out of bounds`() {
        val isWithin = Z9Coords.areWithinScreen(1000, 2000, 1000, 2000)
        assertFalse(isWithin)
    }

    @Test
    fun `test areWithinScreen with negative coordinates`() {
        val isWithin = Z9Coords.areWithinScreen(-1, 500, 1000, 2000)
        assertFalse(isWithin)
    }

    @Test
    fun `test coordinate precision calculation for small coordinates`() {
        val coords = Z9Coords(10, 20)
        assertTrue(coords.precision > 0.8) // High precision for small coordinates
    }

    @Test
    fun `test coordinate precision calculation for large coordinates`() {
        val coords = Z9Coords(10000, 15000)
        assertTrue(coords.precision < 0.6) // Lower precision for large coordinates
    }

    @Test
    fun `test coordinate precision calculation for zero coordinates`() {
        val coords = Z9Coords(0, 0)
        assertEquals(1.0, coords.precision, 0.001) // Maximum precision for zero
    }
}