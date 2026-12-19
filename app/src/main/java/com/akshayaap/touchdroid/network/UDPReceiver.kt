package com.akshayaap.touchdroid.network

import com.akshayaap.touchdroid.util.Server
import java.io.Closeable
import java.io.IOException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import kotlin.concurrent.thread

class UDPReceiver(port: Int) : Closeable {
    private val socket = DatagramSocket(port)

    fun listen(onServer: (Server) -> Unit, onError: (IOException) -> Unit) {
        thread(name = "Device discovery") {
            val seen = mutableSetOf<InetAddress>()
            val packet = DatagramPacket(ByteArray(4), 4)
            try {
                while (!socket.isClosed) {
                    packet.length = 4
                    socket.receive(packet)
                    val address = packet.address
                    if (seen.add(address)) {
                        onServer(Server(address, address.hostName))
                    }
                }
            } catch (error: IOException) {
                if (!socket.isClosed) onError(error)
            }
        }
    }

    // Closing the socket also unblocks receive().
    override fun close() = socket.close()
}
