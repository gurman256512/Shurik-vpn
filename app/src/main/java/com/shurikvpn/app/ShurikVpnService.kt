package com.shurikvpn.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.IBinder
import android.util.Log
import io.nekohasekai.libbox.CommandServer
import io.nekohasekai.libbox.CommandServerHandler
import io.nekohasekai.libbox.Libbox
import io.nekohasekai.libbox.OverrideOptions
import io.nekohasekai.libbox.SetupOptions
import io.nekohasekai.libbox.StringIterator

class ShurikVpnService : VpnService(), CommandServerHandler {
    companion object {
        const val ACTION_START = "com.shurikvpn.app.START_VPN"
        const val ACTION_STOP = "com.shurikvpn.app.STOP_VPN"
        const val EXTRA_CONFIG = "config"
        const val EXTRA_PER_APP = "per_app"
        const val EXTRA_PACKAGES = "packages"
        private const val TAG = "ShurikVpn"
        private const val CHANNEL_ID = "shurik_vpn"
        private const val NOTIFICATION_ID = 741
    }

    private var commandServer: CommandServer? = null
    private var currentConfig: String = ""
    private var engineReady = false

    private class ValuesIterator(private val values: List<String>) : StringIterator {
        private var index = 0
        override fun hasNext(): Boolean = index < values.size
        override fun len(): Int = values.size
        override fun next(): String {
            if (!hasNext()) throw NoSuchElementException()
            return values[index++]
        }
    }

    override fun connectSSHAgent(): Int {
        return 0
    }

    override fun getSystemProxyStatus(): io.nekohasekai.libbox.SystemProxyStatus {
        return io.nekohasekai.libbox.SystemProxyStatus().apply {
            setAvailable(false)
            setEnabled(false)
        }
    }

    override fun serviceReload() {
        val config = currentConfig
        if (config.isNotBlank()) {
            try {
                startCore(config, emptyList(), false)
            } catch (e: Exception) {
                Log.e(TAG, "Reload failed", e)
            }
        }
    }

    override fun serviceStop() {
        stopCore()
    }

    override fun setSystemProxyEnabled(enabled: Boolean) {}

    override fun triggerNativeCrash() {}

    override fun writeDebugMessage(message: String) {
        Log.d(TAG, message)
    }

    private fun setupEngine() {
        if (engineReady) return
        val base = filesDir
        val work = getExternalFilesDir(null) ?: filesDir
        val temp = cacheDir
        base.mkdirs()
        work.mkdirs()
        temp.mkdirs()
        val setup = SetupOptions().apply {
            setBasePath(base.absolutePath)
            setWorkingPath(work.absolutePath)
            setTempPath(temp.absolutePath)
            setFixAndroidStack(true)
            setCommandServerListenPort(0)
            setCommandServerSecret("")
            setLogMaxLines(3000)
            setDebug(false)
            setCrashReportSource("ShurikVPN")
            setAppVersion("7")
            setAppMarketingVersion("0.3.1")
            setOomKillerEnabled(false)
            setOomKillerDisabled(true)
            setOomMemoryLimit(0L)
            setPowerReportEnabled(false)
            setPlatformMetadata("Android")
        }
        Libbox.setup(setup)
        engineReady = true
    }

    private fun startCore(config: String, packages: List<String>, perApp: Boolean) {
        require(config.trimStart().startsWith("{")) {
            "Для подключения пока требуется готовый JSON sing-box. Ссылки серверов сохраняются, но их преобразователь ещё не подключён."
        }
        if (commandServer == null) {
            setupEngine()
            commandServer = Libbox.newCommandServer(this, ShurikPlatformInterface(this)).also {
                it.start()
            }
        }
        val options = OverrideOptions().apply {
            setAutoRedirect(false)
            setIncludePackage(ValuesIterator(if (perApp) (packages + packageName).distinct() else emptyList()))
            setExcludePackage(ValuesIterator(emptyList()))
        }
        commandServer!!.startOrReloadService(config, options)
        currentConfig = config
        Log.i(TAG, "sing-box service started")
    }

    private fun stopCore() {
        try {
            commandServer?.closeService()
            commandServer?.close()
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping sing-box", e)
        } finally {
            commandServer = null
            currentConfig = ""
            engineReady = false
        }
    }

    private fun showForeground() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Shurik VPN", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }.setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle("Shurik VPN")
            .setContentText("VPN-соединение активно")
            .setOngoing(true)
            .setCategory(Notification.CATEGORY_SERVICE)
            .build()
        startForeground(NOTIFICATION_ID, notification)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                try {
                    showForeground()
                    val config = intent.getStringExtra(EXTRA_CONFIG).orEmpty()
                    val perApp = intent.getBooleanExtra(EXTRA_PER_APP, false)
                    val packages = intent.getStringArrayListExtra(EXTRA_PACKAGES) ?: arrayListOf()
                    startCore(config, packages, perApp)
                } catch (e: Exception) {
                    Log.e(TAG, "VPN start failed", e)
                    stopCore()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
            ACTION_STOP -> {
                stopCore()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
            else -> stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onRevoke() {
        stopCore()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        super.onRevoke()
    }

    override fun onDestroy() {
        stopCore()
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = super.onBind(intent)
}
