package com.akshayaap.touchdroid.abstractfactory

import com.akshayaap.touchdroid.config.Config
import com.akshayaap.touchdroid.debug.DebugDatabase
import com.akshayaap.touchdroid.io.KeyMap
import com.akshayaap.touchdroid.network.UDPSender
import com.akshayaap.touchdroid.util.Server
import com.akshayaap.touchdroid.util.logger.LoggMessage
import com.akshayaap.touchdroid.util.logger.Logger
import java.net.SocketException

class GlobalFactory private constructor() {

    // Factory members
    var messageSender: UDPSender? = null
        private set

    var connectedServer: Server? = null
        private set

    val keyMap: KeyMap = KeyMap()

    // utils
    val dd: DebugDatabase = DebugDatabase()
    val logger: Logger = object : Logger {
        override fun log(message: LoggMessage) {
            dd.addMessage(message)
        }

        override fun log(tag: String, message: String) {
            val msg = LoggMessage(tag, message)
            dd.addMessage(msg)
        }
    }

    fun connect(server: Server): Boolean {
        messageSender?.close()
        messageSender = try {
            UDPSender(server.ip, Config.SERVER_PORT)
        } catch (e: SocketException) {
            logger.log("networkerr", "Failed to Create messageSender: ${e.message}")
            null
        }
        connectedServer = server.takeIf { messageSender != null }
        return connectedServer != null
    }

    companion object {
        private val instance: GlobalFactory = GlobalFactory()

        @JvmStatic
        fun getFactory(): GlobalFactory {
            return instance
        }
    }
}
