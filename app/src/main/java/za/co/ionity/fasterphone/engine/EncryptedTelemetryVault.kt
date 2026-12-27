package za.co.ionity.fasterphone.engine

import android.content.Context
import android.util.Base64
import za.co.ionity.fasterphone.data.EncryptedDumpStats
import java.io.File
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Pi-hole Gravity Blackhole Quarantine Vault:
 * Every blackholed telemetry, ad, tracker, GNSS-assist, or spyware domain is
 * logged & encrypted (AES-256-GCM with fresh 96-bit nonce per record) inside
 * the dedicated `cachdumptelemetry/` folder.
 */
object EncryptedTelemetryVault {

    const val FOLDER_NAME = "cachdumptelemetry"
    private const val KEY_FILE_NAME = ".vault_key.bin"
    private const val GCM_TAG_BITS = 128
    private const val IV_LEN = 12
    private val secureRandom = SecureRandom()

    fun getVaultDir(context: Context): File = getVaultDirFromBase(context.filesDir)

    fun getVaultDirFromBase(baseDir: File): File {
        val dir = File(baseDir, FOLDER_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun getOrCreateKey(vaultDir: File): SecretKey {
        val keyFile = File(vaultDir, KEY_FILE_NAME)
        val raw = if (keyFile.exists() && keyFile.length() == 32L) {
            keyFile.readBytes()
        } else {
            ByteArray(32).also {
                secureRandom.nextBytes(it)
                keyFile.writeBytes(it)
            }
        }
        return SecretKeySpec(raw, "AES")
    }

    @Synchronized
    fun recordBlackholedEvent(
        context: Context,
        domain: String,
        category: String,
        action: String = "BLACKHOLE_NXDOMAIN"
    ) {
        recordBlackholedEventInBase(context.filesDir, domain, category, action)
    }

    @Synchronized
    fun recordBlackholedEventInBase(
        baseDir: File,
        domain: String,
        category: String,
        action: String = "BLACKHOLE_NXDOMAIN"
    ) {
        runCatching {
            val dir = getVaultDirFromBase(baseDir)
            val key = getOrCreateKey(dir)
            val dateStamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val timeStamp = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
            val plainLine = "$timeStamp | $action | $category | $domain"

            val iv = ByteArray(IV_LEN).also { secureRandom.nextBytes(it) }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            val encrypted = cipher.doFinal(plainLine.toByteArray(Charsets.UTF_8))

            val payload = ByteArray(iv.size + encrypted.size)
            System.arraycopy(iv, 0, payload, 0, iv.size)
            System.arraycopy(encrypted, 0, payload, iv.size, encrypted.size)

            val encodedLine = Base64.encodeToString(payload, Base64.NO_WRAP)
            val targetFile = File(dir, "telemetry_dump_$dateStamp.enc")
            targetFile.appendText("$encodedLine\n")
        }
    }

    fun inspectVault(context: Context): EncryptedDumpStats = inspectVaultInBase(context.filesDir)

    fun inspectVaultInBase(baseDir: File): EncryptedDumpStats {
        val dir = getVaultDirFromBase(baseDir)
        val encFiles = dir.listFiles { f -> f.isFile && f.name.endsWith(".enc") }
            ?.sortedByDescending { it.name }
            .orEmpty()
        val totalBytes = encFiles.sumOf { it.length() }
        var totalLines = 0L
        val preview = mutableListOf<String>()

        if (encFiles.isNotEmpty()) {
            val key = getOrCreateKey(dir)
            encFiles.forEach { file ->
                val lines = runCatching { file.readLines() }.getOrDefault(emptyList())
                totalLines += lines.size
                if (preview.size < 8) {
                    lines.takeLast(8).reversed().forEach { line ->
                        if (preview.size < 8) {
                            decryptLine(line, key)?.let { preview.add(it) }
                        }
                    }
                }
            }
        }

        return EncryptedDumpStats(
            folderPath = dir.absolutePath,
            fileCount = encFiles.size,
            encryptedBytes = totalBytes,
            totalEventsLogged = totalLines,
            cipherSpec = "AES-256-GCM (96-bit IV)",
            latestDecryptedPreview = preview
        )
    }

    @Synchronized
    fun shredVault(context: Context): Pair<Int, Long> = shredVaultInBase(context.filesDir)

    @Synchronized
    fun shredVaultInBase(baseDir: File): Pair<Int, Long> {
        val dir = getVaultDirFromBase(baseDir)
        val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".enc") }.orEmpty()
        var count = 0
        var bytes = 0L
        files.forEach { f ->
            val sz = f.length()
            // Overwrite before unlink for secure shred
            runCatching {
                if (sz > 0L) f.writeBytes(ByteArray(sz.toInt().coerceAtMost(64 * 1024)))
            }
            if (f.delete()) {
                count++
                bytes += sz
            }
        }
        return count to bytes
    }

    private fun decryptLine(base64Line: String, key: SecretKey): String? = runCatching {
        val raw = Base64.decode(base64Line.trim(), Base64.NO_WRAP)
        if (raw.size <= IV_LEN + 16) return null
        val iv = raw.copyOfRange(0, IV_LEN)
        val ciphertext = raw.copyOfRange(IV_LEN, raw.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }.getOrNull()
}
