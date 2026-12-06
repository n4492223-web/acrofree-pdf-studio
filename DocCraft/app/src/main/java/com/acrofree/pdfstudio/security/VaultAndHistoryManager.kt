package com.acrofree.pdfstudio.security

import android.content.Context
import android.net.Uri
import com.acrofree.pdfstudio.model.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

class VaultAndHistoryManager(private val context: Context) {
    private val prefs = context.getSharedPreferences("acrofree_vault_history", Context.MODE_PRIVATE)
    private val vaultDir = File(context.filesDir, "private_vault").apply { mkdirs() }
    private val sigDir = File(context.filesDir, "saved_signatures").apply { mkdirs() }

    fun getSavedSignatures(): List<SavedSignatureItem> {
        return (sigDir.listFiles() ?: emptyArray())
            .filter { it.isFile && it.name.endsWith(".png", ignoreCase = true) }
            .sortedByDescending { it.lastModified() }
            .mapNotNull { f ->
                runCatching { SavedSignatureItem(name = f.nameWithoutExtension, path = f.absolutePath, pngBytes = f.readBytes()) }.getOrNull()
            }
    }

    fun saveSignature(label: String, pngBytes: ByteArray): File {
        val safe = label.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "sig" }
        val file = File(sigDir, "${safe}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { it.write(pngBytes) }
        return file
    }

    fun deleteSavedSignature(path: String): Boolean = File(path).delete()

    fun loadReadingStats(): ReadingStats {
        val streak = prefs.getInt("reading_streak_days", 1).coerceAtLeast(1)
        val total = prefs.getInt("total_pages_read", 0).coerceAtLeast(0)
        val lastDay = prefs.getLong("last_read_epoch_day", 0L)
        return ReadingStats(streakDays = streak, totalPagesRead = total, lastReadEpochDay = lastDay)
    }

    fun recordPageRead(todayEpochDay: Long = java.time.LocalDate.now().toEpochDay()): ReadingStats {
        val cur = loadReadingStats()
        val newStreak = when {
            cur.lastReadEpochDay == 0L -> 1
            cur.lastReadEpochDay == todayEpochDay -> cur.streakDays
            cur.lastReadEpochDay == todayEpochDay - 1L -> cur.streakDays + 1
            else -> 1
        }
        val newTotal = cur.totalPagesRead + 1
        prefs.edit()
            .putInt("reading_streak_days", newStreak)
            .putInt("total_pages_read", newTotal)
            .putLong("last_read_epoch_day", todayEpochDay)
            .apply()
        return ReadingStats(streakDays = newStreak, totalPagesRead = newTotal, lastReadEpochDay = todayEpochDay)
    }

    fun getVaultDir(): File = vaultDir

    fun getVaultFiles(): List<VaultFileItem> {
        return (vaultDir.listFiles() ?: emptyArray())
            .filter { it.isFile && it.name.endsWith(".pdf", ignoreCase = true) }
            .sortedByDescending { it.lastModified() }
            .map { VaultFileItem(name = it.name, path = it.absolutePath, sizeBytes = it.length(), lastModified = it.lastModified()) }
    }

    fun importUriToVault(uri: Uri, displayName: String): File? {
        val safeName = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .let { if (it.endsWith(".pdf", true)) it else "$it.pdf" }
        val dest = File(vaultDir, safeName)
        val ok = context.contentResolver.openInputStream(uri)?.use { inp ->
            FileOutputStream(dest).use { out -> inp.copyTo(out) }
            true
        } ?: false
        return if (ok && dest.length() > 0L) dest else null
    }

    fun deleteVaultFile(path: String): Boolean = File(path).delete()

    fun saveHistoryEntry(isMeMode: Boolean, entry: HistoryEntry) {
        val key = if (isMeMode) "me_history" else "normal_history"
        val existing = getHistory(isMeMode).find { it.sourcePath == entry.sourcePath }
        val merged = entry.copy(isFavorite = existing?.isFavorite ?: entry.isFavorite)
        val current = getHistory(isMeMode).filterNot { it.sourcePath == entry.sourcePath }.toMutableList()
        current.add(0, merged)
        val trimmed = current.take(20)
        val arr = JSONArray()
        trimmed.forEach { h ->
            arr.put(JSONObject().apply {
                put("name", h.name)
                put("sourcePath", h.sourcePath)
                put("isVaultFile", h.isVaultFile)
                put("lastPage", h.lastPage)
                put("zoom", h.zoom.toDouble())
                put("isLiquidMode", h.isLiquidMode)
                put("readingTheme", h.readingTheme.name)
                put("timestamp", h.timestamp)
                put("totalPages", h.totalPages)
                put("isFavorite", h.isFavorite)
            })
        }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    fun getHistory(isMeMode: Boolean): List<HistoryEntry> {
        val key = if (isMeMode) "me_history" else "normal_history"
        val raw = prefs.getString(key, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        HistoryEntry(
                            name = o.optString("name", "Document.pdf"),
                            sourcePath = o.optString("sourcePath", ""),
                            isVaultFile = o.optBoolean("isVaultFile", false),
                            lastPage = o.optInt("lastPage", 0),
                            zoom = o.optDouble("zoom", 1.0).toFloat(),
                            isLiquidMode = o.optBoolean("isLiquidMode", false),
                            readingTheme = runCatching { ReadingTheme.valueOf(o.optString("readingTheme", "NORMAL")) }.getOrDefault(ReadingTheme.NORMAL),
                            timestamp = o.optLong("timestamp", 0L),
                            totalPages = o.optInt("totalPages", 1).coerceAtLeast(1),
                            isFavorite = o.optBoolean("isFavorite", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun toggleFavoriteHistory(isMeMode: Boolean, sourcePath: String) {
        val key = if (isMeMode) "me_history" else "normal_history"
        val updated = getHistory(isMeMode).map { h ->
            if (h.sourcePath == sourcePath) h.copy(isFavorite = !h.isFavorite) else h
        }
        val arr = JSONArray()
        updated.forEach { h ->
            arr.put(JSONObject().apply {
                put("name", h.name)
                put("sourcePath", h.sourcePath)
                put("isVaultFile", h.isVaultFile)
                put("lastPage", h.lastPage)
                put("zoom", h.zoom.toDouble())
                put("isLiquidMode", h.isLiquidMode)
                put("readingTheme", h.readingTheme.name)
                put("timestamp", h.timestamp)
                put("totalPages", h.totalPages)
                put("isFavorite", h.isFavorite)
            })
        }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    fun saveMeConfig(cfg: MeModeConfig) {
        val obj = JSONObject().apply {
            put("accentColorArgb", cfg.accentColorArgb)
            put("isDarkUi", cfg.isDarkUi)
            put("oneHandedBottomBar", cfg.oneHandedBottomBar)
            put("showVirtualOutlines", cfg.showVirtualOutlines)
            put("uiFontStyle", cfg.uiFontStyle.name)
            put("wallpaper", cfg.wallpaper.name)
            put("surfaceBgArgb", cfg.surfaceBgArgb)
            put("stylusOnlyDraw", cfg.stylusOnlyDraw)
            put("isOnlineAiEnabled", cfg.isOnlineAiEnabled)
            put("geminiApiKey", cfg.geminiApiKey)
            put("pinnedReaderTools", JSONArray(cfg.pinnedReaderTools))
            put("pinnedEditTools", JSONArray(cfg.pinnedEditTools))
        }
        prefs.edit().putString("me_config", obj.toString()).apply()
    }

    fun loadMeConfig(): MeModeConfig {
        val raw = prefs.getString("me_config", null) ?: return MeModeConfig()
        return runCatching {
            val o = JSONObject(raw)
            val rArr = o.optJSONArray("pinnedReaderTools")
            val eArr = o.optJSONArray("pinnedEditTools")
            val readerList = if (rArr != null) List(rArr.length()) { rArr.getString(it) } else MeModeConfig().pinnedReaderTools
            val editList = if (eArr != null) List(eArr.length()) { eArr.getString(it) } else MeModeConfig().pinnedEditTools
            MeModeConfig(
                accentColorArgb = o.optInt("accentColorArgb", 0xFF1E3A8A.toInt()),
                isDarkUi = o.optBoolean("isDarkUi", true),
                oneHandedBottomBar = o.optBoolean("oneHandedBottomBar", false),
                showVirtualOutlines = o.optBoolean("showVirtualOutlines", true),
                uiFontStyle = runCatching { UiFontStyle.valueOf(o.optString("uiFontStyle", "SANS")) }.getOrDefault(UiFontStyle.SANS),
                wallpaper = runCatching { WorkspaceWallpaper.valueOf(o.optString("wallpaper", "NAVY_AURORA")) }.getOrDefault(WorkspaceWallpaper.NAVY_AURORA),
                surfaceBgArgb = o.optInt("surfaceBgArgb", 0xFF1B1D22.toInt()),
                stylusOnlyDraw = o.optBoolean("stylusOnlyDraw", false),
                pinnedReaderTools = readerList,
                pinnedEditTools = editList,
                isOnlineAiEnabled = o.optBoolean("isOnlineAiEnabled", false),
                geminiApiKey = o.optString("geminiApiKey", "")
            )
        }.getOrDefault(MeModeConfig())
    }
}
