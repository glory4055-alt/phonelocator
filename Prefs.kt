package ir.phonelocator.app

import android.content.Context

object Prefs {
    private fun sp(c: Context) = c.getSharedPreferences("ploc", Context.MODE_PRIVATE)

    fun norm(n: String): String = n.filter { it.isDigit() }.takeLast(10)

    fun role(c: Context): String? = sp(c).getString("role", null)
    fun setRole(c: Context, r: String?) = sp(c).edit().putString("role", r).apply()

    fun caregivers(c: Context): String = sp(c).getString("caregivers", "") ?: ""
    fun setCaregivers(c: Context, v: String) = sp(c).edit().putString("caregivers", v).apply()
    fun caregiverList(c: Context): List<String> =
        caregivers(c).split(',', '،', ' ', '\n', ';').map { it.trim() }.filter { norm(it).length >= 7 }
    fun isCaregiver(c: Context, from: String): Boolean =
        caregiverList(c).any { norm(it) == norm(from) }

    fun lastNumber(c: Context): String = sp(c).getString("lastNumber", "") ?: ""
    fun setLastNumber(c: Context, v: String) = sp(c).edit().putString("lastNumber", v).apply()

    // lat,lon,acc,ts
    fun saveLoc(c: Context, number: String, v: String) =
        sp(c).edit().putString("loc_" + norm(number), v).apply()
    fun loc(c: Context, number: String): String? = sp(c).getString("loc_" + norm(number), null)
}
