package com.younes.pharmadex.ui.screens2

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/**
 * Whether the phone has a working internet connection right now, as Compose state.
 *
 * A cached screen must be able to say it is showing a cached screen, and a write must be able to
 * say it needs a connection instead of failing silently (his decision, 24 Dec 2026). The answer is
 * the system's own: a network that reports internet AND is validated, so airplane mode and a
 * connected-but-dead Wi-Fi both read as offline.
 */
@Composable
internal fun rememberOnlineState(): Boolean {
    val ctx = LocalContext.current
    var online by remember { mutableStateOf(isOnlineNow(ctx)) }
    DisposableEffect(ctx) {
        val cm = ctx.getSystemService(android.content.Context.CONNECTIVITY_SERVICE)
            as? android.net.ConnectivityManager
        val cb = object : android.net.ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: android.net.Network) {
                online = isOnlineNow(ctx)
            }

            override fun onLost(network: android.net.Network) {
                online = isOnlineNow(ctx)
            }

            override fun onCapabilitiesChanged(
                network: android.net.Network,
                caps: android.net.NetworkCapabilities,
            ) {
                online = isOnlineNow(ctx)
            }
        }
        runCatching { cm?.registerDefaultNetworkCallback(cb) }
        onDispose { runCatching { cm?.unregisterNetworkCallback(cb) } }
    }
    return online
}

internal fun isOnlineNow(ctx: android.content.Context): Boolean = runCatching {
    val cm = ctx.getSystemService(android.content.Context.CONNECTIVITY_SERVICE)
        as? android.net.ConnectivityManager ?: return@runCatching false
    val net = cm.activeNetwork ?: return@runCatching false
    val caps = cm.getNetworkCapabilities(net) ?: return@runCatching false
    caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
        caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}.getOrDefault(false)
