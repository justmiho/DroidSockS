package io.github.justmiho.droidsocks.socks5

import io.github.justmiho.droidsocks.net.getLocalIpv4Address
import java.net.URLEncoder

object Socks5Link {

    fun build(
        port: Int,
        username: String,
        password: String,
        host: String? = null,
    ): String {
        val finalHost = host?.takeIf { it.isNotEmpty() } ?: getLocalIpv4Address() ?: "127.0.0.1"
        val credentials = if (username.isNotEmpty() && password.isNotEmpty()) {
            "${encode(username)}:${encode(password)}@"
        } else {
            ""
        }
        return "socks5://$credentials$finalHost:$port"
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")
}
