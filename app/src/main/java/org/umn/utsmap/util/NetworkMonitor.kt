package org.umn.utsmap.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object NetworkMonitor {
    private val _isOnline = MutableStateFlow(true)
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    @Volatile
    private var isStarted = false

    @Volatile
    private var onRestoredCallback: (() -> Unit)? = null

    fun start(context: Context, onConnectivityRestored: () -> Unit) {
        onRestoredCallback = onConnectivityRestored
        if (isStarted) return

        val appContext = context.applicationContext
        val connectivityManager =
            appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return

        isStarted = true
        _isOnline.value = checkCurrentOnline(connectivityManager)

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                updateConnectivity(connectivityManager)
            }

            override fun onLost(network: Network) {
                updateConnectivity(connectivityManager)
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities
            ) {
                updateConnectivity(connectivityManager)
            }
        }

        runCatching {
            connectivityManager.registerDefaultNetworkCallback(callback)
        }
    }

    fun refreshNow(context: Context): Boolean {
        val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return _isOnline.value
        val online = checkCurrentOnline(cm)
        _isOnline.value = online
        return online
    }

    private fun updateConnectivity(connectivityManager: ConnectivityManager) {
        val wasOnline = _isOnline.value
        val nowOnline = checkCurrentOnline(connectivityManager)
        _isOnline.value = nowOnline
        if (!wasOnline && nowOnline) {
            onRestoredCallback?.invoke()
        }
    }

    private fun checkCurrentOnline(connectivityManager: ConnectivityManager): Boolean {
        val activeNetwork = connectivityManager.activeNetwork ?: return false
        val caps = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
