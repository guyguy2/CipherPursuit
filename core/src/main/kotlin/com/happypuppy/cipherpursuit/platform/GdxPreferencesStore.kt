package com.happypuppy.cipherpursuit.platform

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Preferences
import com.happypuppy.cipherpursuit.sim.PreferencesStore

class GdxPreferencesStore(prefName: String = "cipher_pursuit_prefs") : PreferencesStore {
    private val prefs: Preferences = Gdx.app.getPreferences(prefName)

    override fun getString(key: String, defaultValue: String): String = prefs.getString(key, defaultValue)
    override fun putString(key: String, value: String) { prefs.putString(key, value) }
    override fun getInt(key: String, defaultValue: Int): Int = prefs.getInteger(key, defaultValue)
    override fun putInt(key: String, value: Int) { prefs.putInteger(key, value) }
    override fun getFloat(key: String, defaultValue: Float): Float = prefs.getFloat(key, defaultValue)
    override fun putFloat(key: String, value: Float) { prefs.putFloat(key, value) }
    override fun getBoolean(key: String, defaultValue: Boolean): Boolean = prefs.getBoolean(key, defaultValue)
    override fun putBoolean(key: String, value: Boolean) { prefs.putBoolean(key, value) }
    override fun flush() { prefs.flush() }
}
