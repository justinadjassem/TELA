package com.tela.app

import android.content.Context
import com.tela.app.data.Preferences

/** [Preferences] dans les SharedPreferences de l'app. */
class AndroidPreferences(context: Context) : Preferences() {
    private val prefs = context.getSharedPreferences("tela", Context.MODE_PRIVATE)
    override fun read(key: String): String? = prefs.getString(key, null)
    override fun write(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }
}
