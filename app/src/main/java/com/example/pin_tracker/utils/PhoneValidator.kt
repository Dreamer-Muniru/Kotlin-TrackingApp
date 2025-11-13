package com.example.pin_tracker.utils

/**
 * Utility class for phone number validation and normalization
 * Supports Ghana phone number formats:
 * - +233XXXXXXXXX (with country code and +)
 * - 233XXXXXXXXX (with country code, no +)
 * - 0XXXXXXXXX (local format with leading 0)
 */
object PhoneValidator {
    private const val GHANA_COUNTRY_CODE = "233"
    private const val MIN_PHONE_LENGTH = 9
    private const val MAX_PHONE_LENGTH = 9

    /**
     * Validates if the phone number matches one of the supported formats
     * @param phoneNumber The phone number to validate
     * @return true if valid, false otherwise
     */
    fun isValid(phoneNumber: String): Boolean {
        val cleaned = phoneNumber.trim()
        if (cleaned.isEmpty()) return false

        return when {
            // Format: +233XXXXXXXXX (12-13 characters total)
            cleaned.startsWith("+233") -> {
                val digits = cleaned.substring(4).filter { it.isDigit() }
                digits.length == MAX_PHONE_LENGTH && digits.all { it.isDigit() }
            }
            // Format: 233XXXXXXXXX (12 characters total)
            cleaned.startsWith("233") && cleaned.length == 12 -> {
                val digits = cleaned.substring(3).filter { it.isDigit() }
                digits.length == MAX_PHONE_LENGTH && digits.all { it.isDigit() }
            }
            // Format: 0XXXXXXXXX (10 characters total)
            cleaned.startsWith("0") && cleaned.length == 10 -> {
                val digits = cleaned.substring(1).filter { it.isDigit() }
                digits.length == MAX_PHONE_LENGTH && digits.all { it.isDigit() }
            }
            else -> false
        }
    }

    /**
     * Normalizes phone number to standard format: +233XXXXXXXXX
     * @param phoneNumber The phone number to normalize
     * @return Normalized phone number or empty string if invalid
     */
    fun normalize(phoneNumber: String): String {
        val cleaned = phoneNumber.trim().filter { it.isDigit() || it == '+' }
        if (cleaned.isEmpty()) return ""

        return when {
            // Already in +233 format
            cleaned.startsWith("+233") -> {
                val digits = cleaned.substring(4).filter { it.isDigit() }
                if (digits.length == MAX_PHONE_LENGTH) "+233$digits" else ""
            }
            // 233 format (without +)
            cleaned.startsWith("233") && cleaned.length == 12 -> {
                val digits = cleaned.substring(3).filter { it.isDigit() }
                if (digits.length == MAX_PHONE_LENGTH) "+233$digits" else ""
            }
            // 0 format (local)
            cleaned.startsWith("0") && cleaned.length == 10 -> {
                val digits = cleaned.substring(1).filter { it.isDigit() }
                if (digits.length == MAX_PHONE_LENGTH) "+233$digits" else ""
            }
            // Just 9 digits (assume local format without leading 0)
            cleaned.length == 9 && cleaned.all { it.isDigit() } -> {
                "+233$cleaned"
            }
            else -> ""
        }
    }

    /**
     * Formats phone number for display
     * @param phoneNumber The phone number to format
     * @return Formatted phone number (e.g., +233 XX XXX XXXX)
     */
    fun formatForDisplay(phoneNumber: String): String {
        val normalized = normalize(phoneNumber)
        if (normalized.isEmpty()) return phoneNumber

        val digits = normalized.substring(4) // Remove +233
        return if (digits.length == 9) {
            "+233 ${digits.substring(0, 2)} ${digits.substring(2, 5)} ${digits.substring(5)}"
        } else {
            normalized
        }
    }
}

