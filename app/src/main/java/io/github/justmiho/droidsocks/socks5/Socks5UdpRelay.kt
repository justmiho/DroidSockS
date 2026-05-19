package io.github.justmiho.droidsocks.socks5

import java.io.IOException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet6Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

class Socks5UdpRelay(
    private val bytesIn: AtomicLong,
    private val bytesOut: AtomicLong,
) {
    private val running = AtomicBoolean(false)
    private val clientSocket: DatagramSocket = DatagramSocket()
    private val outboundSocket: DatagramSocket = DatagramSocket()

    @Volatile
    private var clientAddr: InetSocketAddress? = null

    val boundPort: Int get() = clientSocket.localPort

    fun start() {
        if (!running.compareAndSet(false, true)) return
        Thread(::clientLoop, "Socks5-Udp-Client").apply { isDaemon = true; start() }
        Thread(::outboundLoop, "Socks5-Udp-Outbound").apply { isDaemon = true; start() }
    }

    fun stop() {
        if (!running.compareAndSet(true, false)) return
        try { clientSocket.close() } catch (_: Exception) {}
        try { outboundSocket.close() } catch (_: Exception) {}
    }

    private fun clientLoop() {
        val buf = ByteArray(BUFFER_SIZE)
        val packet = DatagramPacket(buf, buf.size)
        while (running.get()) {
            packet.length = buf.size
            try {
                clientSocket.receive(packet)
            } catch (_: IOException) {
                break
            }
            val from = InetSocketAddress(packet.address, packet.port)
            val current = clientAddr
            if (current == null) {
                clientAddr = from
            } else if (from != current) {
                continue
            }

            val data = packet.data
            val len = packet.length
            if (len < 4) continue
            // RSV(2) FRAG(1) ATYP(1)
            if (data[0] != 0.toByte() || data[1] != 0.toByte()) continue
            if (data[2] != 0.toByte()) continue // 不支持分片
            val atyp = data[3].toInt() and 0xFF
            var off = 4
            val dstAddr: InetAddress = when (atyp) {
                0x01 -> {
                    if (len < off + 4) continue
                    val a = ByteArray(4); System.arraycopy(data, off, a, 0, 4); off += 4
                    try { InetAddress.getByAddress(a) } catch (_: Exception) { continue }
                }
                0x03 -> {
                    if (len < off + 1) continue
                    val dlen = data[off].toInt() and 0xFF; off += 1
                    if (dlen == 0 || len < off + dlen) continue
                    val host = String(data, off, dlen, Charsets.US_ASCII); off += dlen
                    try { InetAddress.getByName(host) } catch (_: Exception) { continue }
                }
                0x04 -> {
                    if (len < off + 16) continue
                    val a = ByteArray(16); System.arraycopy(data, off, a, 0, 16); off += 16
                    try { InetAddress.getByAddress(a) } catch (_: Exception) { continue }
                }
                else -> continue
            }
            if (len < off + 2) continue
            val dstPort = ((data[off].toInt() and 0xFF) shl 8) or (data[off + 1].toInt() and 0xFF)
            off += 2

            val payloadLen = len - off
            if (payloadLen <= 0) continue

            try {
                outboundSocket.send(DatagramPacket(data, off, payloadLen, dstAddr, dstPort))
                bytesOut.addAndGet(payloadLen.toLong())
            } catch (_: IOException) {
                // 单包失败不影响关联
            }
        }
    }

    private fun outboundLoop() {
        val buf = ByteArray(BUFFER_SIZE)
        val packet = DatagramPacket(buf, buf.size)
        while (running.get()) {
            packet.length = buf.size
            try {
                outboundSocket.receive(packet)
            } catch (_: IOException) {
                break
            }
            val client = clientAddr ?: continue
            val srcAddr = packet.address
            val srcPort = packet.port
            val payloadLen = packet.length

            val addrBytes = srcAddr.address
            val atyp: Byte = if (srcAddr is Inet6Address) 0x04 else 0x01
            val headerLen = 4 + addrBytes.size + 2
            val out = ByteArray(headerLen + payloadLen)
            out[0] = 0; out[1] = 0; out[2] = 0; out[3] = atyp
            System.arraycopy(addrBytes, 0, out, 4, addrBytes.size)
            out[4 + addrBytes.size] = ((srcPort ushr 8) and 0xFF).toByte()
            out[4 + addrBytes.size + 1] = (srcPort and 0xFF).toByte()
            System.arraycopy(packet.data, 0, out, headerLen, payloadLen)

            try {
                clientSocket.send(DatagramPacket(out, out.size, client.address, client.port))
                bytesIn.addAndGet(payloadLen.toLong())
            } catch (_: IOException) {
                // 单包失败不影响关联
            }
        }
    }

    companion object {
        private const val BUFFER_SIZE = 65535
    }
}
