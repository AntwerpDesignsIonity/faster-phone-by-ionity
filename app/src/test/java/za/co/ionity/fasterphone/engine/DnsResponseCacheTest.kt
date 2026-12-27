package za.co.ionity.fasterphone.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class DnsResponseCacheTest {

    @Test
    fun `DNS cache stores, rewrites transaction ID on hit, and clears on flushAll`() {
        DnsResponseCache.flushAll()
        val key = DnsResponseCache.buildKey("www.ionity.co.za", 1)
        val cachedResponse = ByteArray(20).apply {
            this[0] = 0x11
            this[1] = 0x22
            this[2] = 0x81.toByte()
            this[3] = 0x80.toByte()
        }
        DnsResponseCache.put(key, cachedResponse, ttlMs = 60_000L)

        val hit = DnsResponseCache.lookup(key, 0xAA.toByte(), 0xBB.toByte())
        assertNotNull(hit)
        assertEquals(0xAA.toByte(), hit!![0])
        assertEquals(0xBB.toByte(), hit[1])
        assertEquals(0x81.toByte(), hit[2])

        val cleared = DnsResponseCache.flushAll()
        assertEquals(1, cleared)
        assertNull(DnsResponseCache.lookup(key, 0xCC.toByte(), 0xDD.toByte()))
    }
}
