package com.tela.app.ios

import com.tela.app.data.Preferences
import platform.Foundation.NSUserDefaults

/** [Preferences] dans les UserDefaults de l'app iPhone. */
class IosPreferences : Preferences() {
    private val defaults = NSUserDefaults.standardUserDefaults
    override fun read(key: String): String? = defaults.stringForKey("tela.$key")
    override fun write(key: String, value: String) = defaults.setObject(value, "tela.$key")
}
