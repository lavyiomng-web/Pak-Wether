package com.example.data.model

import androidx.annotation.DrawableRes
import com.example.R

enum class PakistanRegion(val label: String, @param:DrawableRes val heroRes: Int) {
    NORTH("GB & AJK", R.drawable.img_pakistan_north_1797862999706),
    PLAINS("Punjab", R.drawable.img_pakistan_plains_1797863001952),
    ISLAMABAD("Islamabad", R.drawable.img_pakistan_north_1797862999706),
    COAST("Sindh", R.drawable.img_pakistan_coast_1797863000242),
    KP("KP", R.drawable.img_pakistan_monsoon_1797863000494),
    BALOCHISTAN("Balochistan", R.drawable.img_pakistan_coast_1797863000242)
}

data class PakistanCity(
    val id: String,
    val name: String,
    val urduName: String,
    val province: String,
    val latitude: Double,
    val longitude: Double,
    val region: PakistanRegion,
    val isCustom: Boolean = false
) {
    @DrawableRes
    fun heroDrawableForCondition(condition: WeatherCondition): Int {
        return when {
            condition == WeatherCondition.RAIN ||
                condition == WeatherCondition.DRIZZLE ||
                condition == WeatherCondition.THUNDERSTORM -> R.drawable.img_pakistan_monsoon_1797863000494
            condition == WeatherCondition.SNOW -> R.drawable.img_pakistan_north_1797862999706
            else -> region.heroRes
        }
    }
}

object PakistanCities {
    val curated: List<PakistanCity> = listOf(
        PakistanCity("islamabad", "Islamabad", "اسلام آباد", "Islamabad", 33.6844, 73.0479, PakistanRegion.ISLAMABAD),
        PakistanCity("lahore", "Lahore", "لاہور", "Punjab", 31.5204, 74.3587, PakistanRegion.PLAINS),
        PakistanCity("karachi", "Karachi", "کراچی", "Sindh", 24.8607, 67.0011, PakistanRegion.COAST),
        PakistanCity("peshawar", "Peshawar", "پشاور", "KP", 34.0151, 71.5249, PakistanRegion.KP),
        PakistanCity("quetta", "Quetta", "کوئٹہ", "Balochistan", 30.1798, 66.9750, PakistanRegion.BALOCHISTAN),
        PakistanCity("rawalpindi", "Rawalpindi", "راولپنڈی", "Punjab", 33.5651, 73.0169, PakistanRegion.PLAINS),
        PakistanCity("multan", "Multan", "ملتان", "Punjab", 30.1575, 71.5249, PakistanRegion.PLAINS),
        PakistanCity("faisalabad", "Faisalabad", "فیصل آباد", "Punjab", 31.4504, 73.1350, PakistanRegion.PLAINS),
        PakistanCity("skardu", "Skardu", "سکردو", "GB & AJK", 35.2971, 75.6333, PakistanRegion.NORTH),
        PakistanCity("gilgit", "Gilgit", "گلگت", "GB & AJK", 35.9208, 74.3144, PakistanRegion.NORTH),
        PakistanCity("hunza", "Hunza", "ہنزہ", "GB & AJK", 36.3167, 74.6500, PakistanRegion.NORTH),
        PakistanCity("murree", "Murree", "مری", "Punjab", 33.9070, 73.3943, PakistanRegion.NORTH),
        PakistanCity("gwadar", "Gwadar", "گوادر", "Balochistan", 25.1264, 62.3225, PakistanRegion.COAST),
        PakistanCity("hyderabad", "Hyderabad", "حیدرآباد", "Sindh", 25.3960, 68.3578, PakistanRegion.COAST),
        PakistanCity("sialkot", "Sialkot", "سیالکوٹ", "Punjab", 32.4945, 74.5229, PakistanRegion.PLAINS),
        PakistanCity("bahawalpur", "Bahawalpur", "بہاولپور", "Punjab", 29.3956, 71.6836, PakistanRegion.PLAINS),
        PakistanCity("gujranwala", "Gujranwala", "گوجرانوالہ", "Punjab", 32.1877, 74.1945, PakistanRegion.PLAINS),
        PakistanCity("abbottabad", "Abbottabad", "ایبٹ آباد", "KP", 34.1688, 73.2215, PakistanRegion.KP),
        PakistanCity("swat", "Mingora (Swat)", "سوات", "KP", 34.7717, 72.3602, PakistanRegion.KP),
        PakistanCity("mardan", "Mardan", "مردان", "KP", 34.1986, 72.0404, PakistanRegion.KP),
        PakistanCity("sukkur", "Sukkur", "سکھر", "Sindh", 27.7052, 68.8574, PakistanRegion.PLAINS),
        PakistanCity("muzaffarabad", "Muzaffarabad", "مظفرآباد", "GB & AJK", 34.3700, 73.4711, PakistanRegion.NORTH)
    )

    val provinceFilters: List<String> = listOf(
        "All", "Pinned", "Punjab", "Sindh", "KP", "Balochistan", "GB & AJK", "Islamabad"
    )

    fun findById(id: String): PakistanCity? = curated.find { it.id == id }

    fun defaultCity(): PakistanCity = curated.first() // Islamabad

    fun inferRegion(province: String, latitude: Double): PakistanRegion {
        val lower = province.lowercase()
        return when {
            "gilgit" in lower || "kashmir" in lower || latitude >= 34.8 -> PakistanRegion.NORTH
            "sindh" in lower || latitude < 26.2 -> PakistanRegion.COAST
            "baloch" in lower -> PakistanRegion.BALOCHISTAN
            "khyber" in lower || "pakhtun" in lower -> PakistanRegion.KP
            "islamabad" in lower -> PakistanRegion.ISLAMABAD
            else -> PakistanRegion.PLAINS
        }
    }

    fun normalizeProvince(admin1: String?, latitude: Double): String {
        val lower = admin1.orEmpty().lowercase()
        return when {
            "islamabad" in lower -> "Islamabad"
            "punjab" in lower -> "Punjab"
            "sindh" in lower -> "Sindh"
            "khyber" in lower || "kp" == lower || "nwfp" in lower -> "KP"
            "baloch" in lower -> "Balochistan"
            "gilgit" in lower || "kashmir" in lower || "azad" in lower || latitude >= 34.9 -> "GB & AJK"
            else -> admin1?.takeIf { it.isNotBlank() } ?: "Pakistan"
        }
    }
}
