package za.co.ionity.fasterphone.engine

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * High-speed on-device DNS Response Cache for IonityShieldVpnService.
 * Accelerates repeated lookups to <1ms on older & newer Android phones and
 * provides instant verified Flush DNS clearing.
 */
object DnsResponseCache {

    private data class CacheEntry(
        val responseBytes: ByteArray,
        val expiresAtMs: Long
    )

    private const val MAX_ENTRIES = 512
    private const val DEFAULT_TTL_MS = 180_000L // 3 minutes

    private val cache = ConcurrentHashMap<String, CacheEntry>()
    private val hitCounter = AtomicLong(0L)
    private val missCounter = AtomicLong(0L)

    fun buildKey(domain: String, qType: Int): String = "${domain.lowercase()}:$qType"

    fun lookup(key: String, requestTransactionId0: Byte, requestTransactionId1: Byte): ByteArray? {
        val entry = cache[key]
        val now = System.currentTimeMillis()
        if (entry == null || now > entry.expiresAtMs) {
            if (entry != null) cache.remove(key)
            missCounter.incrementAndGet()
            return null
        }
        hitCounter.incrementAndGet()
        val copy = entry.responseBytes.copyOf()
        if (copy.size >= 2) {
            copy[0] = requestTransactionId0
            copy[1] = requestTransactionId1
        }
        return copy
    }

    fun put(key: String, responseBytes: ByteArray, ttlMs: Long = DEFAULT_TTL_MS) {
        if (responseBytes.size < 12) return
        if (cache.size >= MAX_ENTRIES) {
            evictExpiredOrOldest()
        }
        cache[key] = CacheEntry(
            responseBytes = responseBytes.copyOf(),
            expiresAtMs = System.currentTimeMillis() + ttlMs
        )
    }

    fun flushAll(): Int {
        val count = cache.size
        cache.clear()
        return count
    }

    fun stats(): Triple<Int, Long, Long> = Triple(cache.size, hitCounter.get(), missCounter.get())

    private fun evictExpiredOrOldest() {
        val now = System.currentTimeMillis()
        val expired = cache.entries.filter { it.value.expiresAtMs < now }.map { it.key }
        expired.forEach { cache.remove(it) }
        if (cache.size >= MAX_ENTRIES) {
            cache.keys.take(MAX_ENTRIES / 4).forEach { cache.remove(it) }
        }
    }

    /**
     * Extracts DNS QTYPE (e.g. 1 = A, 28 = AAAA) following QNAME in an RFC 1035 query.
     */
    fun extractDnsQueryType(dnsPayload: ByteArray): Int {
        if (dnsPayload.size < 17) return 1
        var idx = 12
        while (idx < dnsPayload.size) {
            val len = dnsPayload[idx].toInt() and 0xFF
            if (len == 0) {
                idx++
                break
            }
            if ((len and 0xC0) != 0) {
                idx += 2
                break
            }
            idx += 1 + len
        }
        if (idx + 1 >= dnsPayload.size) return 1
        return ((dnsPayload[idx].toInt() and 0xFF) shl 8) or (dnsPayload[idx + 1].toInt() and 0xFF)
    }
}
