package com.blackpearl.eq.data

import android.content.Context
import com.blackpearl.eq.dsp.EqBand
import com.blackpearl.eq.dsp.EqPreset
import com.blackpearl.eq.dsp.FilterType
import org.json.JSONArray
import org.json.JSONObject

enum class ThemeMode {
    SYSTEM,
    DARK,
    LIGHT
}

enum class ColorPalette {
    BRONZE,
    MONO,
    DYNAMIC
}

enum class AppLanguage {
    JA,
    EN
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
        val name = prefs.getString("color_palette_v3", ColorPalette.BRONZE.name)
        return ColorPalette.entries.firstOrNull { it.name == name } ?: ColorPalette.BRONZE
    }

    fun saveColorPalette(palette: ColorPalette) {
        prefs.edit().putString("color_palette_v3", palette.name).apply()
    }

    fun loadLanguage(): AppLanguage {
        val name = prefs.getString("app_language", AppLanguage.JA.name)
        return AppLanguage.entries.firstOrNull { it.name == name } ?: AppLanguage.JA
    }

    fun saveLanguage(lang: AppLanguage) {
        prefs.edit().putString("app_language", lang.name).apply()
    }

    fun loadAutoLaunchOnUsb(): Boolean = prefs.getBoolean("auto_launch_on_usb", true)

    fun saveAutoLaunchOnUsb(enabled: Boolean) {
        prefs.edit().putBoolean("auto_launch_on_usb", enabled).apply()
    }

    fun loadBackgroundButtonEnabled(): Boolean = prefs.getBoolean("bg_button_enabled", true)

    fun saveBackgroundButtonEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("bg_button_enabled", enabled).apply()
    }

    fun loadMButtonConfig(): MButtonConfig = MButtonConfig(
        single = MButtonAction.fromName(prefs.getString("m_btn_single", null), MButtonAction.PLAY_PAUSE),
        double = MButtonAction.fromName(prefs.getString("m_btn_double", null), MButtonAction.NEXT_TRACK),
        triple = MButtonAction.fromName(prefs.getString("m_btn_triple", null), MButtonAction.PREV_TRACK),
        longPress = MButtonAction.fromName(prefs.getString("m_btn_long", null), MButtonAction.TOGGLE_EQ)
    )

    fun saveMButtonConfig(config: MButtonConfig) {
        prefs.edit()
            .putString("m_btn_single", config.single.name)
            .putString("m_btn_double", config.double.name)
            .putString("m_btn_triple", config.triple.name)
            .putString("m_btn_long", config.longPress.name)
            .apply()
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
                    description = obj.optString("desc", ""),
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
