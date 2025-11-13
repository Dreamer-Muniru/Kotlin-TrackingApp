package com.example.pin_tracker.services

import android.content.Context
import android.content.SharedPreferences
import com.example.pin_tracker.data.model.User
import com.google.gson.Gson

/**
 * Service for managing user data in local storage
 * Similar to AsyncStorage in React Native
 */
object UserService {
    private const val PREFS_NAME = "tracker_pin_prefs"
    private const val KEY_USER = "current_user"
    private const val KEY_USER_ID = "user_id"
    private const val KEY_PHONE_NUMBER = "phone_number"
    
    private val gson = Gson()
    
    /**
     * Get SharedPreferences instance
     */
    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    
    /**
     * Save current user to local storage
     */
    fun saveUser(context: Context, user: User) {
        val prefs = getPrefs(context)
        val userJson = gson.toJson(user)
        prefs.edit()
            .putString(KEY_USER, userJson)
            .putString(KEY_USER_ID, user.id)
            .putString(KEY_PHONE_NUMBER, user.phoneNumber)
            .apply()
    }
    
    /**
     * Get current user from local storage
     */
    fun getCurrentUser(context: Context): User? {
        val prefs = getPrefs(context)
        val userJson = prefs.getString(KEY_USER, null)
        return if (userJson != null) {
            try {
                gson.fromJson(userJson, User::class.java)
            } catch (e: Exception) {
                null
            }
        } else {
            null
        }
    }
    
    /**
     * Get user ID from local storage
     */
    fun getUserId(context: Context): String? {
        val prefs = getPrefs(context)
        return prefs.getString(KEY_USER_ID, null)
    }
    
    /**
     * Get phone number from local storage
     */
    fun getPhoneNumber(context: Context): String? {
        val prefs = getPrefs(context)
        return prefs.getString(KEY_PHONE_NUMBER, null)
    }
    
    /**
     * Clear user data from local storage
     */
    fun clearUser(context: Context) {
        val prefs = getPrefs(context)
        prefs.edit()
            .remove(KEY_USER)
            .remove(KEY_USER_ID)
            .remove(KEY_PHONE_NUMBER)
            .apply()
    }
    
    /**
     * Check if user is logged in
     */
    fun isUserLoggedIn(context: Context): Boolean {
        return getCurrentUser(context) != null
    }
}

