package io.github.justmiho.droidsocks.socks5

import android.content.Context

data class Socks5Profile(
    val port: Int,
    val username: String,
    val password: String,
)

object Socks5ProfileStore {
    const val PREFS_NAME = "socks5_profile"
    const val KEY_PORT = "port"
    const val KEY_USERNAME = "username"
    const val KEY_PASSWORD = "password"
    const val DEFAULT_PORT = 1080

    fun load(context: Context): Socks5Profile {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val portStr = prefs.getString(KEY_PORT, null)
        val port = portStr?.toIntOrNull()?.takeIf { it in 1..65535 } ?: DEFAULT_PORT
        return Socks5Profile(
            port = port,
            username = prefs.getString(KEY_USERNAME, "").orEmpty(),
            password = prefs.getString(KEY_PASSWORD, "").orEmpty(),
        )
    }
}
