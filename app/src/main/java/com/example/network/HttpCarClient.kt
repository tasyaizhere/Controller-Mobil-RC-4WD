package com.example.network

import android.os.Handler
import android.os.Looper
import okhttp3.*
import java.io.IOException
import java.util.concurrent.TimeUnit

class HttpCarClient(
    private val onStateChanged: (State) -> Unit,
    private val onLogAdded: (String) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val client = OkHttpClient.Builder()
        .connectTimeout(1500, TimeUnit.MILLISECONDS)
        .writeTimeout(1500, TimeUnit.MILLISECONDS)
        .readTimeout(1500, TimeUnit.MILLISECONDS)
        .build()

    enum class State {
        IDLE,
        OK,
        ERROR
    }

    private fun postStateChanged(state: State) {
        mainHandler.post { onStateChanged(state) }
    }

    private fun postLogAdded(log: String) {
        mainHandler.post { onLogAdded(log) }
    }

    fun sendCommand(baseUrl: String, command: String) {
        // Ensure url has correct prefix
        var cleanUrl = baseUrl.trim()
        if (cleanUrl.isEmpty()) {
            postLogAdded("FAILED '$command': Empty target IP!")
            postStateChanged(State.ERROR)
            return
        }
        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
            cleanUrl = "http://$cleanUrl"
        }
        if (cleanUrl.endsWith("/")) {
            cleanUrl = cleanUrl.dropLast(1)
        }

        val requestUrl = "$cleanUrl/$command"
        try {
            val request = Request.Builder()
                .url(requestUrl)
                .build()

            client.newCall(request).enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    postStateChanged(State.ERROR)
                    postLogAdded("FAILED '$command': ${e.message}")
                }

                override fun onResponse(call: Call, response: Response) {
                    response.use {
                        if (response.isSuccessful) {
                            val body = response.body?.string() ?: ""
                            postStateChanged(State.OK)
                            postLogAdded("TX -> /$command SUCCESS | ESP32: $body")
                        } else {
                            postStateChanged(State.ERROR)
                            postLogAdded("TX -> /$command ERROR Code: ${response.code}")
                        }
                    }
                }
            })
        } catch (e: Exception) {
            postStateChanged(State.ERROR)
            postLogAdded("FAILED '$command': Invalid URL ($requestUrl)")
        }
    }

    fun testConnection(baseUrl: String) {
        var cleanUrl = baseUrl.trim()
        if (cleanUrl.isEmpty()) {
            postLogAdded("Ping failed: Host is empty!")
            postStateChanged(State.ERROR)
            return
        }
        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
            cleanUrl = "http://$cleanUrl"
        }
        
        postLogAdded("Testing ping to $cleanUrl...")
        
        try {
            val request = Request.Builder()
                .url(cleanUrl)
                .build()
                
            client.newCall(request).enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    postStateChanged(State.ERROR)
                    postLogAdded("Ping failed: ${e.message}")
                }

                override fun onResponse(call: Call, response: Response) {
                    response.use {
                        if (response.isSuccessful) {
                            postStateChanged(State.OK)
                            postLogAdded("Car Online: HTTP 200 OK")
                        } else {
                            postStateChanged(State.ERROR)
                            postLogAdded("Car warning code: ${response.code}")
                        }
                    }
                }
            })
        } catch (e: Exception) {
            postStateChanged(State.ERROR)
            postLogAdded("Ping failed: Invalid URL ($cleanUrl)")
        }
    }
}
