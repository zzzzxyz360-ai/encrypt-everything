package com.jarvis.app.coords

import android.util.Log
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Z9Coords - Advanced coordinate system for Android UI interactions
 */
class Z9Coords {
    private val _x: Int
    private val _y: Int
    private val _precision: Double

    constructor(x: Int, y: Int) {
        validateCoordinates(x, y)
        this._x = x
        this._y = y
        this._precision = calculatePrecision()
    }

    constructor(x: Int, y: Int, precision: Double) {
        validateCoordinates(x, y)
        validatePrecision(precision)
        this._x = x
        this._y = y
        this._precision = precision
    }

    private fun validateCoordinates(x: Int, y: Int) {
        if (x < 0 || y < 0) {
            throw IllegalArgumentException("Coordinates must be non-negative: ($x, $y)")
        }
        if (x > MAX_COORDINATE_VALUE || y > MAX_COORDINATE_VALUE) {
            throw IllegalArgumentException("Coordinates exceed maximum value: ($x, $y) > $MAX_COORDINATE_VALUE")
        }
    }

    private fun validatePrecision(precision: Double) {
        if (precision <= 0.0 || precision > 1.0) {
            throw IllegalArgumentException("Precision must be between 0 and 1: $precision")
        }
    }

    private fun calculatePrecision(): Double {
        // Calculate precision based on coordinate values
        val magnitude = max(abs(_x), abs(_y))
        return when {
            magnitude == 0 -> 1.0
            magnitude < 100 -> 0.9
            magnitude < 1000 -> 0.7
            magnitude < 5000 -> 0.5
            else -> 0.3
        }
    }

    val x: Int get() = _x
    val y: Int get() = _y
    val precision: Double get() = _precision

    /**
     * Calculate distance to another coordinate
     */
    fun distanceTo(other: Z9Coords): Double {
        val dx = _x - other._x
        val dy = _y - other._y
        return kotlin.math.sqrt((dx * dx + dy * dy).toDouble())
    }

    /**
     * Normalize coordinates to screen bounds
     */
    fun normalizeToScreen(width: Int, height: Int): Z9Coords {
        if (width <= 0 || height <= 0) {
            throw IllegalArgumentException("Screen dimensions must be positive: ${width}x$height")
        }

        val normalizedX = min(_x, width - 1)
        val normalizedY = min(_y, height - 1)

        return Z9Coords(normalizedX, normalizedY, _precision)
    }

    /**
     * Apply offset to coordinates
     */
    fun offset(dx: Int, dy: Int): Z9Coords {
        val newX = _x + dx
        val newY = _y + dy

        if (newX < 0 || newY < 0) {
            throw IllegalArgumentException("Offset would result in negative coordinates: ($newX, $newY)")
        }

        return Z9Coords(newX, newY, _precision)
    }

    /**
     * Calculate bounding box with another coordinate
     */
    fun boundingBoxWith(other: Z9Coords): BoundingBox {
        val left = min(_x, other._x)
        val top = min(_y, other._y)
        val right = max(_x, other._x)
        val bottom = max(_y, other._y)

        return BoundingBox(left, top, right, bottom)
    }

    /**
     * Check if this coordinate is within a radius of another
     */
    fun isWithinRadius(other: Z9Coords, radius: Double): Boolean {
        return distanceTo(other) <= radius
    }

    /**
     * Interpolate between this coordinate and another
     */
    fun interpolate(other: Z9Coords, factor: Double): Z9Coords {
        if (factor < 0.0 || factor > 1.0) {
            throw IllegalArgumentException("Interpolation factor must be between 0 and 1: $factor")
        }

        val x = (_x + (other._x - _x) * factor).toInt()
        val y = (_y + (other._y - _y) * factor).toInt()
        val precision = (_precision + (other._precision - _precision) * factor)

        return Z9Coords(x, y, precision)
    }

    /**
     * Convert to string representation
     */
    override fun toString(): String = "Z9Coords($_x, $_y, precision=$_precision)"

    /**
     * Check equality
     */
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as Z9Coords

        return _x == other._x && _y == other._y && abs(_precision - other._precision) < 0.001
    }

    /**
     * Generate hash code
     */
    override fun hashCode(): Int {
        var result = _x
        result = 31 * result + _y
        result = 31 * result + _precision.hashCode()
        return result
    }

    companion object {
        const val MAX_COORDINATE_VALUE = 32767
        const val MIN_COORDINATE_VALUE = 0

        /**
         * Create coordinate from percentage values
         */
        fun fromPercentage(percentageX: Double, percentageY: Double, screenWidth: Int, screenHeight: Int): Z9Coords {
            require(percentageX in 0.0..100.0) { "Percentage X must be between 0 and 100: $percentageX" }
            require(percentageY in 0.0..100.0) { "Percentage Y must be between 0 and 100: $percentageY" }

            val x = ((percentageX / 100.0) * (screenWidth - 1)).toInt()
            val y = ((percentageY / 100.0) * (screenHeight - 1)).toInt()

            return Z9Coords(x, y)
        }

        /**
         * Parse coordinate from string format "x,y"
         */
        fun parseCoordinateString(coordinateString: String): Z9Coords {
            val parts = coordinateString.split(",")
            require(parts.size == 2) { "Coordinate string must be in format 'x,y': $coordinateString" }

            val x = parts[0].trim().toIntOrNull()
            val y = parts[1].trim().toIntOrNull()

            require(x != null && y != null) { "Invalid coordinate values: $coordinateString" }

            return Z9Coords(x, y)
        }

        /**
         * Validate if coordinates are within screen bounds
         */
 fun areWithinScreen(x: Int, y: Int, screenWidth: Int, screenHeight: Int): Boolean {
            return x in 0 until screenWidth && y in 0 until screenHeight
        }
    }
}

/**
 * Bounding box for coordinate operations
 */
data class BoundingBox(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
) {
    val width: Int get() = right - left + 1
    val height: Int get() = bottom - top + 1
    val center: Z9Coords get() = Z9Coords(left + width / 2, top + height / 2)

    /**
     * Check if a coordinate is inside this bounding box
     */
    fun contains(coordinate: Z9Coords): Boolean {
        return coordinate.x in left..right && coordinate.y in top..bottom
    }

    /**
     * Check if this bounding box intersects with another
     */
    fun intersectsWith(other: BoundingBox): Boolean {
        return !(right < other.left || left > other.right || bottom < other.top || top > other.bottom)
    }

    override fun toString(): String = "BoundingBox($left, $top, $right, $bottom)"
}