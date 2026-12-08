package com.example.pentwatch.core.webserver

import java.net.Inet4Address
import java.net.NetworkInterface

/** Best-effort local IPv4 address (WiFi), so the UI can show a URL to open from a phone/laptop. */
fun getLocalIpAddress(): String? =
    NetworkInterface.getNetworkInterfaces()?.asSequence()
        ?.flatMap { it.inetAddresses.asSequence() }
        ?.filterIsInstance<Inet4Address>()
        ?.firstOrNull { !it.isLoopbackAddress }
        ?.hostAddress
