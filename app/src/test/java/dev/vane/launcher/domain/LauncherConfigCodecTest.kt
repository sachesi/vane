package dev.vane.launcher.domain

import dev.vane.launcher.model.LauncherConfig
import dev.vane.launcher.model.RowConfig
import dev.vane.launcher.model.RowType
import dev.vane.launcher.model.TileSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherConfigCodecTest {

    @Test
    fun roundTripPreservesFullLauncherConfig() {
        val original = LauncherConfig(
            schemaVersion = LauncherConfig.CURRENT_SCHEMA_VERSION,
            rows = listOf(
                RowConfig(
                    id = LauncherConfig.FAVORITES_ROW_ID,
                    type = RowType.FAVORITES,
                    packageOrder = listOf("com.app.a", "com.app.b"),
                ),
                RowConfig(
                    id = "row_media",
                    type = RowType.CUSTOM,
                    customTitle = "Media",
                    packageOrder = listOf("com.app.c"),
                ),
            ),
            hiddenPackages = setOf("com.hidden.one", "com.hidden.two"),
            tileSize = TileSize.COMPACT,
            wallpaperDim = 0.75f,
        )

        val encoded = LauncherConfigCodec.encode(original)
        val decoded = LauncherConfigCodec.decode(encoded).getOrThrow()

        assertEquals(original, decoded)
    }

    @Test
    fun decodeIgnoresUnknownKeysStripsLegacyAllAppsRowAndNormalizesDuplicates() {
        val json = """
            {
              "schemaVersion": 1,
              "futureField": true,
              "rows": [
                {
                  "id": "row_custom",
                  "type": "CUSTOM",
                  "customTitle": "  Cinema  ",
                  "packageOrder": ["com.a", "com.a", " ", "com.b"]
                },
                {
                  "id": "row_custom",
                  "type": "CUSTOM",
                  "customTitle": "Duplicate Id"
                },
                {
                  "id": "all_apps",
                  "type": "ALL_APPS",
                  "packageOrder": ["com.a"]
                }
              ],
              "hiddenPackages": [" com.hide ", ""],
              "tileSize": "LARGE",
              "wallpaperDim": 3.0
            }
        """.trimIndent()

        val decoded = LauncherConfigCodec.decode(json).getOrThrow()

        assertEquals(2, decoded.rows.size)
        assertEquals(RowType.FAVORITES, decoded.rows[0].type)
        assertEquals("row_custom", decoded.rows[1].id)
        assertEquals("Cinema", decoded.rows[1].customTitle)
        assertEquals(listOf("com.a", "com.b"), decoded.rows[1].packageOrder)
        assertEquals(setOf("com.hide"), decoded.hiddenPackages)
        assertEquals(TileSize.LARGE, decoded.tileSize)
        assertEquals(LauncherConfig.MAX_WALLPAPER_DIM, decoded.wallpaperDim, 0.001f)
    }

    @Test
    fun decodeRejectsBlankMalformedAndUnsupportedSchemaPayloads() {
        assertTrue(LauncherConfigCodec.decode("   ").isFailure)
        assertTrue(LauncherConfigCodec.decode("{not valid json").isFailure)
        assertTrue(LauncherConfigCodec.decode("""{"schemaVersion": 0}""").isFailure)
        assertTrue(LauncherConfigCodec.decode("""{"schemaVersion": 99}""").isFailure)
    }

    @Test
    fun normalizeBoundsRowCountPackageListsHiddenPackagesAndSanitizesControlChars() {
        val manyRows = (1..(LauncherConfigCodec.MAX_ROWS + 25)).map { idx ->
            RowConfig(
                id = "row_$idx",
                type = RowType.CUSTOM,
                customTitle = "Title\u0000\n\u202E" + "A".repeat(120),
                packageOrder = (1..(LauncherConfigCodec.MAX_PACKAGES_PER_ROW + 30)).map { p ->
                    "com.pkg.$p"
                },
            )
        }
        val manyHidden = (1..(LauncherConfigCodec.MAX_HIDDEN_PACKAGES + 50))
            .map { "com.hidden.$it" }
            .toSet() + setOf("bad\npkg", "com.ok.pkg")

        val normalized = LauncherConfigCodec.normalize(
            LauncherConfig(rows = manyRows, hiddenPackages = manyHidden),
        )

        assertEquals(LauncherConfigCodec.MAX_ROWS, normalized.rows.size)
        assertTrue(normalized.rows.any { it.type == RowType.FAVORITES })
        val firstCustom = normalized.rows.first { it.type == RowType.CUSTOM }
        assertEquals(LauncherConfigCodec.MAX_TITLE_LENGTH, firstCustom.customTitle!!.length)
        assertTrue(firstCustom.customTitle!!.none { it.isISOControl() || it.category == CharCategory.FORMAT })
        assertEquals(LauncherConfigCodec.MAX_PACKAGES_PER_ROW, firstCustom.packageOrder.size)
        assertEquals(LauncherConfigCodec.MAX_HIDDEN_PACKAGES, normalized.hiddenPackages.size)
        assertTrue("bad\npkg" !in normalized.hiddenPackages)
    }
}
