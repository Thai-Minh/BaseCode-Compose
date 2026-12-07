package com.looper.base.widget.worldclock

import android.icu.text.TimeZoneNames
import android.icu.util.TimeZone
import java.text.Collator
import java.text.Normalizer
import java.util.Locale

data class WorldCity(
    val zoneId: String,
    val name: String,
    val country: String?,
) {
    /** Lower-case, accent-free "name country zone", so "ho chi minh" finds "Hồ Chí Minh". */
    val searchKey: String by lazy { normalizeForSearch("$name ${country.orEmpty()} $zoneId") }
}

/**
 * Every city with its own time zone, straight from the platform's ICU data: no bundled list and no API.
 * Names are localized to the device language.
 */
object WorldCityCatalog {

    @Volatile
    private var cache: Pair<Locale, List<WorldCity>>? = null

    /** ~420 cities, sorted by name. Takes a few dozen ms: call it off the main thread. */
    fun all(locale: Locale = Locale.getDefault()): List<WorldCity> {
        cache?.takeIf { it.first == locale }?.let { return it.second }

        val names = TimeZoneNames.getInstance(locale)
        val collator = Collator.getInstance(locale)
        val cities = locationZoneIds()
            .map { zoneId -> cityOf(zoneId, locale, names) }
            .sortedWith { a, b -> collator.compare(a.name, b.name) }

        cache = locale to cities
        return cities
    }

    /**
     * Canonical zones tied to a country, i.e. what SystemTimeZoneType.CANONICAL_LOCATION returns on
     * API 28+, built by hand so it also works on API 24-27: drops aliases ("US/Eastern") and Etc zones.
     */
    private fun locationZoneIds(): List<String> =
        java.util.TimeZone.getAvailableIDs().filter { id ->
            '/' in id && runCatching {
                TimeZone.getCanonicalID(id) == id && TimeZone.getRegion(id).length == 2
            }.getOrDefault(false)
        }

    fun cityOf(zoneId: String, locale: Locale = Locale.getDefault()): WorldCity =
        cityOf(zoneId, locale, TimeZoneNames.getInstance(locale))

    private fun cityOf(zoneId: String, locale: Locale, names: TimeZoneNames): WorldCity {
        val name = names.getExemplarLocationName(zoneId)?.takeIf { it.isNotBlank() }
            ?: zoneId.substringAfterLast('/').replace('_', ' ')
        val region = runCatching { TimeZone.getRegion(zoneId) }.getOrNull()
        // "001" is the "world" region of non-geographic zones such as Etc/UTC.
        val country = region?.takeIf { it.length == 2 }?.let { code ->
            Locale.Builder().setRegion(code).build().getDisplayCountry(locale).takeIf { it.isNotBlank() }
        }
        return WorldCity(zoneId = zoneId, name = name, country = country)
    }
}

fun normalizeForSearch(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .replace('đ', 'd')
        .replace('Đ', 'D')
        .lowercase(Locale.ROOT)
