package za.co.ionity.fasterphone.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import za.co.ionity.fasterphone.data.WireGuardProfile

class V2SecurityAndVaultTest {

    @Test
    fun `MalwareSpywareScannerEngine flags hidden sideloaded stalkerware as HIGH risk`() {
        val (score, reasons) = MalwareSpywareScannerEngine.evaluatePackageRisk(
            packageName = "com.stealth.mspy.agent",
            appName = "System Update",
            requestedPermissions = setOf(
                "android.permission.READ_SMS",
                "android.permission.RECORD_AUDIO",
                "android.permission.ACCESS_FINE_LOCATION",
                "android.permission.SYSTEM_ALERT_WINDOW",
                "android.permission.RECEIVE_BOOT_COMPLETED"
            ),
            isSideloaded = true,
            hasLauncherIcon = false
        )
        assertTrue("Expected high risk score >= 70, got $score", score >= 70)
        assertTrue("Expected multiple reasons", reasons.size >= 3)
    }

    @Test
    fun `MalwareSpywareScannerEngine scores benign store app low`() {
        val (score, _) = MalwareSpywareScannerEngine.evaluatePackageRisk(
            packageName = "za.co.ionity.calculator",
            appName = "Ionity Calc",
            requestedPermissions = setOf("android.permission.INTERNET"),
            isSideloaded = false,
            hasLauncherIcon = true
        )
        assertEquals(0, score)
    }

    @Test
    fun `WireGuard config parser reads Interface and Peer fields cleanly`() {
        val sample = """
            [Interface]
            PrivateKey = TEST_PRIV_KEY_BASE64==
            Address = 10.77.0.2/32
            DNS = 1.1.1.1

            [Peer]
            PublicKey = TEST_PEER_PUB_BASE64==
            Endpoint = za-vpn.ionity.co.za:51820
            AllowedIPs = 0.0.0.0/0
            PersistentKeepalive = 25
        """.trimIndent()
        val parsed = VpnAndWireGuardEngine.parseWireGuardConfig(sample, WireGuardProfile())
        assertEquals("TEST_PRIV_KEY_BASE64==", parsed.privateKey)
        assertEquals("10.77.0.2/32", parsed.addressCidr)
        assertEquals("TEST_PEER_PUB_BASE64==", parsed.peerPublicKey)
        assertEquals("za-vpn.ionity.co.za:51820", parsed.endpoint)
    }

    @Test
    fun `LegalAndLicensesRegistry discloses required third-party licenses in Terms and Licenses`() {
        assertTrue(LegalAndLicensesRegistry.termsAndConditionsText.contains("OpenVPN-compatible"))
        assertTrue(LegalAndLicensesRegistry.termsAndConditionsText.contains("cachdumptelemetry"))
        assertTrue(LegalAndLicensesRegistry.deepOpenSourceLicenses.any { it.name.contains("OpenVPN") })
        assertTrue(LegalAndLicensesRegistry.deepOpenSourceLicenses.any { it.name.contains("WireGuard") })
        assertTrue(LegalAndLicensesRegistry.deepOpenSourceLicenses.any { it.name.contains("Pi-hole") })
        assertTrue(LegalAndLicensesRegistry.deepOpenSourceLicenses.any { it.name.contains("AdGuard") })
        assertTrue(LegalAndLicensesRegistry.deepOpenSourceLicenses.any { it.name.contains("Shizuku") })
    }
}
