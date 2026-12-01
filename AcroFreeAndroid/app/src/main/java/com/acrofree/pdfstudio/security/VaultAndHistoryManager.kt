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
                            timestamp = o.optLong("timestamp", 0L)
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
