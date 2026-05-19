package io.github.justmiho.droidsocks.socks5

import android.content.Context
import android.content.Intent
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object Socks5Controller {

    const val HISTORY_SIZE = 30

    data class State(val running: Boolean = false, val port: Int = 0)

    data class Stats(
        val upBytes: Long = 0L,
        val downBytes: Long = 0L,
        val upSpeed: Long = 0L,
        val downSpeed: Long = 0L,
        val upHistory: List<Long> = List(HISTORY_SIZE) { 0L },
        val downHistory: List<Long> = List(HISTORY_SIZE) { 0L },
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private val _stats = MutableStateFlow(Stats())
    val stats: StateFlow<Stats> = _stats.asStateFlow()

    private val _errors = MutableStateFlow<String?>(null)
    val errors: StateFlow<String?> = _errors.asStateFlow()

    fun start(context: Context, port: Int, username: String, password: String) {
        val intent = Intent(context, Socks5Service::class.java)
            .setAction(Socks5Service.ACTION_START)
            .putExtra(Socks5Service.EXTRA_PORT, port)
            .putExtra(Socks5Service.EXTRA_USERNAME, username)
            .putExtra(Socks5Service.EXTRA_PASSWORD, password)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
    }

    fun stop(context: Context) {
        val intent = Intent(context, Socks5Service::class.java)
            .setAction(Socks5Service.ACTION_STOP)
        context.startService(intent)
    }

    fun consumeError() { _errors.value = null }

    internal fun publishRunning(port: Int) {
        _state.value = State(running = true, port = port)
    }

    internal fun publishStopped() {
        _state.value = State(running = false, port = 0)
        _stats.value = Stats()
    }

    internal fun publishStats(stats: Stats) {
        _stats.value = stats
    }

    internal fun publishError(message: String) {
        _errors.value = message
    }
}
