package io.github.justmiho.droidsocks.net

import android.util.Log
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.Collections

private const val TAG = "LocalIp"

private fun interfacePriority(name: String): Int {
    val n = name.lowercase()
    return when {
        n.startsWith("wlan") || n.startsWith("wifi") -> 0
        n.startsWith("eth") -> 1
        n.startsWith("rmnet") || n.startsWith("ccmni") || n.startsWith("pdp") -> 5
        n.startsWith("tun") || n.startsWith("tap") || n.startsWith("ppp") -> 8
        n.startsWith("docker") || n.startsWith("veth") || n.startsWith("br-") -> 9
        else -> 6
    }
}

fun getLocalIpv4Address(): String? {
    val interfaces = try {
        NetworkInterface.getNetworkInterfaces() ?: return null
    } catch (e: Exception) {
        Log.w(TAG, "getNetworkInterfaces failed", e)
        return null
    }

    val candidates = mutableListOf<Triple<Int, String, Boolean>>()
    for (nif in Collections.list(interfaces)) {
        val name = runCatching { nif.name }.getOrDefault("?")
        val up = runCatching { nif.isUp }.getOrDefault(false)
        val loopback = runCatching { nif.isLoopback }.getOrDefault(true)
        val virtual = runCatching { nif.isVirtual }.getOrDefault(false)
        val p2p = runCatching { nif.isPointToPoint }.getOrDefault(false)
        if (!up || loopback) continue

        val priority = interfacePriority(name) + if (virtual || p2p) 10 else 0
        for (addr in Collections.list(nif.inetAddresses)) {
            if (addr !is Inet4Address) continue
            if (addr.isLoopbackAddress) continue
            val host = addr.hostAddress ?: continue
            candidates.add(Triple(priority, host, addr.isLinkLocalAddress))
        }
    }

    return candidates
        .sortedWith(compareBy({ it.third }, { it.first }))
        .firstOrNull()
        ?.second
}
