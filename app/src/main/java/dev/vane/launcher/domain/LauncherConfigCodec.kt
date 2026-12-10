package dev.vane.launcher.domain

import dev.vane.launcher.model.LauncherConfig
import dev.vane.launcher.model.RowConfig
import dev.vane.launcher.model.RowType
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

object LauncherConfigCodec {

    const val MAX_ROWS = 50
    const val MAX_PACKAGES_PER_ROW = 500
    const val MAX_HIDDEN_PACKAGES = 1_000
    const val MAX_ID_LENGTH = 128
    const val MAX_TITLE_LENGTH = 64
    const val MAX_PACKAGE_LENGTH = 256

    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    fun encode(config: LauncherConfig): String {
        return json.encodeToString(LauncherConfig.serializer(), normalize(config))
    }

    fun decode(raw: String): Result<LauncherConfig> {
        if (raw.isBlank()) {
            return Result.failure(IllegalArgumentException("Configuration payload is empty"))
        }
        return try {
            val decoded = json.decodeFromString(LauncherConfig.serializer(), raw)
            if (decoded.schemaVersion < 1 || decoded.schemaVersion > LauncherConfig.CURRENT_SCHEMA_VERSION) {
                Result.failure(
                    IllegalArgumentException("Unsupported schemaVersion: ${decoded.schemaVersion}"),
                )
            } else {
                Result.success(normalize(decoded))
            }
        } catch (err: SerializationException) {
            Result.failure(err)
        } catch (err: IllegalArgumentException) {
            Result.failure(err)
        }
    }

    fun normalize(config: LauncherConfig): LauncherConfig {
        val seenIds = HashSet<String>()
        val cleanedRows = ArrayList<RowConfig>(config.rows.size.coerceIn(1, MAX_ROWS))

        for (row in config.rows) {
            if (row.type == RowType.ALL_APPS) continue
            val sanitizedId = sanitizeIdentifier(row.id, MAX_ID_LENGTH)
            if (sanitizedId.isEmpty() || !seenIds.add(sanitizedId)) continue

            val hasFavoritesAlready = cleanedRows.any { it.type == RowType.FAVORITES }
            val maxAllowedNow = if (hasFavoritesAlready || row.type == RowType.FAVORITES) {
                MAX_ROWS
            } else {
                MAX_ROWS - 1
            }
            if (cleanedRows.size >= maxAllowedNow) continue

            val sanitizedTitle = row.customTitle?.let { sanitizeText(it, MAX_TITLE_LENGTH) }
                ?.takeIf { it.isNotEmpty() }
            val cleanedPackages = row.packageOrder
                .asSequence()
                .map { sanitizeIdentifier(it, MAX_PACKAGE_LENGTH) }
                .filter { it.isNotEmpty() }
                .distinct()
                .take(MAX_PACKAGES_PER_ROW)
                .toList()

            cleanedRows += row.copy(
                id = sanitizedId,
                customTitle = sanitizedTitle,
                packageOrder = cleanedPackages,
            )
        }

        if (cleanedRows.none { it.type == RowType.FAVORITES }) {
            cleanedRows.add(0, RowConfig(id = LauncherConfig.FAVORITES_ROW_ID, type = RowType.FAVORITES))
        }

        val cleanedHidden = config.hiddenPackages
            .asSequence()
            .map { sanitizeIdentifier(it, MAX_PACKAGE_LENGTH) }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(MAX_HIDDEN_PACKAGES)
            .toSet()

        return config.copy(
            schemaVersion = LauncherConfig.CURRENT_SCHEMA_VERSION,
            rows = cleanedRows,
            hiddenPackages = cleanedHidden,
            wallpaperDim = clampWallpaperDim(config.wallpaperDim),
        )
    }

    fun clampWallpaperDim(value: Float): Float {
        if (!value.isFinite()) return LauncherConfig.DEFAULT_WALLPAPER_DIM
        val clamped = value.coerceIn(
            LauncherConfig.MIN_WALLPAPER_DIM,
            LauncherConfig.MAX_WALLPAPER_DIM,
        )
        return (clamped * 20f).roundToInt() / 20f
    }

    internal fun sanitizeText(raw: String, maxLength: Int): String {
        val cleaned = buildString(raw.length.coerceAtMost(maxLength)) {
            for (ch in raw) {
                if (ch.isISOControl() || ch.category == CharCategory.FORMAT) continue
                append(ch)
                if (length >= maxLength) break
            }
        }
        return cleaned.trim()
    }

    private fun sanitizeIdentifier(raw: String, maxLength: Int): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed.length > maxLength) return ""
        for (ch in trimmed) {
            if (ch.isISOControl() || ch.category == CharCategory.FORMAT) return ""
        }
        return trimmed
    }
}
