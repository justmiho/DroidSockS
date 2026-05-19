package io.github.justmiho.droidsocks.net

import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class IpInfo(val ip: String, val countryCode: String)

private const val TAG = "IpInfoFetcher"
private const val UA =
    "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

private data class Source(
    val url: String,
    val parse: (JSONObject) -> IpInfo,
)

private val sources = listOf(
    Source("https://ipwho.is") { j ->
        IpInfo(j.getString("ip"), j.getString("country_code"))
    },
    Source("https://api.myip.com") { j ->
        IpInfo(j.getString("ip"), j.getString("cc"))
    },
    Source("https://ipapi.co/json") { j ->
        IpInfo(j.getString("ip"), j.getString("country_code"))
    },
    Source("https://ident.me/json") { j ->
        IpInfo(j.getString("ip"), j.getString("cc"))
    },
    Source("http://ip-api.com/json") { j ->
        IpInfo(j.getString("query"), j.getString("countryCode"))
    },
    Source("https://api.ip.sb/geoip") { j ->
        IpInfo(j.getString("ip"), j.getString("country_code"))
    },
    Source("https://ipinfo.io/json") { j ->
        IpInfo(j.getString("ip"), j.getString("country"))
    },
)

private fun fetchOnce(url: String): JSONObject? {
    val conn = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 8000
        readTimeout = 8000
        instanceFollowRedirects = true
        setRequestProperty("User-Agent", UA)
        setRequestProperty("Accept", "application/json")
    }
    try {
        if (conn.responseCode != 200) return null
        val body = conn.inputStream.bufferedReader().use { it.readText() }
        return JSONObject(body)
    } finally {
        conn.disconnect()
    }
}

suspend fun fetchPublicIpInfo(timeoutMs: Long = 10_000L): IpInfo? = withContext(Dispatchers.IO) {
    withTimeoutOrNull(timeoutMs) {
        val winner = CompletableDeferred<IpInfo?>()
        val supervisor = SupervisorJob(coroutineContext[kotlinx.coroutines.Job])
        val scope = CoroutineScope(coroutineContext + supervisor)
        val lock = Any()
        var remaining = sources.size
        sources.forEach { src ->
            scope.launch {
                val info = try {
                    val json = fetchOnce(src.url)
                    if (json != null) src.parse(json) else null
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.d(TAG, "miss ${src.url}: ${e.message}")
                    null
                }
                if (info != null) {
                    Log.d(TAG, "hit ${src.url} -> $info")
                    winner.complete(info)
                } else {
                    synchronized(lock) {
                        remaining--
                        if (remaining == 0) winner.complete(null)
                    }
                }
            }
        }
        try {
            winner.await()
        } finally {
            supervisor.cancel()
        }
    }
}
