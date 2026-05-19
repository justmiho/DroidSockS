package io.github.justmiho.droidsocks.socks5

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import io.github.justmiho.droidsocks.MainActivity
import io.github.justmiho.droidsocks.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class Socks5Service : Service() {

    private var server: Socks5Server? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var samplerJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopServer()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                Socks5Controller.publishStopped()
                return START_NOT_STICKY
            }
            else -> {
                val port = intent?.getIntExtra(EXTRA_PORT, DEFAULT_PORT) ?: DEFAULT_PORT
                val username = intent?.getStringExtra(EXTRA_USERNAME).orEmpty()
                val password = intent?.getStringExtra(EXTRA_PASSWORD).orEmpty()
                try {
                    stopServer()
                    val s = Socks5Server(port, username, password).also { it.start() }
                    server = s
                    startForeground(NOTIFICATION_ID, buildNotification(port))
                    Socks5Controller.publishRunning(port)
                    startSampler(s)
                } catch (e: Exception) {
                    // 启动失败：仍需履行 startForegroundService 契约，但立即清除通知再退出
                    startForeground(NOTIFICATION_ID, buildNotification(port))
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    Socks5Controller.publishError(e.message ?: "启动失败")
                    Socks5Controller.publishStopped()
                    stopSelf()
                }
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        stopServer()
        scope.cancel()
        Socks5Controller.publishStopped()
        super.onDestroy()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // 界面被关闭/划掉时保持服务在后台运行
        super.onTaskRemoved(rootIntent)
    }

    private fun stopServer() {
        samplerJob?.cancel()
        samplerJob = null
        server?.stop()
        server = null
    }

    private fun startSampler(server: Socks5Server) {
        samplerJob?.cancel()
        samplerJob = scope.launch {
            val historySize = Socks5Controller.HISTORY_SIZE
            val upHist = ArrayDeque<Long>(historySize).apply {
                repeat(historySize) { addLast(0L) }
            }
            val downHist = ArrayDeque<Long>(historySize).apply {
                repeat(historySize) { addLast(0L) }
            }
            var lastIn = server.bytesIn.get()
            var lastOut = server.bytesOut.get()
            var lastTick = System.nanoTime()
            // 推一帧 0 速率，UI 立即清零
            Socks5Controller.publishStats(
                Socks5Controller.Stats(
                    upBytes = lastOut,
                    downBytes = lastIn,
                    upSpeed = 0L,
                    downSpeed = 0L,
                    upHistory = upHist.toList(),
                    downHistory = downHist.toList(),
                ),
            )
            while (isActive) {
                delay(SAMPLE_INTERVAL_MS)
                val now = System.nanoTime()
                val curIn = server.bytesIn.get()
                val curOut = server.bytesOut.get()
                val elapsedSec = ((now - lastTick).coerceAtLeast(1) / 1_000_000_000.0)
                val upSpeed = ((curOut - lastOut).coerceAtLeast(0) / elapsedSec).toLong()
                val downSpeed = ((curIn - lastIn).coerceAtLeast(0) / elapsedSec).toLong()
                lastIn = curIn
                lastOut = curOut
                lastTick = now
                if (upHist.size >= historySize) upHist.removeFirst()
                if (downHist.size >= historySize) downHist.removeFirst()
                upHist.addLast(upSpeed)
                downHist.addLast(downSpeed)
                Socks5Controller.publishStats(
                    Socks5Controller.Stats(
                        upBytes = curOut,
                        downBytes = curIn,
                        upSpeed = upSpeed,
                        downSpeed = downSpeed,
                        upHistory = upHist.toList(),
                        downHistory = downHist.toList(),
                    ),
                )
            }
        }
    }

    private fun buildNotification(port: Int): Notification {
        ensureChannel()
        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = PendingIntent.getService(
            this, 1,
            Intent(this, Socks5Service::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("DroidSockS 正在运行")
            .setContentText("SOCKS5 监听 :$port")
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openIntent)
            .addAction(0, "停止", stopIntent)
            .build()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "SOCKS5 服务",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "前台运行的 SOCKS5 代理服务"
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val ACTION_START = "io.github.justmiho.droidsocks.action.START"
        const val ACTION_STOP = "io.github.justmiho.droidsocks.action.STOP"
        const val EXTRA_PORT = "port"
        const val EXTRA_USERNAME = "username"
        const val EXTRA_PASSWORD = "password"
        private const val DEFAULT_PORT = 1080
        private const val NOTIFICATION_ID = 0xD0C5
        private const val CHANNEL_ID = "socks5_service"
        private const val SAMPLE_INTERVAL_MS = 1000L
    }
}
