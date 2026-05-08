package com.mirofish.app

import android.app.Application
import android.content.Context
import com.chaquo.python.android.AndroidPlatform
import com.chaquo.python.Python

class MiroFishApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        // Pre-load API keys from SharedPreferences into environment variables
        // so they are visible to the embedded Python process before Flask starts.
        val prefs = getSharedPreferences("mirofish_prefs", Context.MODE_PRIVATE)
        mapOf(
            "LLM_API_KEY"    to prefs.getString("LLM_API_KEY", ""),
            "LLM_BASE_URL"   to prefs.getString("LLM_BASE_URL", "https://api.openai.com/v1"),
            "LLM_MODEL_NAME" to prefs.getString("LLM_MODEL_NAME", "gpt-4o-mini"),
            "ZEP_API_KEY"    to prefs.getString("ZEP_API_KEY", ""),
        ).forEach { (key, value) ->
            if (!value.isNullOrBlank()) {
                // os.environ in Python reads from the JVM's System.getenv() on Android
                // via Chaquopy — set both to be safe.
                System.setProperty(key, value)
            }
        }

        // Initialise Chaquopy early so Python.getInstance() is available
        // before the first Activity starts.
        if (!Python.isStarted()) {
            Python.start(AndroidPlatform(this))
        }
    }
}
