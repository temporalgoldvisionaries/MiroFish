package com.mirofish.app.python

import android.content.Context
import android.util.Log
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val TAG = "PythonServerManager"

sealed class ServerState {
    object Idle : ServerState()
    object Starting : ServerState()
    object Ready : ServerState()
    data class Failed(val reason: String) : ServerState()
}

object PythonServerManager {

    private var state: ServerState = ServerState.Idle

    fun isReady() = state == ServerState.Ready

    suspend fun start(context: Context): ServerState = withContext(Dispatchers.IO) {
        if (state == ServerState.Ready) return@withContext state

        state = ServerState.Starting
        Log.i(TAG, "Initialising Chaquopy Python runtime…")

        try {
            if (!Python.isStarted()) {
                Python.start(AndroidPlatform(context))
            }
            val py = Python.getInstance()

            // Pass the app's files directory so Flask writes uploads there
            val filesDir = context.filesDir.absolutePath
            Log.i(TAG, "Files dir: $filesDir")

            val entry = py.getModule("server_entry")
            entry.callAttr("start", filesDir)

            state = ServerState.Ready
            Log.i(TAG, "Flask server ready on http://127.0.0.1:5001")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start Python server", e)
            state = ServerState.Failed(e.message ?: "Unknown error")
        }

        state
    }

    fun stop() {
        if (state != ServerState.Ready) return
        try {
            val py = Python.getInstance()
            py.getModule("server_entry").callAttr("stop")
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping server", e)
        } finally {
            state = ServerState.Idle
        }
    }
}
