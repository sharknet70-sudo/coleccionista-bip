package cl.coleccionistabip.app.data

import android.content.Context

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("coleccionista_bip_prefs", Context.MODE_PRIVATE)

    var darkMode: Boolean
        get() = sp.getBoolean("bip_dark", false)
        set(value) = sp.edit().putBoolean("bip_dark", value).apply()

    var fontPreset: FontPreset
        get() = FontPreset.fromKey(sp.getString("bip_font", "normal"))
        set(value) = sp.edit().putString("bip_font", value.key).apply()

    var sortOrder: SortOrder
        get() = SortOrder.fromKey(sp.getString("bip_orden", "fecha_asc"))
        set(value) = sp.edit().putString("bip_orden", value.key).apply()

    var soloColumns: Int
        get() = if (sp.getInt("bip_solo_cols", 3) == 4) 4 else 3
        set(value) = sp.edit().putInt("bip_solo_cols", if (value == 4) 4 else 3).apply()

    var changesSinceExport: Int
        get() = sp.getInt("CAMBIOS_DESDE_EXPORT", 0)
        set(value) = sp.edit().putInt("CAMBIOS_DESDE_EXPORT", value).apply()

    var lastExport: Long
        get() = sp.getLong("ULTIMO_EXPORT", 0L)
        set(value) = sp.edit().putLong("ULTIMO_EXPORT", value).apply()

    var snoozeUntil: Long
        get() = sp.getLong("BACKUP_SNOOZE_UNTIL", 0L)
        set(value) = sp.edit().putLong("BACKUP_SNOOZE_UNTIL", value).apply()

    fun recordChange() {
        changesSinceExport += 1
    }

    fun markExported() {
        lastExport = System.currentTimeMillis()
        changesSinceExport = 0
        snoozeUntil = 0L
    }

    fun snoozeBackupWeek() {
        snoozeUntil = System.currentTimeMillis() + 7L * 24L * 60L * 60L * 1000L
    }
}
