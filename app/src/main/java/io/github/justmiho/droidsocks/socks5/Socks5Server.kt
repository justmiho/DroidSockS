package io.github.justmiho.droidsocks.socks5

import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

class Socks5Server(
    private val port: Int,
    username: String,
    password: String,
) {
    private val username: String = username
    private val password: String = password
    private val authRequired: Boolean = username.isNotEmpty() && password.isNotEmpty()

    private val running = AtomicBoolean(false)
    private var serverSocket: ServerSocket? = null
    private val executor = Executors.newCachedThreadPool { r ->
        Thread(r, "Socks5-Worker").apply { isDaemon = true }
    }
    private lateinit var acceptThread: Thread

    val bytesIn = AtomicLong(0)
    val bytesOut = AtomicLong(0)

    @Throws(IOException::class)
    fun start() {
        if (!running.compareAndSet(false, true)) return
        serverSocket = ServerSocket().apply {
            reuseAddress = true
            bind(InetSocketAddress(port))
        }
        acceptThread = Thread(::acceptLoop, "Socks5-Accept").apply {
            isDaemon = true
            start()
        }
    }

    fun stop() {
        if (!running.compareAndSet(true, false)) return
        try { serverSocket?.close() } catch (_: IOException) {}
        executor.shutdownNow()
    }

    private fun acceptLoop() {
        val ss = serverSocket ?: return
        while (running.get()) {
            val client = try {
                ss.accept()
            } catch (_: IOException) {
                break
            }
            executor.execute { handleClient(client) }
        }
    }

    private fun handleClient(client: Socket) {
        try {
            client.tcpNoDelay = true
            val input = client.getInputStream()
            val output = client.getOutputStream()

            if (!negotiateMethod(input, output)) {
                closeQuietly(client); return
            }
            val remote = handleRequest(input, output)
            if (remote == null) {
                closeQuietly(client); return
            }
            relay(client, remote)
        } catch (_: IOException) {
            closeQuietly(client)
        }
    }

    private fun negotiateMethod(input: InputStream, output: OutputStream): Boolean {
        if (input.read() != 0x05) return false
        val nmethods = input.read()
        if (nmethods <= 0) return false
        val methods = ByteArray(nmethods)
        readFully(input, methods)

        val chosen: Int = if (authRequired) {
            if (methods.any { it.toInt() and 0xFF == 0x02 }) 0x02 else 0xFF
        } else {
            if (methods.any { it.toInt() and 0xFF == 0x00 }) 0x00 else 0xFF
        }
        output.write(byteArrayOf(0x05, chosen.toByte()))
        if (chosen == 0xFF) return false
        if (chosen == 0x02 && !doUserPassAuth(input, output)) return false
        return true
    }

    private fun doUserPassAuth(input: InputStream, output: OutputStream): Boolean {
        if (input.read() != 0x01) return false
        val ulen = input.read()
        if (ulen < 0) return false
        val u = ByteArray(ulen); readFully(input, u)
        val plen = input.read()
        if (plen < 0) return false
        val p = ByteArray(plen); readFully(input, p)
        val ok = String(u, Charsets.US_ASCII) == username &&
            String(p, Charsets.US_ASCII) == password
        output.write(byteArrayOf(0x01, if (ok) 0x00 else 0x01))
        return ok
    }

    private fun handleRequest(input: InputStream, output: OutputStream): Socket? {
        if (input.read() != 0x05) return null
        val cmd = input.read()
        input.read() // RSV
        val atyp = input.read()
        val host: String = when (atyp) {
            0x01 -> {
                val a = ByteArray(4); readFully(input, a)
                InetAddress.getByAddress(a).hostAddress ?: return reply(output, 0x01, null)
            }
            0x03 -> {
                val len = input.read(); if (len <= 0) return reply(output, 0x01, null)
                val a = ByteArray(len); readFully(input, a)
                String(a, Charsets.US_ASCII)
            }
            0x04 -> {
                val a = ByteArray(16); readFully(input, a)
                InetAddress.getByAddress(a).hostAddress ?: return reply(output, 0x01, null)
            }
            else -> return reply(output, 0x08, null)
        }
        val p1 = input.read(); val p2 = input.read()
        if (p1 < 0 || p2 < 0) return null
        val dstPort = ((p1 and 0xFF) shl 8) or (p2 and 0xFF)

        if (cmd != 0x01) return reply(output, 0x07, null)

        val remote = try {
            Socket().apply {
                tcpNoDelay = true
                connect(InetSocketAddress(host, dstPort), CONNECT_TIMEOUT_MS)
            }
        } catch (_: IOException) {
            return reply(output, 0x05, null)
        }
        reply(output, 0x00, null)
        return remote
    }

    private fun reply(output: OutputStream, rep: Int, ignored: Any?): Socket? {
        // VER REP RSV ATYP=IPv4 BND.ADDR(4)=0.0.0.0 BND.PORT(2)=0
        output.write(byteArrayOf(0x05, rep.toByte(), 0x00, 0x01, 0, 0, 0, 0, 0, 0))
        output.flush()
        return null
    }

    private fun relay(a: Socket, b: Socket) {
        val t = Thread({
            try { pipe(a.getInputStream(), b.getOutputStream(), bytesOut) } catch (_: IOException) {}
            try { b.shutdownOutput() } catch (_: IOException) {}
        }, "Socks5-Pipe").apply { isDaemon = true; start() }
        try { pipe(b.getInputStream(), a.getOutputStream(), bytesIn) } catch (_: IOException) {}
        try { a.shutdownOutput() } catch (_: IOException) {}
        try { t.join(1000) } catch (_: InterruptedException) {}
        closeQuietly(a); closeQuietly(b)
    }

    private fun pipe(input: InputStream, output: OutputStream, counter: AtomicLong) {
        val buf = ByteArray(BUFFER_SIZE)
        while (true) {
            val n = input.read(buf)
            if (n < 0) break
            output.write(buf, 0, n)
            output.flush()
            counter.addAndGet(n.toLong())
        }
    }

    private fun readFully(input: InputStream, buf: ByteArray) {
        var off = 0
        while (off < buf.size) {
            val n = input.read(buf, off, buf.size - off)
            if (n < 0) throw IOException("Unexpected EOF")
            off += n
        }
    }

    private fun closeQuietly(s: Socket) {
        try { s.close() } catch (_: IOException) {}
    }

    companion object {
        private const val BUFFER_SIZE = 8 * 1024
        private const val CONNECT_TIMEOUT_MS = 10_000
    }
}
