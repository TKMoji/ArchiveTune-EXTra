package moe.rukamori.archivetune.utils

import moe.rukamori.archivetune.innertube.YouTube
import okhttp3.Dns
import timber.log.Timber
import java.net.InetAddress
import java.net.UnknownHostException

/** Uses one DNS-over-HTTPS server and moves to the next one when it fails. */
class RotatingDns(urls: List<String>) : Dns {
    private val servers = urls.map { url -> lazy { YouTube.createDnsOverHttps(url) } }

    @Volatile
    private var index = 0

    fun rotate() {
        index = (index + 1) % servers.size
        Timber.tag("RotatingDns").d("Switched to DNS server %d", index)
    }

    override fun lookup(hostname: String): List<InetAddress> {
        var failure: Exception? = null
        repeat(servers.size) {
            try {
                return servers[index].value.lookup(hostname)
            } catch (e: Exception) {
                failure = e
                rotate()
            }
        }
        throw UnknownHostException(hostname).apply { initCause(failure) }
    }
}
