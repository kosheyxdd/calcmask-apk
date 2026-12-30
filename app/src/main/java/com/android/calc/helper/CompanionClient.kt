package com.android.calc.helper

import android.net.LocalSocket
import android.net.LocalSocketAddress
import android.util.Log

object CompanionClient {
    private const val SOCK_PATH = "/data/local/tmp/calcmask.sock"
    private const val TAG = "CalcMaskClient"

    fun sendConfig(json: String): Boolean {
        return try {
            val sock = LocalSocket()
            sock.connect(LocalSocketAddress(SOCK_PATH, LocalSocketAddress.Namespace.FILESYSTEM))
            sock.outputStream.write(json.toByteArray())
            sock.outputStream.flush()
            sock.close()
            true
        } catch (e: Exception) {
            Log.e(TAG, "sendConfig failed", e)
            false
        }
    }
}
