package za.co.ionity.fasterphone.engine

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import za.co.ionity.fasterphone.data.BatteryThermalSnapshot
import za.co.ionity.fasterphone.data.MemorySnapshot
import za.co.ionity.fasterphone.data.ShieldLiveState
import za.co.ionity.fasterphone.data.StorageSnapshot
import java.io.File
import java.nio.file.Files

class StorageDuplicateAndScoreTest {

    @Test
    fun `two-pass SHA-256 duplicate scanner detects exact duplicates and keeps original on delete`() = runTest {
        val tempRoot = Files.createTempDirectory("ionity_dup_test").toFile()
        try {
            val payload = ByteArray(8192) { (it % 251).toByte() }
            val uniquePayload = ByteArray(8192) { ((it + 17) % 251).toByte() }

            val f1 = File(tempRoot, "photo_a.jpg").apply { writeBytes(payload) }
            val f2 = File(tempRoot, "photo_a_copy.jpg").apply { writeBytes(payload) }
            val f3 = File(tempRoot, "photo_unique.jpg").apply { writeBytes(uniquePayload) }

            val groups = StorageAndCleanerEngine.scanDuplicateFiles(rootDir = tempRoot)
            assertEquals(1, groups.size)
            assertEquals(2, groups.first().paths.size)
            assertEquals(8192L, groups.first().reclaimableBytes)

            val (deleted, reclaimed) = StorageAndCleanerEngine.removeDuplicateCopies(groups)
            assertEquals(1, deleted)
            assertEquals(8192L, reclaimed)
            assertTrue(f1.exists() || f2.exists())
            assertTrue(f1.exists() xor f2.exists())
            assertTrue(f3.exists())
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `computeSpeedScore rewards active shield and smart power and penalizes thermal and RAM pressure`() {
        val healthy = PowerAndDiagnosticsEngine.computeSpeedScore(
            memory = MemorySnapshot(totalBytes = 1000, availableBytes = 500, usedBytes = 500),
            storage = StorageSnapshot(totalBytes = 1000, freeBytes = 500, usedBytes = 500),
            battery = BatteryThermalSnapshot(temperatureC = 32f),
            shield = ShieldLiveState(isVpnActive = true),
            smartPowerOn = true
        )
        val stressed = PowerAndDiagnosticsEngine.computeSpeedScore(
            memory = MemorySnapshot(totalBytes = 1000, availableBytes = 80, usedBytes = 920),
            storage = StorageSnapshot(totalBytes = 1000, freeBytes = 50, usedBytes = 950),
            battery = BatteryThermalSnapshot(temperatureC = 44f),
            shield = ShieldLiveState(isVpnActive = false),
            smartPowerOn = false
        )
        assertTrue("Healthy score ($healthy) should be > stressed ($stressed)", healthy > stressed + 30)
    }
}
