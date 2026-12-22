package com.frigate.tv.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asFlow

class NetworkMonitorImpl @Inject constructor(
    private val context: Context
) : NetworkMonitor, LifecycleEventObserver {

    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            super.onAvailable(network)
            updateNetworkState(network)
        }

        override fun onLost(network: Network) {
            super.onLost(network)
            isConnected.value = false
            networkType.value = NetworkType.NONE
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            super.onCapabilitiesChanged(network, networkCapabilities)
            updateNetworkState(network, networkCapabilities)
        }
    }

    private val _isConnected = MutableStateFlow(false)
    val isConnected: kotlinx.coroutines.flow.StateFlow<Boolean> = _isConnected

    private val _networkType = MutableStateFlow(NetworkType.NONE)
    val networkType: kotlinx.coroutines.flow.StateFlow<NetworkType> = _networkType

    init {
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        connectivityManager.registerNetworkCallback(request, networkCallback)
        // Check initial state
        val activeNetwork = connectivityManager.activeNetwork
        if (activeNetwork != null) {
            val caps = connectivityManager.getNetworkCapabilities(activeNetwork)
            if (caps != null) {
                updateNetworkState(activeNetwork, caps)
            }
        }
    }

    private fun updateNetworkState(network: Network) {
        val caps = connectivityManager.getNetworkCapabilities(network)
        caps?.let { updateNetworkState(network, it) }
    }

    private fun updateNetworkState(network: Network, caps: NetworkCapabilities) {
        val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val hasValidated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)

        _isConnected.value = hasInternet && hasValidated

        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            _networkType.value = NetworkType.WIFI
        } else if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
            _networkType.value = NetworkType.CELLULAR
        } else if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
            _networkType.value = NetworkType.ETHERNET
        } else {
            _networkType.value = NetworkType.OTHER
        }
    }

    override fun onStateChanged(owner: LifecycleOwner, event: Lifecycle.Event) {
        if (event == Lifecycle.Event.ON_DESTROY) {
            connectivityManager.unregisterNetworkCallback(networkCallback)
        }
    }

    override fun observeConnectivity(): kotlinx.coroutines.flow.Flow<Boolean> {
        return isConnected.asFlow()
    }

    override fun getCurrentNetworkType(): NetworkType {
        return _networkType.value
    }

    override fun isConnectedNow(): Boolean {
        return _isConnected.value
    }
}

interface NetworkMonitor {
    fun observeConnectivity(): kotlinx.coroutines.flow.Flow<Boolean>
    fun getCurrentNetworkType(): NetworkType
    fun isConnectedNow(): Boolean
}

enum class NetworkType {
    NONE, WIFI, CELLULAR, ETHERNET, OTHER
}