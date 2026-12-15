package com.blackpearl.eq.data

import android.content.Context
import com.blackpearl.eq.dsp.EqBand
import com.blackpearl.eq.dsp.EqPreset
import com.blackpearl.eq.dsp.FilterType
import org.json.JSONArray
import org.json.JSONObject

enum class ThemeMode(val label: String) {
    SYSTEM("システム連動"),
    LIGHT("ライト"),
    DARK("ダーク")
}

enum class ColorPalette(val label: String, val subtitle: String?) {
    DYNAMIC("端末アクセントカラー", "壁紙の色に合わせる"),
    GRAYSCALE("グレースケール", null)
}

class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("blackpearl_eq_prefs", Context.MODE_PRIVATE)

    fun loadThemeMode(): ThemeMode {
        val name = prefs.getString("theme_mode", ThemeMode.SYSTEM.name)
        return ThemeMode.entries.firstOrNull { it.name == name } ?: ThemeMode.SYSTEM
    }

    fun saveThemeMode(mode: ThemeMode) {
        prefs.edit().putString("theme_mode", mode.name).apply()
    }

    fun loadColorPalette(): ColorPalette {
        val name = prefs.getString("color_palette", ColorPalette.DYNAMIC.name)
        return ColorPalette.entries.firstOrNull { it.name == name } ?: ColorPalette.DYNAMIC
    }

    fun saveColorPalette(palette: ColorPalette) {
        prefs.edit().putString("color_palette", palette.name).apply()
    }

    fun loadUserPresets(): List<EqPreset> {
        val raw = prefs.getString("user_presets", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                val bandsArr = obj.getJSONArray("bands")
                val bands = List(bandsArr.length()) { b ->
                    val bo = bandsArr.getJSONObject(b)
                    EqBand(
                        freqHz = bo.getInt("f"),
                        q = bo.getDouble("q").toFloat(),
                        gainDb = bo.getDouble("g").toFloat(),
                        type = FilterType.fromCode(bo.getInt("t"))
                    )
                }
                EqPreset(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    description = obj.optString("desc", "マイプリセット"),
                    bands = bands,
                    isBuiltIn = false
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveUserPresets(presets: List<EqPreset>) {
        val arr = JSONArray()
        for (p in presets) {
            val bandsArr = JSONArray()
            for (b in p.bands) {
                bandsArr.put(
                    JSONObject()
                        .put("f", b.freqHz)
                        .put("q", b.q.toDouble())
                        .put("g", b.gainDb.toDouble())
                        .put("t", b.type.code)
                )
            }
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("desc", p.description)
                    .put("bands", bandsArr)
            )
        }
        prefs.edit().putString("user_presets", arr.toString()).apply()
    }
}
