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
        val current = getHistory(isMeMode).filterNot { it.sourcePath == entry.sourcePath }.toMutableList()
        current.add(0, entry)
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
                put("isStarred", h.isStarred)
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
                            isStarred = o.optBoolean("isStarred", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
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
            put("volumeKeyPaging", cfg.volumeKeyPaging)
            put("isBasicMode", cfg.isBasicMode)
            put("savedBrightness", cfg.savedBrightness.toDouble())
            put("savedBlueLight", cfg.savedBlueLight.toDouble())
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
                showVirtualOutlines = o.optBoolean("showVirtualOutlines", false),
                uiFontStyle = runCatching { UiFontStyle.valueOf(o.optString("uiFontStyle", "SANS")) }.getOrDefault(UiFontStyle.SANS),
                wallpaper = runCatching { WorkspaceWallpaper.valueOf(o.optString("wallpaper", "NAVY_AURORA")) }.getOrDefault(WorkspaceWallpaper.NAVY_AURORA),
                surfaceBgArgb = o.optInt("surfaceBgArgb", 0xFF1B1D22.toInt()),
                stylusOnlyDraw = o.optBoolean("stylusOnlyDraw", false),
                volumeKeyPaging = o.optBoolean("volumeKeyPaging", false),
                isBasicMode = o.optBoolean("isBasicMode", false),
                savedBrightness = o.optDouble("savedBrightness", -1.0).toFloat(),
                savedBlueLight = o.optDouble("savedBlueLight", 0.0).toFloat(),
                pinnedReaderTools = readerList,
                pinnedEditTools = editList,
                isOnlineAiEnabled = o.optBoolean("isOnlineAiEnabled", false),
                geminiApiKey = o.optString("geminiApiKey", "")
            )
        }.getOrDefault(MeModeConfig())
    }

    fun saveOpenTabs(tabs: List<PdfTabSession>, activeTabId: String?) {
        val arr = JSONArray()
        tabs.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("fileName", t.fileName)
                put("cacheFilePath", t.cacheFilePath)
                put("sourcePath", t.sourcePath)
                put("isVaultFile", t.isVaultFile)
                put("currentPage", t.currentPage)
                put("zoom", t.zoom.toDouble())
                put("isLiquidMode", t.isLiquidMode)
            })
        }
        prefs.edit()
            .putString("persisted_tabs", arr.toString())
            .putString("persisted_active_tab", activeTabId ?: "")
            .apply()
    }

    fun loadOpenTabs(): Pair<List<PdfTabSession>, String?> {
        val raw = prefs.getString("persisted_tabs", null) ?: return emptyList<PdfTabSession>() to null
        val activeId = prefs.getString("persisted_active_tab", null)?.takeIf { it.isNotBlank() }
        val list = runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val path = o.optString("cacheFilePath", "")
                    if (path.isNotBlank() && File(path).exists()) {
                        add(
                            PdfTabSession(
                                id = o.optString("id", java.util.UUID.randomUUID().toString()),
                                fileName = o.optString("fileName", "Document.pdf"),
                                cacheFilePath = path,
                                sourcePath = o.optString("sourcePath", ""),
                                isVaultFile = o.optBoolean("isVaultFile", false),
                                currentPage = o.optInt("currentPage", 0),
                                zoom = o.optDouble("zoom", 1.0).toFloat(),
                                isLiquidMode = o.optBoolean("isLiquidMode", false)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
        return list to activeId
    }

    private val sigDir: File get() = File(context.filesDir, "saved_signatures").apply { mkdirs() }

    fun saveSignatureToTray(pngBytes: ByteArray): List<ByteArray> {
        val existing = loadSavedSignatures().toMutableList()
        existing.add(0, pngBytes)
        val trimmed = existing.take(3)
        for (i in 0 until 3) {
            val f = File(sigDir, "sig_slot_$i.png")
            if (i < trimmed.size) f.writeBytes(trimmed[i]) else runCatching { f.delete() }
        }
        return trimmed
    }

    fun deleteSignatureFromTray(index: Int): List<ByteArray> {
        val existing = loadSavedSignatures().toMutableList()
        if (index in existing.indices) existing.removeAt(index)
        for (i in 0 until 3) {
            val f = File(sigDir, "sig_slot_$i.png")
            if (i < existing.size) f.writeBytes(existing[i]) else runCatching { f.delete() }
        }
        return existing
    }

    fun loadSavedSignatures(): List<ByteArray> {
        return (0 until 3).mapNotNull { i ->
            val f = File(sigDir, "sig_slot_$i.png")
            if (f.exists() && f.length() > 0L) runCatching { f.readBytes() }.getOrNull() else null
        }
    }

    fun toggleStarHistory(isMeMode: Boolean, sourcePath: String): List<HistoryEntry> {
        val list = getHistory(isMeMode).map { h ->
            if (h.sourcePath == sourcePath) h.copy(isStarred = !h.isStarred) else h
        }.sortedWith(compareByDescending<HistoryEntry> { it.isStarred }.thenByDescending { it.timestamp })
        val key = if (isMeMode) "me_history" else "normal_history"
        val arr = JSONArray()
        list.forEach { h ->
            arr.put(JSONObject().apply {
                put("name", h.name)
                put("sourcePath", h.sourcePath)
                put("isVaultFile", h.isVaultFile)
                put("lastPage", h.lastPage)
                put("zoom", h.zoom.toDouble())
                put("isLiquidMode", h.isLiquidMode)
                put("readingTheme", h.readingTheme.name)
                put("timestamp", h.timestamp)
                put("isStarred", h.isStarred)
            })
        }
        prefs.edit().putString(key, arr.toString()).apply()
        return list
    }

    fun saveLastBossVaultSession(path: String, pageIndex: Int) {
        prefs.edit()
            .putString("boss_last_vault_path", path)
            .putInt("boss_last_vault_page", pageIndex)
            .apply()
    }

    fun loadLastBossVaultSession(): Pair<String, Int>? {
        val p = prefs.getString("boss_last_vault_path", null)?.takeIf { it.isNotBlank() && File(it).exists() } ?: return null
        val pg = prefs.getInt("boss_last_vault_page", 0)
        return p to pg
    }

    fun copyFileToVault(sourceFile: File, displayName: String): File? {
        return runCatching {
            val safeName = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                .let { if (it.endsWith(".pdf", true)) it else "$it.pdf" }
            val dest = File(vaultDir, safeName)
            sourceFile.copyTo(dest, overwrite = true)
            if (dest.exists() && dest.length() > 0L) dest else null
        }.getOrNull()
    }
}
