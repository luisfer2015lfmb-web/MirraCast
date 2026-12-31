package com.example.cast

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import java.net.Inet4Address
import java.net.NetworkInterface
import kotlin.math.roundToInt

object NetworkUtils {

    private val IPV4_REGEX = Regex(
        "^((25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)$"
    )

    fun isValidIpv4(ip: String): Boolean = IPV4_REGEX.matches(ip.trim())

    fun isValidPort(portText: String): Boolean {
        val port = portText.trim().toIntOrNull() ?: return false
        return port in 1024..65535
    }

    fun isWifiOrLanConnected(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return getLocalIpv4Address() != null
        val network = cm.activeNetwork
        val caps = cm.getNetworkCapabilities(network)
        if (caps != null && (
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
                )
        ) {
            return true
        }
        // Fallback for local Wi-Fi Hotspot (tethering) where activeNetwork may be cellular or null
        return getHotspotOrWifiIpv4() != null
    }

    /**
     * Finds an active Wi-Fi or Ethernet [Network] handle even when cellular data is the system
     * default route (common on Huawei EMUI Wi-Fi+ / Smart Data Switching).
     * Prefers the network whose IPv4 address shares the same /24 subnet as [targetHost].
     */
    @Suppress("DEPRECATION")
    fun findLocalNetworkForTarget(context: Context, targetHost: String): Network? {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return null
        val targetPrefix = ipv4Prefix24(targetHost)
        var fallbackWifi: Network? = null
        return try {
            for (network in cm.allNetworks) {
                val caps = cm.getNetworkCapabilities(network) ?: continue
                val isLan = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
                if (!isLan) continue

                if (fallbackWifi == null) {
                    fallbackWifi = network
                }

                if (targetPrefix != null) {
                    val linkProps = cm.getLinkProperties(network)
                    val sameSubnet = linkProps?.linkAddresses?.any { la ->
                        val addr = la.address
                        addr is Inet4Address && ipv4Prefix24(addr.hostAddress.orEmpty()) == targetPrefix
                    } == true
                    if (sameSubnet) {
                        return network
                    }
                }
            }
            fallbackWifi
        } catch (_: Exception) {
            fallbackWifi
        }
    }

    /**
     * Returns the best non-cellular local IPv4 address to bind an outgoing LAN socket to,
     * preferring an interface matching [targetHost]'s /24 subnet (works for Wi-Fi and Hotspot).
     */
    fun findLocalIpv4ForTarget(targetHost: String): String? {
        val targetPrefix = ipv4Prefix24(targetHost)
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            val candidates = mutableListOf<Pair<Int, String>>()
            for (intf in interfaces) {
                if (!intf.isUp || intf.isLoopback) continue
                val name = intf.name.lowercase()
                if (name.startsWith("rmnet") || name.startsWith("ccmni") || name.startsWith("tun")) {
                    continue
                }
                val basePriority = when {
                    name.startsWith("wlan") -> 2
                    name.startsWith("eth") -> 3
                    name.startsWith("ap") || name.startsWith("swlan") || name.startsWith("rndis") -> 4
                    else -> 6
                }
                for (addr in intf.inetAddresses) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                        val ip = addr.hostAddress ?: continue
                        val priority = if (targetPrefix != null && ipv4Prefix24(ip) == targetPrefix) {
                            0
                        } else {
                            basePriority
                        }
                        candidates.add(priority to ip)
                    }
                }
            }
            candidates.minByOrNull { it.first }?.second
        } catch (_: Exception) {
            null
        }
    }

    private fun ipv4Prefix24(ip: String): String? {
        val clean = ip.trim()
        if (!isValidIpv4(clean)) return null
        val lastDot = clean.lastIndexOf('.')
        return if (lastDot > 0) clean.substring(0, lastDot) else null
    }

    fun getLocalIpv4Address(): String? {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            val candidates = mutableListOf<Pair<Int, String>>()
            for (intf in interfaces) {
                if (!intf.isUp || intf.isLoopback) continue
                val name = intf.name.lowercase()
                val priority = when {
                    name.startsWith("wlan") -> 1
                    name.startsWith("eth") -> 2
                    name.startsWith("ap") || name.startsWith("swlan") || name.startsWith("rndis") -> 3
                    name.startsWith("tun") || name.startsWith("rmnet") || name.startsWith("ccmni") -> 10
                    else -> 5
                }
                for (addr in intf.inetAddresses) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                        addr.hostAddress?.let { candidates.add(priority to it) }
                    }
                }
            }
            candidates.minByOrNull { it.first }?.second
        } catch (_: Exception) {
            null
        }
    }

    private fun getHotspotOrWifiIpv4(): String? {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            for (intf in interfaces) {
                if (!intf.isUp || intf.isLoopback) continue
                val name = intf.name.lowercase()
                if (name.startsWith("wlan") || name.startsWith("ap") || name.startsWith("swlan") || name.startsWith("eth")) {
                    for (addr in intf.inetAddresses) {
                        if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                            return addr.hostAddress
                        }
                    }
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Computes encoder-safe dimensions aligned to multiples of 16, preserving aspect ratio
     * and keeping the shorter edge bounded by [targetShortEdge].
     */
    fun computeAlignedSize(
        screenWidth: Int,
        screenHeight: Int,
        targetShortEdge: Int,
    ): Pair<Int, Int> {
        val safeW = screenWidth.coerceAtLeast(320)
        val safeH = screenHeight.coerceAtLeast(320)
        val currentShort = minOf(safeW, safeH).toFloat()
        val scale = (targetShortEdge.toFloat() / currentShort).coerceAtMost(1.0f)
        val scaledW = align16((safeW * scale).roundToInt()).coerceAtLeast(256)
        val scaledH = align16((safeH * scale).roundToInt()).coerceAtLeast(256)
        return scaledW to scaledH
    }

    private fun align16(value: Int): Int = ((value + 8) / 16) * 16
}
