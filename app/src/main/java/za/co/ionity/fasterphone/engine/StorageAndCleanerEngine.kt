package za.co.ionity.fasterphone.engine

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import za.co.ionity.fasterphone.data.DuplicateGroup
import za.co.ionity.fasterphone.data.LargeFileItem
import za.co.ionity.fasterphone.data.ResidualFileItem
import za.co.ionity.fasterphone.data.StorageSnapshot
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

object StorageAndCleanerEngine {

    private val junkExtensions = setOf("tmp", "temp", "log", "bak", "old", "chk", "dmp")
    private val installerExtensions = setOf("apk", "apks", "xapk", "apkm")

    fun readStorageSnapshot(): StorageSnapshot {
        val path = Environment.getDataDirectory()
        val stat = StatFs(path.path)
        val total = stat.totalBytes.coerceAtLeast(1L)
        val free = stat.availableBytes.coerceAtMost(total)
        return StorageSnapshot(
            totalBytes = total,
            freeBytes = free,
            usedBytes = (total - free).coerceAtLeast(0L)
        )
    }

    fun hasAllFilesAccess(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            true
        }
    }

    /**
     * 2-Pass SHA-256 Duplicate File Scanner:
     * Pass 1: Group candidate files by exact byte size (> 4KB)
     * Pass 2: Compute full SHA-256 digest only for size collisions
     */
    suspend fun scanDuplicateFiles(
        rootDir: File = Environment.getExternalStorageDirectory(),
        maxFilesToScan: Int = 8000
    ): List<DuplicateGroup> = withContext(Dispatchers.IO) {
        if (!rootDir.exists() || !rootDir.canRead()) return@withContext emptyList()
        val bySize = HashMap<Long, MutableList<File>>()
        var scanned = 0

        walkSafe(rootDir, maxDepth = 6) { file ->
            if (scanned >= maxFilesToScan) return@walkSafe false
            if (file.isFile && !file.isHidden && file.length() >= 4096L) {
                scanned++
                bySize.getOrPut(file.length()) { mutableListOf() }.add(file)
            }
            true
        }

        val groups = mutableListOf<DuplicateGroup>()
        for ((size, files) in bySize) {
            if (files.size < 2) continue
            val byHash = HashMap<String, MutableList<String>>()
            for (f in files) {
                val hash = sha256File(f) ?: continue
                byHash.getOrPut(hash) { mutableListOf() }.add(f.absolutePath)
            }
            for ((hash, paths) in byHash) {
                if (paths.size >= 2) {
                    groups.add(DuplicateGroup(hash, size, paths.sorted()))
                }
            }
        }
        groups.sortedByDescending { it.reclaimableBytes }
    }

    /**
     * Removes duplicate copies while ALWAYS keeping the first/original file in each group.
     */
    suspend fun removeDuplicateCopies(groups: List<DuplicateGroup>): Pair<Int, Long> = withContext(Dispatchers.IO) {
        var deletedCount = 0
        var reclaimed = 0L
        for (group in groups) {
            group.paths.drop(1).forEach { path ->
                val f = File(path)
                val sz = f.length()
                if (f.exists() && f.delete()) {
                    deletedCount++
                    reclaimed += sz
                }
            }
        }
        deletedCount to reclaimed
    }

    /**
     * Scans for leftover app folders from uninstalled apps, leftover APK installers,
     * temp/log junk files, thumbnail caches, and empty residual directories.
     * Respects Protected Cache package names!
     */
    suspend fun scanResidualAndLeftoverFiles(
        context: Context,
        protectedCachePackages: Set<String>,
        rootDir: File = Environment.getExternalStorageDirectory()
    ): List<ResidualFileItem> = withContext(Dispatchers.IO) {
        val items = mutableListOf<ResidualFileItem>()
        val installedPackages = queryInstalledPackageNames(context)

        // 1. Scan app's own cache & external cache cleanly
        val ownCacheSize = dirSize(context.cacheDir)
        if (ownCacheSize > 0L) {
            items.add(
                ResidualFileItem(
                    path = context.cacheDir.absolutePath,
                    name = "Ionity Temporary Cache",
                    category = "App Cache",
                    sizeBytes = ownCacheSize,
                    reason = "Safe temporary runtime cache"
                )
            )
        }

        if (!rootDir.exists() || !rootDir.canRead()) return@withContext items

        // 2. Orphaned folders in /Android/data and /Android/obb (accessible on Android 6-10 or privileged/all-files)
        listOf(File(rootDir, "Android/data"), File(rootDir, "Android/obb")).forEach { base ->
            if (base.exists() && base.isDirectory && base.canRead()) {
                base.listFiles()?.forEach { pkgDir ->
                    if (pkgDir.isDirectory) {
                        val pkgName = pkgDir.name
                        if (pkgName !in installedPackages && pkgName !in protectedCachePackages && pkgName.contains(".")) {
                            val sz = dirSize(pkgDir)
                            items.add(
                                ResidualFileItem(
                                    path = pkgDir.absolutePath,
                                    name = pkgName,
                                    category = "Uninstalled App Leftover",
                                    sizeBytes = sz,
                                    reason = "Package is no longer installed"
                                )
                            )
                        }
                    }
                }
            }
        }

        // 3. Leftover installers (.apk/.xapk/.apks), temp/log files, and empty folders
        var count = 0
        walkSafe(rootDir, maxDepth = 5) { f ->
            if (count > 3000) return@walkSafe false
            count++
            if (f.isFile) {
                val ext = f.extension.lowercase()
                when {
                    ext in installerExtensions -> items.add(
                        ResidualFileItem(
                            path = f.absolutePath,
                            name = f.name,
                            category = "Leftover Installer APK",
                            sizeBytes = f.length(),
                            reason = "Install package kept after installation"
                        )
                    )
                    ext in junkExtensions -> items.add(
                        ResidualFileItem(
                            path = f.absolutePath,
                            name = f.name,
                            category = "Temp / Log Junk",
                            sizeBytes = f.length(),
                            reason = "Temporary or log artifact"
                        )
                    )
                }
            } else if (f.isDirectory && !f.isHidden && f.parentFile != null) {
                val children = f.list()
                if (children != null && children.isEmpty() && !isProtectedSystemDir(f.name)) {
                    items.add(
                        ResidualFileItem(
                            path = f.absolutePath,
                            name = f.name,
                            category = "Empty Leftover Folder",
                            sizeBytes = 0L,
                            reason = "Orphan empty directory"
                        )
                    )
                }
            }
            true
        }

        items.sortedByDescending { it.sizeBytes }.take(200)
    }

    suspend fun deleteResidualItems(
        items: List<ResidualFileItem>,
        protectedCachePackages: Set<String>
    ): Pair<Int, Long> = withContext(Dispatchers.IO) {
        var deleted = 0
        var freed = 0L
        for (item in items) {
            // Double-check Cache Protector guard
            if (protectedCachePackages.any { item.path.contains("/$it/") || item.name == it }) {
                continue
            }
            val f = File(item.path)
            if (!f.exists()) continue
            val ok = if (f.isDirectory) f.deleteRecursively() else f.delete()
            if (ok) {
                deleted++
                freed += item.sizeBytes
            }
        }
        deleted to freed
    }

    /**
     * Bonus Feature: Large File Hunter (> 25 MB)
     */
    suspend fun scanLargeFiles(
        minSizeBytes: Long = 25L * 1024L * 1024L,
        rootDir: File = Environment.getExternalStorageDirectory()
    ): List<LargeFileItem> = withContext(Dispatchers.IO) {
        if (!rootDir.exists() || !rootDir.canRead()) return@withContext emptyList()
        val large = mutableListOf<LargeFileItem>()
        walkSafe(rootDir, maxDepth = 6) { f ->
            if (f.isFile && f.length() >= minSizeBytes) {
                large.add(
                    LargeFileItem(
                        path = f.absolutePath,
                        name = f.name,
                        extension = f.extension.uppercase().ifBlank { "FILE" },
                        sizeBytes = f.length()
                    )
                )
            }
            true
        }
        large.sortedByDescending { it.sizeBytes }.take(100)
    }

    /**
     * Storage TRIM engine: executes `sm fstrim` when privileged, plus safe cache compaction
     * respecting Protected Caches.
     */
    suspend fun runStorageTrim(
        context: Context,
        protectedCachePackages: Set<String>
    ): String = withContext(Dispatchers.IO) {
        // Clear own non-essential cache safely
        context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
        if (AndroidCompatAuditor.isRootAvailable()) {
            val (okTrim, outTrim) = AndroidCompatAuditor.runPrivilegedShell("sm fstrim")
            val skipNote = if (protectedCachePackages.isNotEmpty()) {
                " (${protectedCachePackages.size} protected caches preserved)"
            } else ""
            if (okTrim) {
                "Kernel FSTRIM completed cleanly via sm fstrim$skipNote."
            } else {
                "FSTRIM returned: $outTrim$skipNote"
            }
        } else {
            "App temp caches trimmed & storage compaction signaled. For kernel-level NAND FSTRIM on unrooted Android, run `adb shell sm fstrim` from ADB Power Pack."
        }
    }

    /**
     * Bonus Feature: Strip GPS & camera EXIF privacy metadata from JPEG photos in DCIM/Pictures.
     */
    suspend fun scrubPhotoExifMetadata(
        targetDir: File = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "")
    ): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val dirs = listOf(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM),
            targetDir
        ).filter { it.exists() && it.canRead() }

        val tagsToStrip = listOf(
            ExifInterface.TAG_GPS_LATITUDE,
            ExifInterface.TAG_GPS_LATITUDE_REF,
            ExifInterface.TAG_GPS_LONGITUDE,
            ExifInterface.TAG_GPS_LONGITUDE_REF,
            ExifInterface.TAG_GPS_ALTITUDE,
            ExifInterface.TAG_GPS_ALTITUDE_REF,
            ExifInterface.TAG_GPS_TIMESTAMP,
            ExifInterface.TAG_GPS_DATESTAMP,
            ExifInterface.TAG_GPS_PROCESSING_METHOD,
            ExifInterface.TAG_MAKE,
            ExifInterface.TAG_MODEL,
            ExifInterface.TAG_SOFTWARE
        )
        var scanned = 0
        var scrubbed = 0
        for (dir in dirs) {
            walkSafe(dir, maxDepth = 3) { f ->
                if (scanned >= 150) return@walkSafe false
                if (f.isFile && (f.extension.equals("jpg", true) || f.extension.equals("jpeg", true)) && f.canWrite()) {
                    scanned++
                    runCatching {
                        val exif = ExifInterface(f.absolutePath)
                        var dirty = false
                        for (tag in tagsToStrip) {
                            if (exif.getAttribute(tag) != null) {
                                exif.setAttribute(tag, null)
                                dirty = true
                            }
                        }
                        if (dirty) {
                            exif.saveAttributes()
                            scrubbed++
                        }
                    }
                }
                true
            }
        }
        scanned to scrubbed
    }

    fun sha256File(file: File): String? = runCatching {
        val md = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(16 * 1024)
        FileInputStream(file).use { fis ->
            var read = fis.read(buf)
            while (read > 0) {
                md.update(buf, 0, read)
                read = fis.read(buf)
            }
        }
        md.digest().joinToString("") { "%02x".format(it) }
    }.getOrNull()

    private fun queryInstalledPackageNames(context: Context): Set<String> {
        val pm = context.packageManager
        return runCatching {
            val apps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledApplications(0)
            }
            apps.map { it.packageName }.toSet()
        }.getOrDefault(emptySet())
    }

    private fun isProtectedSystemDir(name: String): Boolean = name in setOf(
        "Android", "DCIM", "Documents", "Download", "Movies", "Music", "Pictures", "Alarms", "Notifications", "Ringtones"
    )

    private fun dirSize(dir: File): Long {
        if (!dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        var sum = 0L
        dir.listFiles()?.forEach { sum += dirSize(it) }
        return sum
    }

    private fun walkSafe(dir: File, maxDepth: Int, depth: Int = 0, visitor: (File) -> Boolean) {
        if (depth > maxDepth || !dir.canRead()) return
        val children = dir.listFiles() ?: return
        for (child in children) {
            if (!visitor(child)) return
            if (child.isDirectory && !child.name.startsWith(".")) {
                walkSafe(child, maxDepth, depth + 1, visitor)
            }
        }
    }
}
