package za.co.ionity.fasterphone.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import za.co.ionity.fasterphone.data.TelemetryCategory

class DnsAndTelemetryEngineTest {

    @Test
    fun `extractDnsQueryDomain parses standard RFC 1035 query`() {
        // Header (12 bytes) + QNAME: firebaselogging.googleapis.com + QTYPE A + QCLASS IN
        val qname = byteArrayOf(
            15, 'f'.code.toByte(), 'i'.code.toByte(), 'r'.code.toByte(), 'e'.code.toByte(),
            'b'.code.toByte(), 'a'.code.toByte(), 's'.code.toByte(), 'e'.code.toByte(),
            'l'.code.toByte(), 'o'.code.toByte(), 'g'.code.toByte(), 'g'.code.toByte(),
            'i'.code.toByte(), 'n'.code.toByte(), 'g'.code.toByte(),
            10, 'g'.code.toByte(), 'o'.code.toByte(), 'o'.code.toByte(), 'g'.code.toByte(),
            'l'.code.toByte(), 'e'.code.toByte(), 'a'.code.toByte(), 'p'.code.toByte(),
            'i'.code.toByte(), 's'.code.toByte(),
            3, 'c'.code.toByte(), 'o'.code.toByte(), 'm'.code.toByte(),
            0, 0, 1, 0, 1
        )
        val header = ByteArray(12).apply {
            this[0] = 0x12
            this[1] = 0x34
            this[5] = 0x01 // QDCOUNT=1
        }
        val packet = header + qname
        val domain = DnsAndTelemetryEngine.extractDnsQueryDomain(packet)
        assertEquals("firebaselogging.googleapis.com", domain)
    }

    @Test
    fun `blocklist matches exact domains, subdomains, and GNSS assist when armed`() {
        val blocklist = DnsAndTelemetryEngine.buildActiveBlocklist(
            blockAllTelemetry = false,
            enabledCategories = setOf(TelemetryCategory.AD_ANALYTICS),
            gnssShieldEnabled = true,
            customDomains = setOf("tracker.example.co.za")
        )
        assertTrue(DnsAndTelemetryEngine.isDomainBlocked("doubleclick.net", blocklist))
        assertTrue(DnsAndTelemetryEngine.isDomainBlocked("sub.ad.doubleclick.net", blocklist))
        assertTrue(DnsAndTelemetryEngine.isDomainBlocked("supl.google.com", blocklist))
        assertTrue(DnsAndTelemetryEngine.isDomainBlocked("tracker.example.co.za", blocklist))
        assertFalse(DnsAndTelemetryEngine.isDomainBlocked("www.ionity.co.za", blocklist))
    }

    @Test
    fun `buildNxDomainResponse sets QR bit and RCODE 3`() {
        val query = ByteArray(24).apply {
            this[0] = 0xAB.toByte()
            this[1] = 0xCD.toByte()
            this[2] = 0x01 // RD=1
            this[5] = 0x01
        }
        val resp = DnsAndTelemetryEngine.buildNxDomainResponse(query)
        assertEquals(0xAB.toByte(), resp[0])
        assertEquals(0xCD.toByte(), resp[1])
        assertTrue((resp[2].toInt() and 0x80) != 0) // QR=1
        assertEquals(3, resp[3].toInt() and 0x0F) // NXDOMAIN
    }
}
